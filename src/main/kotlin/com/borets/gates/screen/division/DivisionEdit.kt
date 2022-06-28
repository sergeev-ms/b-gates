package com.borets.gates.screen.division

import io.jmix.ui.screen.*
import com.borets.gates.entity.Division

@UiController("gates_Division.edit")
@UiDescriptor("division-edit.xml")
@EditedEntityContainer("divisionDc")
class DivisionEdit : StandardEditor<Division>()