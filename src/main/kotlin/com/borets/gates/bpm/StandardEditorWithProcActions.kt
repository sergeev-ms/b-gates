package com.borets.gates.bpm

import com.borets.gates.entity.User
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import io.jmix.bpm.data.form.FormData
import io.jmix.bpm.data.form.FormOutcome
import io.jmix.bpm.entity.ProcessInstanceData
import io.jmix.bpm.processform.ProcessFormDataExtractor
import io.jmix.bpm.util.FlowableEntitiesConverter
import io.jmix.bpmui.event.TaskCompletedUiEvent
import io.jmix.bpmui.processform.ProcessFormContext
import io.jmix.bpmui.processform.ProcessFormScreenOptions
import io.jmix.bpmui.processform.TaskCompletion
import io.jmix.core.MetadataTools
import io.jmix.core.security.CurrentAuthentication
import io.jmix.ui.Dialogs
import io.jmix.ui.Notifications
import io.jmix.ui.UiComponents
import io.jmix.ui.UiEventPublisher
import io.jmix.ui.action.Action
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
import io.jmix.ui.screen.MapScreenOptions
import io.jmix.ui.screen.StandardEditor
import io.jmix.ui.screen.StandardOutcome
import io.jmix.ui.screen.Subscribe
import io.jmix.ui.util.OperationResult
import org.flowable.engine.RuntimeService
import org.flowable.engine.TaskService
import org.flowable.engine.runtime.ProcessInstance
import org.flowable.task.api.Task
import org.springframework.beans.factory.annotation.Autowired
import java.util.function.Consumer

abstract class StandardEditorWithProcActions<T> : StandardEditor<T>() {
    @Autowired
    protected lateinit var runtimeService: RuntimeService
    @Autowired
    private lateinit var notifications: Notifications
    @Autowired
    private lateinit var uiComponents: UiComponents
    @Autowired
    private lateinit var dialogs: Dialogs
    @Autowired
    private lateinit var taskService: TaskService
    @Autowired
    private lateinit var flowableEntitiesConverter: FlowableEntitiesConverter
    @Autowired
    private lateinit var currentAuthentication: CurrentAuthentication
    @Autowired
    private lateinit var procFormHelper: ProcFormHelper
    @Autowired
    protected lateinit var eventPublisher: UiEventPublisher
    @Autowired
    protected lateinit var processFormDataExtractor: ProcessFormDataExtractor
    @Autowired
    private lateinit var taskCompletion: TaskCompletion
    @Autowired
    private lateinit var metadataTools: MetadataTools

    private lateinit var annotationProcFormContext: ProcFormContext
    private lateinit var buttonsContainer: ComponentContainer
    private lateinit var taskButtonsLayout: VBoxLayout
    private lateinit var processButtonsLayout: VBoxLayout
    private lateinit var processDefinitionKey: String

    private var beforeProcessStartHandler: Consumer<StandardEditor<T>>? = null

    private var task: Task? = null
    private var isOpenedFromTask: Boolean = false
    protected var processVariables: Map<String, Any> = mutableMapOf()
    private var activeProcInstance: ProcessInstance? = null

    @Subscribe
    fun afterInit(event: AfterInitEvent) {
        annotationProcFormContext = javaClass.getAnnotation(ProcFormContext::class.java)
        //component container to put Buttons
        buttonsContainer = window.getComponentNN(annotationProcFormContext.actionsContainerId) as ComponentContainer
        processDefinitionKey = annotationProcFormContext.processDefinitionKey

        //Screen was opened from Task entity
        if (event.options is MapScreenOptions && (event.options as MapScreenOptions).params.containsKey("task")) {
            isOpenedFromTask = true
            task = (event.options as MapScreenOptions).params["task"] as Task
            processVariables = runtimeService.getVariables(task?.executionId)

            activeProcInstance = runtimeService.createProcessInstanceQuery()
                .processInstanceId(task!!.processInstanceId)
                .singleResult()

            //if the screen is opened from Task
            @Suppress("UNCHECKED_CAST")
            val entity = processVariables[annotationProcFormContext.processVariableEntityName] as T
            setEntityToEdit(entity)

        }
    }

    @Subscribe
    fun afterShow(@Suppress("UNUSED_PARAMETER") event: AfterShowEvent) {
        if (!isOpenedFromTask) {
            //Screen was opened from browse-screen. Try to find active process and task for current user
            activeProcInstance = runtimeService.createProcessInstanceQuery()
                .processDefinitionKey(processDefinitionKey)
                .variableValueEquals(annotationProcFormContext.processVariableEntityName, editedEntity)
                .orderByStartTime()
                .desc()
                .singleResult()

            if (activeProcInstance != null) {
                task = taskService.createTaskQuery()
                    .processInstanceId(activeProcInstance!!.id)
                    .taskCandidateOrAssigned((currentAuthentication.user as User).username)
                    .active()
                    .singleResult()
            }
        }

        createProcessButtons()
        createTaskButtons()

        refreshButtonsState()
    }

    protected fun getProcessInstanceDataById(processInstanceId: String?): ProcessInstanceData? {
        val processInstance = runtimeService.createProcessInstanceQuery()
            .processInstanceId(processInstanceId)
            .singleResult()
        return flowableEntitiesConverter.createProcessInstanceData(processInstance)
    }

    protected fun createProcessButtons() {
        processButtonsLayout = uiComponents.create(VBoxLayout::class.java).apply {
            spacing = true
            setMargin(true, false, false, false)
        }.also {
            it.add(startButton, suspendBtn, activateBtn, cancelBtn)
        }
        buttonsContainer.add(processButtonsLayout)
    }

    private val startButton: Button
        get() {
            return uiComponents.create(Button::class.java).apply {
                id = "startProcessBtn"
                caption = procFormHelper.getMessage("process.startProcessBtn")
                icon = JmixIcon.STEP_FORWARD.source()
                setWidthFull()
                action = BaseAction("startProcess")
                    .withHandler {
                        if (beforeProcessStartHandler != null)
                            beforeProcessStartHandler!!.accept(this@StandardEditorWithProcActions)
                        val operationResult: OperationResult =
                            if (annotationProcFormContext.closeEditorAfterAction) closeWithCommit()
                            else commitChanges()
                        if (OperationResult.Status.SUCCESS == operationResult.status) {
                            val processVariables: Map<String, Any> = prepareProcessVariables()
                            activeProcInstance =
                                runtimeService.startProcessInstanceByKey(processDefinitionKey, businessKey, processVariables)

                            notifications.create(Notifications.NotificationType.TRAY)
                                .withCaption(procFormHelper.getMessage("process.notification.started"))
                                .show()
                            refreshButtonsState()
                        }
                    }.apply {
                        addEnabledRule { isStartActionEnabled }
                    }
            }
        }

    //Dialogs.MessageType.WARNING
    private val cancelBtn: Button
        get() {
            return uiComponents.create(Button::class.java).apply {
                id = "cancelProcessBtn"
                caption = procFormHelper.getMessage("process.cancelProcessBtn")
                icon = JmixIcon.STOP.source()
                setWidthFull()
                action = BaseAction("cancelProcess")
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
                                            if (activeProcInstance != null) {
                                                runtimeService.deleteProcessInstance(activeProcInstance!!.id, null)
                                                notifications.create(Notifications.NotificationType.TRAY)
                                                    .withCaption(procFormHelper.getMessage("process.notification.canceled"))
                                                    .show()
                                                activeProcInstance = null
                                                refreshButtonsState()
                                            }
                                        }
                                    },
                                DialogAction(DialogAction.Type.CANCEL)
                            )
                            .show()
                    }
                    .apply { addEnabledRule { !isStartActionEnabled } }
            }
        }

    //Dialogs.MessageType.CONFIRMATION
    private val suspendBtn: Button
        get() {
            return uiComponents.create(Button::class.java).apply {
                id = "suspendProcessBtn"
                caption = procFormHelper.getMessage("process.suspendProcessBtn")
                icon = JmixIcon.PAUSE.source()
                setWidthFull()
                action = BaseAction("suspendProcess")
                    .withHandler {
                        dialogs.createOptionDialog() //Dialogs.MessageType.CONFIRMATION
                            .withCaption(procFormHelper.getMessage("suspendProcessBtn.confirmationDialog.caption"))
                            .withMessage(procFormHelper.getMessage("suspendProcessBtn.confirmationDialog.message"))
                            .withActions(
                                DialogAction(DialogAction.Type.OK)
                                    .withHandler {
                                        if (activeProcInstance != null) {
                                            val operationResult: OperationResult =
                                                if (annotationProcFormContext.closeEditorAfterAction) closeWithCommit()
                                                else commitChanges()
                                            if (OperationResult.Status.SUCCESS == operationResult.status) {
                                                runtimeService.suspendProcessInstanceById(activeProcInstance!!.id)
                                                notifications.create(Notifications.NotificationType.TRAY)
                                                    .withCaption(procFormHelper.getMessage("process.notification.suspended"))
                                                    .show()

                                                refreshButtonsState()
                                            }
                                        }
                                    },
                                DialogAction(DialogAction.Type.CANCEL)
                            )
                            .show()
                    }.apply { addEnabledRule { isSuspendActionEnabled } }
            }
        }

    //Dialogs.MessageType.CONFIRMATION
    private val activateBtn: Button
        get() {
            return uiComponents.create(Button::class.java).apply {
                id = "activateProcessBtn"
                caption = procFormHelper.getMessage("process.activateProcessBtn")
                icon = JmixIcon.PLAY.source()
                setWidthFull()
                action = BaseAction("activateProcess")
                    .withHandler {
                        if (activeProcInstance != null) {
                            val operationResult: OperationResult =
                                if (annotationProcFormContext.closeEditorAfterAction) closeWithCommit()
                                else commitChanges()
                            if (OperationResult.Status.SUCCESS == operationResult.status) {
                                runtimeService.activateProcessInstanceById(activeProcInstance!!.id)
                                notifications.create(Notifications.NotificationType.TRAY)
                                    .withCaption(procFormHelper.getMessage("process.notification.activated"))
                                    .show()

                                refreshButtonsState()
                            }
                        }
                    }
                    .apply { addEnabledRule { isActivateActionEnabled } }
            }
        }

    private fun refreshButtonsState() {
        processButtonsLayout.ownComponents
            .filterIsInstance<Button>()
            .mapNotNull { it.action }
            .forEach { it.refreshState() }
    }

    protected val businessKey: String
        get() = processDefinitionKey + ":" + metadataTools.getInstanceName(editedEntity)

    protected fun prepareProcessVariables(): MutableMap<String, Any> {
        val variables: MutableMap<String, Any> = mutableMapOf()
        variables[annotationProcFormContext.processVariableEntityName] = editedEntity as Any
        return variables
    }

    protected fun createTaskButtons() {
        if (task != null) {
            //Current task. If screen was opened from task, take it from options
            //otherwise query by processInstanceId
            taskButtonsLayout = uiComponents.create(VBoxLayout::class.java).apply {
                spacing = true
                setMargin(true, false, false, false)
            }

            val taskFormData = processFormDataExtractor.getTaskFormData(task!!.id)
            val outcomes = taskFormData?.outcomes!!

            if (outcomes.isNotEmpty()) {
                outcomes.forEach {
                    uiComponents.create(Button::class.java).apply {
                        setWidthFull()
                        icon = it.icon
                        caption = procFormHelper.getMessage(it.caption)
                        id = it.id
                        action = createTaskAction(task!!, taskFormData, it)
                    }.let { taskButtonsLayout.add(it) }
                }
            } else {
                uiComponents.create(Button::class.java).apply {
                    setWidthFull()
                    icon = JmixIcon.STEP_FORWARD.source()
                    caption = "Complete"
                    id = "completeTaskBtn"
                    action = createCompleteTaskAction(task!!)
                }.let { taskButtonsLayout.add(it) }
            }

            buttonsContainer.add(taskButtonsLayout)
        }
    }

    protected fun createTaskAction(task: Task, formData: FormData, outcome: FormOutcome): BaseAction {
        return BaseAction(outcome.id)
            .withHandler {
                commitChanges().then {
                    val dynamicFormFieldConfigs: List<DynamicFormFieldConfig> = mutableListOf()

                    formData.formParams
                        .filter { "dynamic_fields_config" == it.name }
                        .flatMap { getDialogFields(it.value) }
                        .filterNotNull()
                        .filter { outcome.id == it.outcomeId } to dynamicFormFieldConfigs

                    if (dynamicFormFieldConfigs.isNotEmpty()) {
                        showInputDialog(task, outcome, dynamicFormFieldConfigs)
                    } else {
                        completeTask(task, outcome, mutableMapOf())
                    }
                }
            }
    }

    protected fun createCompleteTaskAction(task: Task): Action {
        return BaseAction("completeTaskAction")
            .withHandler {
                commitChanges().then {
                    completeTaskWithNoOutcome(task)
                }
            }
    }

    protected fun completeTaskWithNoOutcome(task: Task) {
        taskService.complete(task.id)
        eventPublisher.publishEvent(TaskCompletedUiEvent(this, task))
        showTaskCompletionNotification("process.notification.taskCompleted")
        removeButtons()
        if (annotationProcFormContext.closeEditorAfterAction)
            this.close(StandardOutcome.COMMIT)
    }


    private fun showInputDialog(task: Task, formOutcome: FormOutcome, formFieldConfigs: List<DynamicFormFieldConfig>) {
        val inputParameters = formFieldConfigs.map {
            (procFormHelper.createComponent(it) as Field<*>).apply {
                this.setWidthFull()
                this.caption = procFormHelper.getMessage(it.caption!!)
            }.run {
                InputParameter(it.variableName!!).withField { this }
            }
        }.toTypedArray()


        dialogs.createInputDialog(this)
            .withCaption(procFormHelper.getLocTaskName(task.taskDefinitionKey, processDefinitionKey))
            .withActions(DialogActions.OK_CANCEL)
            .withParameters(*inputParameters)
            .withCloseListener {
                if (it.closedWith(DialogOutcome.OK)) {
                    completeTask(task, formOutcome,it.values)
                }
            }
            .show()
    }

    private fun completeTask(task: Task, outcome: FormOutcome, processVariables: MutableMap<String, Any>) {
        //try to use TaskService
        taskCompletion.withTask(task)
            .withOutcome(outcome.id)
            .withProcessVariables(processVariables)
            .complete()

        showTaskCompletionNotification("process.notification.taskCompleted")
        removeButtons()
        if (annotationProcFormContext.closeEditorAfterAction)
            closeWithDefaultAction()
    }

    private fun showTaskCompletionNotification(messageKey: String) {
        notifications.create(Notifications.NotificationType.TRAY)
            .withCaption(procFormHelper.getMessage(messageKey))
            .show()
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
        get() = activeProcInstance == null
    protected val isSuspendActionEnabled: Boolean
        get() = activeProcInstance != null && !activeProcInstance!!.isSuspended
    protected val isActivateActionEnabled: Boolean
        get() = activeProcInstance != null && activeProcInstance!!.isSuspended

    fun setBeforeProcessStartHandler(beforeProcessStartHandler: Consumer<StandardEditor<T>>) {
        this.beforeProcessStartHandler = beforeProcessStartHandler
    }
}