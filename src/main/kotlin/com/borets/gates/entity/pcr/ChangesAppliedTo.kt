package com.borets.gates.entity.pcr

import io.jmix.core.metamodel.datatype.impl.EnumClass

enum class ChangesAppliedTo(private val id: String) : EnumClass<String> {
    MODEL("MODEL"),
    SERIES("SERIES"),
    FAMILY("FAMILY");

    override fun getId() = id

    companion object {

        @JvmStatic
        fun fromId(id: String): ChangesAppliedTo? = ChangesAppliedTo.values().find { it.id == id }
    }
}