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
package de.tudarmstadt.ukp.clarin.webanno.webapp.remoteapi.aero;

import static de.tudarmstadt.ukp.clarin.webanno.security.model.Role.ROLE_ADMIN;
import static de.tudarmstadt.ukp.clarin.webanno.security.model.Role.ROLE_REMOTE;
import static de.tudarmstadt.ukp.clarin.webanno.security.model.Role.ROLE_USER;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Bean;
import org.springframework.security.authentication.AuthenticationEventPublisher;
import org.springframework.security.authentication.DefaultAuthenticationEventPublisher;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.context.WebApplicationContext;

import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.search.config.SearchServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.support.deployment.DeploymentModeServiceImpl;

@ActiveProfiles(DeploymentModeServiceImpl.PROFILE_AUTH_MODE_DATABASE)
@SpringBootTest( //
        webEnvironment = WebEnvironment.MOCK, //
        properties = { //
                "spring.main.banner-mode=off", //
                "remote-api.enabled=true" })
@EnableWebSecurity
@EnableAutoConfiguration( //
        exclude = { //
                SearchServiceAutoConfiguration.class })
@EntityScan({ //
        "de.tudarmstadt.ukp.inception", //
        "de.tudarmstadt.ukp.clarin.webanno" })
@TestMethodOrder(MethodOrderer.MethodName.class)
@DirtiesContext(classMode = ClassMode.BEFORE_EACH_TEST_METHOD)
public class AeroPermissionControllerTest
{
    static @TempDir Path tempFolder;

    @DynamicPropertySource
    static void registerDynamicProperties(DynamicPropertyRegistry registry)
    {
        registry.add("repository.path", () -> tempFolder.toAbsolutePath().toString());
    }

    private @Autowired WebApplicationContext context;
    private @Autowired UserDao userRepository;

    private MockAeroClient adminActor;
    private MockAeroClient userActor;

    @BeforeEach
    public void setup() throws Exception
    {
        adminActor = new MockAeroClient(context, "admin", "ADMIN", "REMOTE");
        userActor = new MockAeroClient(context, "user", "USER", "REMOTE");

        userRepository.create(new User("admin", ROLE_ADMIN, ROLE_REMOTE));
        userRepository.create(new User("user", ROLE_USER, ROLE_REMOTE));

        adminActor.createProject("project1").andExpect(status().isCreated())
                .andExpect(content().contentType(APPLICATION_JSON_VALUE))
                .andExpect(jsonPath("$.body.id").value("1"))
                .andExpect(jsonPath("$.body.name").value("project1"));
    }

    @Test
    public void testGrantAndRevokePermissions() throws Exception
    {
        adminActor.listPermissionsForUser(1, "user") //
                .andExpect(status().isOk()) //
                .andExpect(content().contentType(APPLICATION_JSON_VALUE))
                .andExpect(jsonPath("$.body").isEmpty());

        adminActor.grantProjectRole(1, "user", "ANNOTATOR", "CURATOR") //
                .andExpect(status().isOk()) //
                .andExpect(content().contentType(APPLICATION_JSON_VALUE))
                .andExpect(jsonPath("$.body[0].project").value("1"))
                .andExpect(jsonPath("$.body[0].user").value("user"))
                .andExpect(jsonPath("$.body[0].role").value("CURATOR"))
                .andExpect(jsonPath("$.body[1].project").value("1"))
                .andExpect(jsonPath("$.body[1].user").value("user"))
                .andExpect(jsonPath("$.body[1].role").value("ANNOTATOR"));

        adminActor.revokeProjectRole(1, "user", "CURATOR") //
                .andExpect(status().isOk()) //
                .andExpect(content().contentType(APPLICATION_JSON_VALUE))
                .andExpect(jsonPath("$.body[0].project").value("1"))
                .andExpect(jsonPath("$.body[0].user").value("user"))
                .andExpect(jsonPath("$.body[0].role").value("ANNOTATOR"));

        adminActor.revokeProjectRole(1, "user", "ANNOTATOR") //
                .andExpect(status().isOk()) //
                .andExpect(content().contentType(APPLICATION_JSON_VALUE))
                .andExpect(jsonPath("$.body").isEmpty());
    }

    @Test
    public void testPermissionListAll() throws Exception
    {
        adminActor.grantProjectRole(1, "user", "ANNOTATOR", "CURATOR") //
                .andExpect(status().isOk());

        adminActor.listPermissionsForProject(1) //
                .andExpect(status().isOk()) //
                .andExpect(content().contentType(APPLICATION_JSON_VALUE))
                .andExpect(jsonPath("$.body[0].project").value("1"))
                .andExpect(jsonPath("$.body[0].user").value("admin"))
                .andExpect(jsonPath("$.body[0].role").value("MANAGER"))
                .andExpect(jsonPath("$.body[1].project").value("1"))
                .andExpect(jsonPath("$.body[1].user").value("admin"))
                .andExpect(jsonPath("$.body[1].role").value("CURATOR"))
                .andExpect(jsonPath("$.body[2].project").value("1"))
                .andExpect(jsonPath("$.body[2].user").value("admin"))
                .andExpect(jsonPath("$.body[2].role").value("ANNOTATOR"))
                .andExpect(jsonPath("$.body[3].project").value("1"))
                .andExpect(jsonPath("$.body[3].user").value("user"))
                .andExpect(jsonPath("$.body[3].role").value("CURATOR"))
                .andExpect(jsonPath("$.body[4].project").value("1"))
                .andExpect(jsonPath("$.body[4].user").value("user"))
                .andExpect(jsonPath("$.body[4].role").value("ANNOTATOR"));
    }

    @Test
    public void thatEmptyRolesIsNoOp() throws Exception
    {
        adminActor.grantProjectRole(1, "user", "ANNOTATOR", "CURATOR") //
                .andExpect(status().isOk());

        // Assigning with no roles must not fail and must leave the permissions unchanged.
        adminActor.grantProjectRoleWithoutRoles(1, "user") //
                .andExpect(status().isOk()) //
                .andExpect(content().contentType(APPLICATION_JSON_VALUE))
                .andExpect(jsonPath("$.body[0].role").value("CURATOR"))
                .andExpect(jsonPath("$.body[1].role").value("ANNOTATOR"));

        // Revoking with no roles must not fail and must leave the permissions unchanged.
        adminActor.revokeProjectRoleWithoutRoles(1, "user") //
                .andExpect(status().isOk()) //
                .andExpect(content().contentType(APPLICATION_JSON_VALUE))
                .andExpect(jsonPath("$.body[0].role").value("CURATOR"))
                .andExpect(jsonPath("$.body[1].role").value("ANNOTATOR"));
    }

    @Test
    public void thatNonAdminCannotChangePermissions() throws Exception
    {
        userActor.grantProjectRole(1, "user", "MANAGER") //
                .andExpect(status().isForbidden());

        userActor.revokeProjectRole(1, "user", "MANAGER") //
                .andExpect(status().isForbidden());
    }

    @Test
    public void thatManagerCanChangePermissions() throws Exception
    {
        adminActor.grantProjectRole(1, "user", "MANAGER") //
                .andExpect(status().isOk()); //

        userActor.grantProjectRole(1, "user", "CURATOR") //
                .andExpect(status().isOk()); //

        adminActor.revokeProjectRole(1, "user", "MANAGER") //
                .andExpect(status().isOk()); //

        userActor.revokeProjectRole(1, "user", "CURATOR") //
                .andExpect(status().isForbidden());

    }

    @SpringBootConfiguration
    static class TestContext
    {
        @Bean
        AuthenticationEventPublisher authenticationEventPublisher()
        {
            return new DefaultAuthenticationEventPublisher();
        }
    }
}
