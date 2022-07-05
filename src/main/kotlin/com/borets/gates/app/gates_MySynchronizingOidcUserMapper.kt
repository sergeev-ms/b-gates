package com.borets.gates.app

import com.borets.gates.entity.User
import io.jmix.core.UnconstrainedDataManager
import io.jmix.core.security.UserRepository
import io.jmix.oidc.claimsmapper.ClaimsRolesMapper
import io.jmix.oidc.usermapper.SynchronizingOidcUserMapper
import org.springframework.security.oauth2.core.oidc.user.OidcUser
import org.springframework.stereotype.Component

@Component("gates_MySynchronizingOidcUserMapper")
class MySynchronizingOidcUserMapper(
    dataManager: UnconstrainedDataManager,
    userRepository: UserRepository,
    claimsRolesMapper: ClaimsRolesMapper
) : SynchronizingOidcUserMapper<User>(dataManager, userRepository, claimsRolesMapper) {
    init {
        isSynchronizeRoleAssignments = true
    }

    override fun getApplicationUserClass(): Class<User> {
        return User::class.java
    }

    override fun populateUserAttributes(oidcUser: OidcUser, jmixUser: User) {
        jmixUser.username = oidcUser.preferredUsername
        jmixUser.firstName = oidcUser.givenName
        jmixUser.lastName = oidcUser.familyName
        jmixUser.email = oidcUser.email
    }
}