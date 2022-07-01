package com.borets.gates.security

import io.jmix.core.JmixOrder
import io.jmix.oidc.claimsmapper.ClaimsRolesMapper
import io.jmix.oidc.claimsmapper.DefaultClaimsRolesMapper
import io.jmix.oidc.userinfo.DefaultJmixOidcUserService
import io.jmix.oidc.userinfo.JmixOidcUserService
import io.jmix.oidc.usermapper.DefaultOidcUserMapper
import io.jmix.security.SecurityConfigurers
import io.jmix.security.role.ResourceRoleRepository
import io.jmix.security.role.RowLevelRoleRepository
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository
import org.springframework.security.web.DefaultRedirectStrategy

@Configuration
open class BoretsOidcConfiguration {
    @Bean
    open fun claimsRolesMapper(
        resourceRoleRepository: ResourceRoleRepository,
        rowLevelRowRepository: RowLevelRoleRepository
    ): ClaimsRolesMapper = DefaultClaimsRolesMapper(resourceRoleRepository, rowLevelRowRepository)

    @Bean
    open fun oidcUserService(oidcUserMapper: DefaultOidcUserMapper) = DefaultJmixOidcUserService(oidcUserMapper)

    @Bean
    open fun userMapper(claimsRolesMapper: ClaimsRolesMapper) = DefaultOidcUserMapper(claimsRolesMapper)

    @EnableWebSecurity
    @Order(JmixOrder.HIGHEST_PRECEDENCE + 100)
    open class BoretsOAuth2LoginSecurityConfiguration : WebSecurityConfigurerAdapter() {
        @Autowired
        lateinit var jmixOidcUserService: JmixOidcUserService

        @Autowired
        lateinit var clientRegistrationRepository: ClientRegistrationRepository

        override fun configure(httpSecurity: HttpSecurity) {
            http.apply(SecurityConfigurers.uiSecurity())
                .and()
                .oauth2Login { configurer ->
                    configurer.userInfoEndpoint()
                        .oidcUserService(jmixOidcUserService)
                        .and()
                        .successHandler { request, response, auth ->
                            DefaultRedirectStrategy().sendRedirect(request, response, "/#main")
                        }
                }
                .logout { configurer ->
                    configurer.logoutSuccessHandler(oidcLogoutSuccessHandler())
                }
            http.csrf().disable()
        }

        private fun oidcLogoutSuccessHandler(): OidcClientInitiatedLogoutSuccessHandler {
            val successHandler = OidcClientInitiatedLogoutSuccessHandler(clientRegistrationRepository)
            successHandler.setPostLogoutRedirectUri("{baseUrl}")
            return successHandler
        }
    }

}