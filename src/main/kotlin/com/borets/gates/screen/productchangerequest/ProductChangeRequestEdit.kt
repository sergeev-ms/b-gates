package com.borets.gates.screen.productchangerequest

import com.borets.addons.pna.entity.Part
import com.borets.addons.pna.entity.PartType
import com.borets.gates.bbpm.ProcFormContext
import com.borets.gates.bbpm.StandardEditorWithProcActions
import io.jmix.ui.screen.*
import com.borets.gates.entity.ProductChangeRequest
import io.jmix.core.DataManager
import io.jmix.core.MetadataTools
import io.jmix.ui.component.HasValue
import io.jmix.ui.component.Label
import org.springframework.beans.factory.annotation.Autowired

@ProcFormContext(processDefinitionKey = "pcr-review", processVariableEntityName = "pcr")
@UiController("gates_ProductChangeRequest.edit")
@UiDescriptor("product-change-request-edit.xml")
@EditedEntityContainer("productChangeRequestDc")
class ProductChangeRequestEdit : StandardEditorWithProcActions<ProductChangeRequest>() {
    @Autowired
    private lateinit var dataManager: DataManager

    @Autowired
    private lateinit var metadataTools: MetadataTools

    @Autowired
    private lateinit var title: Label<String>

    @Subscribe
    private fun onAfterShow(event: AfterShowEvent) {
        title.value = metadataTools.getInstanceName(editedEntity)
    }

    @Install(to = "partField", subject = "searchExecutor")
    private fun partFieldSearchExecutor(searchString: String, searchParams: MutableMap<String, Any>): MutableList<Part> {
        return dataManager.load(Part::class.java)
            .query("e.wtPartNumber like ?1 and e.partType = ?2 order by e.wtPartNumber",
                "%$searchString%", editedEntity.getPartType()
            )
            .list()
    }

    @Subscribe("partTypeField")
    private fun onPartTypeFieldValueChange(event: HasValue.ValueChangeEvent<PartType>) {
        if (event.isUserOriginated)
            editedEntity.part = null
    }

}