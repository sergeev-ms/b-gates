package com.borets.gates.entity.pcr

import io.jmix.core.metamodel.datatype.impl.EnumClass

enum class FinancialImpact(private val id: Int) : EnumClass<Int> {
    LEVEL_0(0),
    LEVEL_1(10),
    LEVEL_2(20),
    LEVEL_3(30),
    LEVEL_4(40);

    override fun getId() = id

    companion object {

        @JvmStatic
        fun fromId(id: Int): FinancialImpact? = FinancialImpact.values().find { it.id == id }
    }
}