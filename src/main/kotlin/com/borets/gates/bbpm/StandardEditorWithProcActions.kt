package com.borets.gates.bbpm

import com.borets.gates.entity.User
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import io.jmix.bpm.data.form.FormOutcome
import io.jmix.bpm.entity.ProcessInstanceData
import io.jmix.bpm.util.FlowableEntitiesConverter
import io.jmix.bpmui.processform.ProcessFormContext
import io.jmix.bpmui.processform.ProcessFormScreenOptions
import io.jmix.core.security.CurrentAuthentication
import io.jmix.ui.Dialogs
import io.jmix.ui.Notifications
import io.jmix.ui.UiComponents
import io.jmix.ui.action.Action.ActionPerformedEvent
import io.jmix.ui.action.BaseAction
import io.jmix.ui.action.DialogAction
import io.jmix.ui.app.inputdialog.DialogActions
import io.jmix.ui.app.inputdialog.DialogOutcome
import io.jmix.ui.app.inputdialog.InputParameter
import io.jmix.ui.component.Button
import io.jmix.ui.component.ComponentContainer
import io.jmix.ui.component.Field
import io.jmix.ui.component.VBoxLayout
import io.jmix.ui.icon.JmixIcon
import io.jmix.ui.screen.StandardEditor
import io.jmix.ui.screen.StandardOutcome
import io.jmix.ui.screen.Subscribe
import io.jmix.ui.util.OperationResult
import org.flowable.engine.RuntimeService
import org.flowable.engine.TaskService
import org.springframework.beans.factory.annotation.Autowired
import java.util.function.Consumer
import javax.inject.Inject

abstract class StandardEditorWithProcActions<T> : StandardEditor<T>() {
    @Inject
    protected lateinit var runtimeService: RuntimeService
    @Inject
    private lateinit var notifications: Notifications
    @Inject
    private lateinit var uiComponents: UiComponents
    @Inject
    private lateinit var dialogs: Dialogs
    @Inject
    private lateinit var taskService: TaskService
    @Autowired
    private lateinit var flowableEntitiesConverter: FlowableEntitiesConverter
    @Autowired
    private lateinit var currentAuthentication: CurrentAuthentication
    @Inject
    private lateinit var procFormHelper: ProcFormHelper

    protected var activeInstanceData: ProcessInstanceData? = null
    protected var processVariables: Map<String, Any> = mutableMapOf()
    protected var processFormContext: ProcessFormContext? = null
    private lateinit var annotationProcFormContext: ProcFormContext
    private lateinit var buttonsContainer: ComponentContainer
    private lateinit var taskButtonsLayout: VBoxLayout
    private lateinit var processButtonsLayout: VBoxLayout
    private var processDefinitionKey: String? = null
    private var beforeProcessStartHandler: Consumer<StandardEditor<T>>? = null



    @Subscribe
    fun init(event: InitEvent) {
        if (event.options is ProcessFormScreenOptions) {
            processVariables = (event.options as ProcessFormScreenOptions).processVariables
            processFormContext = (event.options as ProcessFormScreenOptions).processFormContext
        }
    }

    @Subscribe
    fun afterInit(@Suppress("UNUSED_PARAMETER") event: AfterInitEvent) {
        annotationProcFormContext = javaClass.getAnnotation(ProcFormContext::class.java)
        if (processVariables.containsKey(annotationProcFormContext.processVariableEntityName)) {
            @Suppress("UNCHECKED_CAST")
            val entity = processVariables[annotationProcFormContext.processVariableEntityName] as T
            setEntityToEdit(entity)
        }
        val component = window.getComponentNN(annotationProcFormContext.actionsContainerId)
        require(component is ComponentContainer) { "The component is not ComponentContainer" }
        buttonsContainer = component
        processDefinitionKey = getProcessDefinitionKey()
        if (processDefinitionKey != null) {
            createProcessButtons(buttonsContainer)
        }
        createTaskButtons(buttonsContainer)
    }

    @Subscribe
    fun afterShow(@Suppress("UNUSED_PARAMETER") event: AfterShowEvent) {
        activeInstanceData = if (processFormContext == null) {
            activeProcessInstanceData
        } else {
            val processInstanceId = processFormContext!!.task.processInstanceId
            getProcessInstanceDataById(processInstanceId)
        }
        refreshButtonsState()
    }

    protected fun getProcessInstanceDataById(processInstanceId: String?): ProcessInstanceData? {
        val processInstance = runtimeService.createProcessInstanceQuery()
            .processInstanceId(processInstanceId)
            .singleResult()
        return flowableEntitiesConverter.createProcessInstanceData(processInstance)
    }

    protected fun getProcessDefinitionKey(): String? {
        return if (annotationProcFormContext.processDefinitionKey.isNotEmpty())
            annotationProcFormContext.processDefinitionKey
        else null
    }

    protected fun createProcessButtons(container: ComponentContainer) {
        processButtonsLayout = uiComponents.create(VBoxLayout::class.java).apply {
            spacing = true
            setMargin(true, false, false, false)
        }.also {
            it.add(startButton, suspendBtn, cancelBtn)
        }
        container.add(processButtonsLayout)
    }

    //Dialogs.MessageType.WARNING
    private val cancelBtn: Button
        get() {
            val cancelButton = uiComponents.create(Button::class.java)
            cancelButton.id = "cancelProcessBtn"
            cancelButton.caption = procFormHelper.getMessage("process.cancelProcessBtn")
            cancelButton.icon = JmixIcon.STOP.source()
            cancelButton.setWidthFull()
            val cancelProcessAction = BaseAction("cancelProcess")
                .withHandler {
                    dialogs.createOptionDialog() //Dialogs.MessageType.WARNING
                        .withCaption(procFormHelper.getMessage("cancelProcessBtn.confirmationDialog.caption"))
                        .withMessage(procFormHelper.getMessage("cancelProcessBtn.confirmationDialog.message"))
                        .withActions(
                            DialogAction(DialogAction.Type.OK)
                                .withHandler {
                                    val operationResult: OperationResult =
                                        if (annotationProcFormContext.closeEditorAfterAction)
                                            closeWithCommit()
                                        else commitChanges()
                                    if (OperationResult.Status.SUCCESS == operationResult.status) {
                                        runtimeService.deleteProcessInstance(activeInstanceData!!.id, "delete")
                                        notifications.create(Notifications.NotificationType.TRAY)
                                            .withCaption(procFormHelper.getMessage("process.notification.canceled"))
                                            .show()
                                        activeInstanceData = null
                                        refreshButtonsState()
                                    }
                                },
                            DialogAction(DialogAction.Type.CANCEL)
                        )
                        .show()
                }
            cancelProcessAction.addEnabledRule { isSuspendActionEnabled }
            cancelButton.action = cancelProcessAction
            return cancelButton
        }

    private val startButton: Button
        get() {
            val startButton = uiComponents.create(Button::class.java)
            startButton.id = "startProcessBtn"
            startButton.caption = procFormHelper.getMessage("process.startProcessBtn")
            startButton.icon = JmixIcon.PLAY.source()
            startButton.setWidthFull()
            val startProcessAction = BaseAction("startProcess")
                .withHandler {
                    if (beforeProcessStartHandler != null) beforeProcessStartHandler!!.accept(this)
                    val operationResult: OperationResult =
                        if (annotationProcFormContext.closeEditorAfterAction) closeWithCommit()
                        else commitChanges()
                    if (OperationResult.Status.SUCCESS == operationResult.status) {
                        val businessKey = businessKey
                        val processVariables: Map<String, Any> = prepareProcessVariables()
                        val processInstance = runtimeService.startProcessInstanceByKey(
                            processDefinitionKey,
                            businessKey, processVariables
                        )
                        activeInstanceData = flowableEntitiesConverter.createProcessInstanceData(processInstance)
                        notifications.create(Notifications.NotificationType.TRAY)
                            .withCaption(procFormHelper.getMessage("process.notification.started"))
                            .show()
                        refreshButtonsState()
                    }
                }
            startProcessAction.addEnabledRule { isStartActionEnabled }
            startButton.action = startProcessAction
            return startButton
        }

    //Dialogs.MessageType.CONFIRMATION
    private val suspendBtn: Button
        get() {
            val suspendBtn = uiComponents.create(Button::class.java)
            suspendBtn.id = "suspendProcessBtn"
            suspendBtn.caption = procFormHelper.getMessage("process.suspendProcessBtn")
            suspendBtn.icon = JmixIcon.PAUSE.source()
            suspendBtn.setWidthFull()
            val suspendProcessAction = BaseAction("suspendProcess")
                .withHandler {
                    dialogs.createOptionDialog() //Dialogs.MessageType.CONFIRMATION
                        .withCaption(procFormHelper.getMessage("suspendProcessBtn.confirmationDialog.caption"))
                        .withMessage(procFormHelper.getMessage("suspendProcessBtn.confirmationDialog.message"))
                        .withActions(
                            DialogAction(DialogAction.Type.OK)
                                .withHandler {
                                    val operationResult: OperationResult =
                                        if (annotationProcFormContext.closeEditorAfterAction) closeWithCommit()
                                        else commitChanges()
                                    if (OperationResult.Status.SUCCESS == operationResult.status) {
                                        runtimeService.suspendProcessInstanceById(activeInstanceData!!.id)
                                        notifications.create(Notifications.NotificationType.TRAY)
                                            .withCaption(procFormHelper.getMessage("process.notification.suspended"))
                                            .show()
                                        activeInstanceData = null
                                        refreshButtonsState()
                                    }
                                },
                            DialogAction(DialogAction.Type.CANCEL)
                        )
                        .show()
                }
            suspendProcessAction.addEnabledRule { isSuspendActionEnabled }
            suspendBtn.action = suspendProcessAction
            return suspendBtn
        }

    private fun refreshButtonsState() {
        processButtonsLayout.ownComponents
            .filterIsInstance<Button>()
            .mapNotNull { it.action }
            .forEach { it.refreshState() }
    }

    protected val businessKey: String
        get() = editedEntity.toString()

    protected fun prepareProcessVariables(): MutableMap<String, Any> {
        val variables: MutableMap<String, Any> = mutableMapOf()
        variables[annotationProcFormContext.processVariableEntityName] = editedEntity as Any
        variables["author"] = currentAuthentication.user as User
        return variables
    }

    protected fun createTaskButtons(container: ComponentContainer) {
        if (processFormContext != null) {
            //Check if the task is not for the current user
            val task = taskService.createTaskQuery()
                .taskCandidateOrAssigned((currentAuthentication.user as User).id.toString())
                .taskId(processFormContext!!.task.id)
                .active()
                .singleResult()
            val taskData = flowableEntitiesConverter.createTaskData(task)
            if (taskData != null) {
                val outcomes = processFormContext!!.formData.outcomes
                taskButtonsLayout = uiComponents.create(VBoxLayout::class.java).apply {
                    spacing = true
                    setMargin(true, false, false, false)
                }
                outcomes.forEach(Consumer {
                    uiComponents.create(Button::class.java).apply {
                        setWidthFull()
                        icon = it.icon
                        caption = procFormHelper.getMessage(it.caption)
                        id = it.id
                        action = createTaskAction(it)
                    }.let { taskButtonsLayout.add(it) }
                })
                container.add(taskButtonsLayout)
            }
        }
    }

    protected fun createTaskAction(formOutcome: FormOutcome): BaseAction {
        return BaseAction(formOutcome.id)
            .withHandler {
                commitChanges().then {
                    val dynamicFormFieldConfigs: List<DynamicFormFieldConfig> = mutableListOf()

                    processFormContext!!.formData.formParams
                        .filter { "dynamic_fields_config" == it.name }
                        .flatMap { getDialogFields(it.value) }
                        .filterNotNull()
                        .filter { formOutcome.id == it.outcomeId } to dynamicFormFieldConfigs

                    if (dynamicFormFieldConfigs.isNotEmpty()) {
                        showInputDialog(formOutcome, dynamicFormFieldConfigs)
                    } else {
                        completeTask(formOutcome, mutableMapOf())
                    }
                }
            }
    }

    private fun showInputDialog(formOutcome: FormOutcome, formFieldConfigs: List<DynamicFormFieldConfig?>) {
        val inputParameters = arrayOfNulls<InputParameter>(formFieldConfigs.size)
        var i = 0
        val formFieldConfigsSize = formFieldConfigs.size
        while (i < formFieldConfigsSize) {
            val formFieldConfig = formFieldConfigs[i]
            val field = procFormHelper.createComponent(formFieldConfig!!) as Field<*>
            field.setWidthFull()
            field.caption = procFormHelper.getMessage(formFieldConfig.caption!!)
            val inputParameter = InputParameter(formFieldConfig.variableName!!)
                .withField { field }
            inputParameters[i] = inputParameter
            i++
        }
        val taskData = flowableEntitiesConverter.createTaskData(processFormContext!!.task)
        dialogs.createInputDialog(this)
            .withCaption(procFormHelper.getLocTaskName(taskData!!.taskDefinitionKey,processDefinitionKey))
            .withActions(DialogActions.OK_CANCEL)
            .withParameters(*inputParameters)
            .withCloseListener {
                if (it.closedWith(DialogOutcome.OK)) {
                    completeTask(formOutcome,it.values)
                }
            }
            .show()
    }

    private fun completeTask(formOutcome: FormOutcome, processVariables: MutableMap<String, Any>) {
        processFormContext!!.taskCompletion()
            .withOutcome(formOutcome.id)
            .withProcessVariables(processVariables)
            .complete()
        notifications.create(Notifications.NotificationType.TRAY)
            .withCaption(procFormHelper.getMessage("process.notification.taskCompleted"))
            .show()
        removeButtons()
        if (annotationProcFormContext.closeEditorAfterAction)
            this.close(StandardOutcome.COMMIT)
    }

    private fun getDialogFields(formParamName: String): List<DynamicFormFieldConfig?> {
        return GsonBuilder().create().fromJson(
            formParamName,
            TypeToken.getParameterized(MutableList::class.java, DynamicFormFieldConfig::class.java).type
        )
    }

    private fun removeButtons() {
        buttonsContainer.remove(taskButtonsLayout)
    }

    protected val activeProcessInstanceData: ProcessInstanceData?
        get() {
            val processInstance = runtimeService.createProcessInstanceQuery()
                .processDefinitionKey(processDefinitionKey)
                .variableValueEquals(editedEntity)
                .active()
                .orderByStartTime()
                .desc()
                .singleResult()
            return flowableEntitiesConverter.createProcessInstanceData(processInstance)
        }
    protected val isStartActionEnabled: Boolean
        get() = activeInstanceData == null
    protected val isSuspendActionEnabled: Boolean
        get() = activeInstanceData != null

    fun setBeforeProcessStartHandler(beforeProcessStartHandler: Consumer<StandardEditor<T>>?) {
        this.beforeProcessStartHandler = beforeProcessStartHandler
    }
}