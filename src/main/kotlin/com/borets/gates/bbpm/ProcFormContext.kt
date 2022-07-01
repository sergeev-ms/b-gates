package com.borets.gates.bbpm

@Target(AnnotationTarget.ANNOTATION_CLASS, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class ProcFormContext(
    val actionsContainerId: String = "editActions",
    val processVariableEntityName: String = "entity",
    val processDefinitionKey: String,
    val closeEditorAfterAction: Boolean = true
)