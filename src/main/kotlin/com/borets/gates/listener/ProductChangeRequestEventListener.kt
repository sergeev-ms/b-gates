package com.borets.gates.listener

import com.borets.gates.entity.ProductChangeRequest
import io.jmix.core.event.EntitySavingEvent
import io.jmix.data.Sequence
import io.jmix.data.Sequences
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component
import javax.inject.Inject

private const val PREFIX = "PCR"
private const val NUMBER_TEMPLATE = "PCR.%04d"

@Component("gates_ProductChangeRequestEventListener")
open class ProductChangeRequestEventListener {
    @Inject
    private lateinit var sequences: Sequences

    @EventListener
    open fun onProductChangeRequestSaving(event: EntitySavingEvent<ProductChangeRequest>) {
        if (event.isNewEntity) {
            val sequence = Sequence.withName(PREFIX)
            event.entity.number = NUMBER_TEMPLATE.format(sequences.createNextValue(sequence))
        }
    }
}