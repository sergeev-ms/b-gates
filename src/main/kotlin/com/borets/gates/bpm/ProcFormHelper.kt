package com.borets.gates.bpm

import io.jmix.bpm.data.form.FormField
import io.jmix.bpmui.screen.dynamicform.DynamicFormFieldComponentsFactory
import io.jmix.core.Messages
import org.springframework.stereotype.Component
import javax.inject.Inject

@Component(ProcFormHelper.NAME)
class ProcFormHelper {
    @Inject
    private lateinit var dynamicFormFieldComponentsFactory: DynamicFormFieldComponentsFactory

    @Inject
    private lateinit var messages: Messages

    fun createComponent(dynamicFormFieldConfig: DynamicFormFieldConfig): io.jmix.ui.component.Component {
        val formField = FormField()
        formField.caption = dynamicFormFieldConfig.caption
        formField.isEditable = dynamicFormFieldConfig.isEditable
        formField.isRequired = dynamicFormFieldConfig.isRequired
        formField.type = dynamicFormFieldConfig.fieldType
        formField.id = dynamicFormFieldConfig.variableName
        return dynamicFormFieldComponentsFactory.createComponent(formField)
    }

    fun getMessage(key: String): String {
        return messages.getMessage(PACK, key)
    }

    fun getLocTaskName(key: String, processDefinitionId: String): String {
        val messageKey = TASK_NAME_TEMPLATE.format(processDefinitionId, key)
        return messages.getMessage(PACK, messageKey)
    }

    companion object {
        const val NAME = "gates_BprocFormHelper"
        private const val PACK = "com.borets.gates.bpm"
        private const val TASK_NAME_TEMPLATE = "%s.taskName.%s"
    }
}