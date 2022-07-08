package com.borets.gates.bpm.formcreator

import io.jmix.bpmui.processform.screencreator.ProcessFormScreenCreator
import io.jmix.bpmui.processform.screencreator.ProcessFormScreenCreator.CreationContext
import io.jmix.ui.ScreenBuilders
import io.jmix.ui.screen.MapScreenOptions
import io.jmix.ui.screen.OpenMode
import io.jmix.ui.screen.Screen
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import javax.inject.Inject

@Component("gates_BoretsBpmProcessFormScreenCreator")
@Order(Ordered.LOWEST_PRECEDENCE - 10)
class BoretsBpmProcessFormScreenCreator : ProcessFormScreenCreator {
    @Inject
    private lateinit var screenBuilders: ScreenBuilders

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
        return screenBuilders.screen(creationContext.frameOwner)
            .withScreenId(creationContext.formData!!.screenId)
            .withOptions(MapScreenOptions(mutableMapOf(Pair<String, Any>("task", creationContext.task))))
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