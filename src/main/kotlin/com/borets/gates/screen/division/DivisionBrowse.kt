package com.borets.gates.screen.division

import io.jmix.ui.screen.*
import com.borets.gates.entity.Division

@UiController("gates_Division.browse")
@UiDescriptor("division-browse.xml")
@LookupComponent("divisionsTable")
class DivisionBrowse : StandardLookup<Division>()