package com.borets.gates.bpm.formcreator

import io.jmix.bpmui.processform.ProcessFormContextObjectFactory
import io.jmix.bpmui.processform.ProcessFormScreenOptions
import io.jmix.bpmui.processform.screencreator.ProcessFormScreenCreator
import io.jmix.bpmui.processform.screencreator.ProcessFormScreenCreator.CreationContext
import io.jmix.ui.ScreenBuilders
import io.jmix.ui.screen.OpenMode
import io.jmix.ui.screen.Screen
import org.flowable.engine.RepositoryService
import org.flowable.engine.RuntimeService
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import javax.inject.Inject

@Component("gates_BoretsBpmProcessFormScreenCreator")
@Order(Ordered.LOWEST_PRECEDENCE - 10)
class BoretsBpmProcessFormScreenCreator : ProcessFormScreenCreator {
    @Inject
    private lateinit var screenBuilders: ScreenBuilders
    @Inject
    private lateinit var runtimeService: RuntimeService
    @Autowired
    private lateinit var processFormContextObjectFactory: ProcessFormContextObjectFactory
    @Autowired
    private lateinit var repositoryServiceBean: RepositoryService


    override fun isApplicableFor(): String {
        return "custom"
    }

    override fun createStartProcessScreen(creationContext: CreationContext): Screen {
        return screenBuilders.screen(creationContext.frameOwner)
            .withScreenId(creationContext.formData!!.screenId)
            .withOpenMode(OpenMode.DIALOG)
            .build()
    }

    override fun createUserTaskScreen(creationContext: CreationContext): Screen {
        val processFormContext = processFormContextObjectFactory.prototype
        processFormContext.task = creationContext.task
        //        fillFormParamValuesForTaskForm(creationContext.getFormData(), creationContext.getTask().getExecutionId());
        processFormContext.formData = creationContext.formData!!
        processFormContext.processDefinition =
            repositoryServiceBean.getProcessDefinition(creationContext.task.processDefinitionId)
        processFormContext.setFrameOwner(creationContext.frameOwner)
        val processVariables = runtimeService.getVariables(creationContext.task.executionId)
        val processFormScreenOptions = ProcessFormScreenOptions(processFormContext, processVariables)
        return screenBuilders.screen(creationContext.frameOwner)
            .withScreenId(creationContext.formData!!.screenId)
            .withOptions(processFormScreenOptions)
            .withOpenMode(OpenMode.NEW_TAB)
            .build()
    }

//    protected void fillFormParamValuesForTaskForm(FormData formData, String executionId) {
    //        for (FormParam formParam : formData.getFormParams()) {
    //            if (formParam.getValueSource() == FormParamValueSource.PROCESS_VARIABLE && !Strings.isNullOrEmpty(formParam.getValue())) {
    //                formParam.setEvaluatedValue(runtimeService.getVariable(executionId, formParam.getValue()));
    //            } else if (formParam.getValueSource() == FormParamValueSource.DIRECT_VALUE) {
    //                formParam.setEvaluatedValue(formParam.getValue());
    //            }
    //        }
    //    }
}