package com.borets.gates.entity.pcr

import io.jmix.core.metamodel.datatype.impl.EnumClass

enum class ChangeType(private val id: String) : EnumClass<String> {
    INFO("INFO"),
    PHYSICAL("PHYSICAL");

    override fun getId() = id

    companion object {

        @JvmStatic
        fun fromId(id: String): ChangeType? = ChangeType.values().find { it.id == id }
    }
}