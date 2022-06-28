package com.borets.gates.screen.productchangerequest

import io.jmix.ui.screen.*
import com.borets.gates.entity.ProductChangeRequest

@UiController("gates_ProductChangeRequest.browse")
@UiDescriptor("product-change-request-browse.xml")
@LookupComponent("productChangeRequestsTable")
class ProductChangeRequestBrowse : StandardLookup<ProductChangeRequest>()