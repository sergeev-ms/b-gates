package com.borets.gates.screen.user

import com.borets.gates.entity.User
import io.jmix.ui.navigation.Route
import io.jmix.ui.screen.*

@UiController("gates_User.browse")
@UiDescriptor("user-browse.xml")
@LookupComponent("usersTable")
@Route("users")
open class UserBrowse : StandardLookup<User>()