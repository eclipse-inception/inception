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
import static de.tudarmstadt.ukp.inception.remoteapi.Controller_ImplBase.API_BASE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

import java.nio.file.Path;

import org.apache.commons.lang3.RandomStringUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.security.authentication.AuthenticationEventPublisher;
import org.springframework.security.authentication.DefaultAuthenticationEventPublisher;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.giffing.wicket.spring.boot.starter.WicketAutoConfiguration;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.search.config.SearchServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.support.spring.ApplicationContextProvider;
import de.tudarmstadt.ukp.inception.ui.core.dashboard.config.DashboardAutoConfiguration;

/**
 * This is basically the same as {@link AeroRemoteApiController_Authentication_Test} but with
 * {@code auth.mode=preauth} enabled. This test should ensure that authentication for the remote API
 * always uses the built-in user database and does not care about the external pre-authentication.
 */
@SpringBootTest( //
        webEnvironment = RANDOM_PORT, //
        properties = { //
                "auth.mode=preauth", //
                "server.address=127.0.0.1", //
                "spring.main.banner-mode=off", //
                "remote-api.enabled=true" })
@EnableAutoConfiguration( //
        exclude = { //
                DashboardAutoConfiguration.class, //
                SearchServiceAutoConfiguration.class, //
                WicketAutoConfiguration.class })
@EntityScan({ //
        "de.tudarmstadt.ukp.inception", //
        "de.tudarmstadt.ukp.clarin.webanno" })
@TestMethodOrder(MethodOrderer.MethodName.class)
@AutoConfigureTestRestTemplate
class AeroRemoteApiController_Authentication_PreAuth_Test
{
    static @TempDir Path tempFolder;

    @DynamicPropertySource
    static void registerDynamicProperties(DynamicPropertyRegistry registry)
    {
        registry.add("repository.path", () -> tempFolder.toAbsolutePath().toString());
    }

    private @Autowired UserDao userRepository;
    private @Autowired ProjectService projectService;

    private @Autowired TestRestTemplate template;

    private static Project project;
    private static String password;
    private static User remoteApiAdminUser;
    private static User remoteApiNormalUser;
    private static User nonRemoteNormalUser;

    @BeforeEach
    void setup() throws Exception
    {
        setupOnce();
    }

    void setupOnce() throws Exception
    {
        if (project != null) {
            return;
        }

        password = RandomStringUtils.random(16, true, true);

        project = new Project("project1");
        projectService.createProject(project);

        remoteApiAdminUser = new User("admin", ROLE_ADMIN, ROLE_REMOTE);
        remoteApiAdminUser.setPassword(password);
        userRepository.create(remoteApiAdminUser);

        remoteApiNormalUser = new User("user", ROLE_USER, ROLE_REMOTE);
        remoteApiNormalUser.setPassword(password);
        userRepository.create(remoteApiNormalUser);

        nonRemoteNormalUser = new User("non-remote-user", ROLE_USER);
        nonRemoteNormalUser.setPassword(password);
        userRepository.create(nonRemoteNormalUser);
    }

    @Test
    void thatRemoteApiAdminUserCanAuthenticate()
    {
        var response = template.withBasicAuth(remoteApiAdminUser.getUsername(), password)
                .getForEntity(API_BASE + "/projects", String.class);

        assertThat(response.getStatusCode()).isEqualTo(OK);
        assertThat(response.getBody()).contains("\"project1\"");
    }

    @Test
    void thatRemoteApiNormalUserCanAuthenticate()
    {
        var response = template.withBasicAuth(remoteApiNormalUser.getUsername(), password)
                .getForEntity(API_BASE + "/projects", String.class);

        assertThat(response.getStatusCode()).isEqualTo(OK);
        assertThat(response.getBody()).as("Returns empty project list").contains("\"body\":[]");
    }

    @Test
    void thatUserCannotAuthenticateWithoutRemoteApiRole()
    {
        var response = template.withBasicAuth(nonRemoteNormalUser.getUsername(), password)
                .getForEntity(API_BASE + "/projects", String.class);

        assertThat(response.getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(response.getBody()).contains("\"Forbidden\"");
    }

    @Test
    void thatNonExistingUserCannotAuthenticate()
    {
        var response = template.withBasicAuth("some-user", password)
                .getForEntity(API_BASE + "/projects", String.class);

        assertThat(response.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(response.getBody()).contains("\"Unauthorized\"");
    }

    @SpringBootConfiguration
    public static class TestContext
    {
        @Bean
        AuthenticationEventPublisher authenticationEventPublisher()
        {
            return new DefaultAuthenticationEventPublisher();
        }

        @Bean
        public ApplicationContextProvider applicationContextProvider()
        {
            return new ApplicationContextProvider();
        }
    }
}
