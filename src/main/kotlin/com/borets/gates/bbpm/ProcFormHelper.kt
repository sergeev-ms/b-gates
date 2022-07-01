package com.borets.gates.bbpm

import io.jmix.bpm.data.form.FormField
import io.jmix.bpmui.screen.dynamicform.DynamicFormFieldComponentsFactory
import io.jmix.core.Messages
import org.springframework.stereotype.Component
import javax.inject.Inject

@Component(ProcFormHelper.NAME)
class ProcFormHelper {
    @Inject
    private val dynamicFormFieldComponentsFactory: DynamicFormFieldComponentsFactory? = null

    @Inject
    private val messages: Messages? = null
    fun createComponent(dynamicFormFieldConfig: DynamicFormFieldConfig): io.jmix.ui.component.Component {
        val formField = FormField()
        formField.caption = dynamicFormFieldConfig.caption
        formField.isEditable = dynamicFormFieldConfig.isEditable
        formField.isRequired = dynamicFormFieldConfig.isRequired
        formField.type = dynamicFormFieldConfig.fieldType
        formField.id = dynamicFormFieldConfig.variableName
        return dynamicFormFieldComponentsFactory!!.createComponent(formField)
    }

    fun getMessage(key: String): String {
        return messages!!.getMessage(PACK, key)
    }

    fun getLocTaskName(key: String?, processDefinitionId: String?): String {
        val messageKey = String.format("%s.taskName.%s", processDefinitionId, key)
        return messages!!.getMessage(PACK, messageKey)
    }

    companion object {
        const val NAME = "npd_BprocFormHelper"
        private const val PACK = "com.borets.npd.web.bprocext.locale"
    }
}