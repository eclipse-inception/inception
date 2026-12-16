/*
 * Copyright (c) Contributors to the Eclipse Foundation
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information regarding copyright ownership.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package de.tudarmstadt.ukp.clarin.webanno.security.preauth;

import static de.tudarmstadt.ukp.clarin.webanno.security.Realm.REALM_PREAUTH;
import static de.tudarmstadt.ukp.clarin.webanno.security.model.Role.ROLE_ADMIN;
import static de.tudarmstadt.ukp.clarin.webanno.security.model.Role.ROLE_USER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.security.authentication.AuthenticationEventPublisher;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DefaultAuthenticationEventPublisher;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.security.config.InceptionSecurityAutoConfiguration;
import de.tudarmstadt.ukp.clarin.webanno.security.config.PreauthenticationProperties;
import de.tudarmstadt.ukp.clarin.webanno.security.config.SecurityAutoConfiguration;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User_;
import de.tudarmstadt.ukp.inception.support.spring.ApplicationContextProvider;

@Transactional
@DataJpaTest( //
        showSql = false, //
        properties = { //
                "auth.mode=preauth", //
                "spring.liquibase.enabled=false", //
                "spring.main.banner-mode=off" })
@ImportAutoConfiguration({ //
        SecurityAutoConfiguration.class, //
        InceptionSecurityAutoConfiguration.class })
@EntityScan(basePackages = { //
        "de.tudarmstadt.ukp.clarin.webanno.security.model" })
class ShibbolethRequestHeaderAuthenticationFilterTest
{
    private static final String USERNAME = "ThatGuy";

    @Autowired
    UserDao userService;

    @Autowired
    ShibbolethRequestHeaderAuthenticationFilter sut;

    ClientRegistration clientRegistration;
    OAuth2AccessToken oAuth2AccessToken;
    OidcIdToken oidcIdToken;

    @BeforeEach
    void setup()
    {
        userService.delete(USERNAME);
    }

    @Test
    void thatUserIsCreatedIfMissing()
    {
        assertThat(userService.get(USERNAME)) //
                .as("User should not exist when test starts").isNull();

        sut.loadUser(USERNAME);

        var autoCreatedUser = userService.get(USERNAME);
        assertThat(autoCreatedUser) //
                .as("User should have been created as part of the authentication")
                .usingRecursiveComparison() //
                .ignoringFields(User_.CREATED, User_.UPDATED, User_.PASSWORD, "passwordEncoder") //
                .isEqualTo(User.builder() //
                        .withUsername(USERNAME) //
                        .withRealm(REALM_PREAUTH).withRoles(Set.of(ROLE_USER)) //
                        .withEnabled(true) //
                        .build());

        assertThat(UserDao.userHasNoPassword(autoCreatedUser)) //
                .as("Auto-created external users should be created without password") //
                .isTrue();
    }

    @Test
    void thatLoginWithExistingUserIsPossible()
    {
        userService.create(User.builder() //
                .withUsername(USERNAME) //
                .withRealm(REALM_PREAUTH) //
                .withRoles(Set.of(ROLE_USER)) //
                .withEnabled(true) //
                .build());

        assertThat(userService.get(USERNAME)) //
                .as("User should exist when test starts").isNotNull();

        assertThatNoException().isThrownBy(() -> sut.loadUser(USERNAME));
    }

    @Test
    void thatAccessToDisabledUserIsDenied()
    {
        userService.create(User.builder() //
                .withUsername(USERNAME) //
                .withEnabled(false) //
                .build());

        assertThatExceptionOfType(BadCredentialsException.class) //
                .isThrownBy(() -> sut.loadUser(USERNAME)) //
                .withMessageContaining("Realm mismatch");
    }

    @Test
    void thatUserWithFunkyUsernameIsDeniedAccess()
    {
        assertThatExceptionOfType(BadCredentialsException.class) //
                .isThrownBy(() -> sut.loadUser("/etc/passwd")) //
                .withMessageContaining("Illegal username");

        assertThatExceptionOfType(BadCredentialsException.class) //
                .isThrownBy(() -> sut.loadUser("../escape.zip")) //
                .withMessageContaining("Illegal username");

        assertThatExceptionOfType(BadCredentialsException.class) //
                .isThrownBy(() -> sut.loadUser("")) //
                .withMessageContaining("Username cannot be empty");

        assertThatExceptionOfType(BadCredentialsException.class) //
                .isThrownBy(() -> sut.loadUser("*".repeat(2000))) //
                .withMessageContaining("Illegal username");

        assertThatExceptionOfType(BadCredentialsException.class) //
                .isThrownBy(() -> sut.loadUser("mel\0ove")) //
                .withMessageContaining("Illegal username");

        assertThat(userService.list()).isEmpty();
    }

    @Nested
    @TestPropertySource(properties = "auth.preauth.newuser.roles=ROLE_USER,ROLE_ADMIN")
    class WithExtraRoles
    {
        @Test
        void thatConfiguredRolesAreAssignedToNewUser()
        {
            sut.loadUser(USERNAME);

            assertThat(userService.get(USERNAME).getRoles()) //
                    .as("Auto-created user should have the configured extra roles") //
                    .containsExactlyInAnyOrder(ROLE_USER, ROLE_ADMIN);
        }
    }

    @SpringBootConfiguration
    @AutoConfigurationPackage
    public static class SpringConfig
    {
        @Bean
        ApplicationContextProvider applicationContextProvider()
        {
            return new ApplicationContextProvider();
        }

        @Bean
        ShibbolethRequestHeaderAuthenticationFilter ShibbolethRequestHeaderAuthenticationFilter(
                UserDao aUserService, AuthenticationConfiguration aAuthenticationConfiguration,
                PreauthenticationProperties aPreauthenticationProperties)
            throws Exception
        {
            var sut = new ShibbolethRequestHeaderAuthenticationFilter();
            sut.setUserRepository(aUserService);
            sut.setAuthenticationManager(aAuthenticationConfiguration.getAuthenticationManager());
            sut.setPreauthenticationProperties(aPreauthenticationProperties);
            return sut;
        }

        @Bean
        AuthenticationEventPublisher authenticationEventPublisher()
        {
            return new DefaultAuthenticationEventPublisher();
        }
    }
}
