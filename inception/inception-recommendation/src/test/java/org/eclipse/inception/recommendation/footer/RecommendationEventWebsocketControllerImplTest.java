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
package org.eclipse.inception.recommendation.footer;

import static de.tudarmstadt.ukp.inception.websocket.config.WebsocketConfig.WS_ENDPOINT;
import static java.lang.invoke.MethodHandles.lookup;
import static org.eclipse.inception.model.PermissionLevel.MANAGER;
import static org.eclipse.inception.security.model.Role.ROLE_USER;
import static org.slf4j.LoggerFactory.getLogger;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.security.config.Customizer.withDefaults;
import static org.springframework.security.config.http.SessionCreationPolicy.STATELESS;

import java.io.File;

import org.eclipse.inception.annotation.storage.config.CasStorageServiceAutoConfiguration;
import org.eclipse.inception.diag.config.CasDoctorAutoConfiguration;
import org.eclipse.inception.documents.api.RepositoryAutoConfiguration;
import org.eclipse.inception.documents.api.RepositoryProperties;
import org.eclipse.inception.documents.config.DocumentServiceAutoConfiguration;
import org.eclipse.inception.export.config.DocumentImportExportServiceAutoConfiguration;
import org.eclipse.inception.log.config.EventLoggingAutoConfiguration;
import org.eclipse.inception.model.Project;
import org.eclipse.inception.recommendation.event.RecommenderTaskNotificationEvent;
import org.eclipse.inception.recommendation.footer.RRecommenderLogMessage;
import org.eclipse.inception.recommendation.footer.RecommendationEventWebsocketControllerImpl;
import org.eclipse.inception.schema.config.AnnotationSchemaServiceAutoConfiguration;
import org.eclipse.inception.security.InceptionDaoAuthenticationProvider;
import org.eclipse.inception.security.UserDao;
import org.eclipse.inception.security.config.SecurityAutoConfiguration;
import org.eclipse.inception.security.model.User;
import org.eclipse.inception.support.findbugs.SuppressFBWarnings;
import org.eclipse.inception.support.logging.LogLevel;
import org.eclipse.inception.support.logging.LogMessage;
import org.eclipse.inception.support.logging.Logging;
import org.eclipse.inception.support.spring.ApplicationContextProvider;
import org.eclipse.inception.support.test.websocket.WebSocketStompTestClient;
import org.eclipse.inception.workload.config.WorkloadManagementAutoConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.Logger;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.annotation.Order;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import de.tudarmstadt.ukp.clarin.webanno.project.config.ProjectServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.search.config.SearchServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.websocket.config.WebsocketAutoConfiguration;
import de.tudarmstadt.ukp.inception.websocket.config.WebsocketSecurityConfig;
import jakarta.persistence.EntityManager;

@SpringBootTest( //
        webEnvironment = RANDOM_PORT, //
        properties = { //
                "server.address=127.0.0.1", //
                "spring.main.banner-mode=off", //
                "websocket.enabled=true", //
                "websocket.recommender-events.enabled=true" })
@SpringBootApplication( //
        exclude = { //
                WorkloadManagementAutoConfiguration.class, //
                SearchServiceAutoConfiguration.class })
@ImportAutoConfiguration({ //
        CasDoctorAutoConfiguration.class, //
        SecurityAutoConfiguration.class, //
        WebsocketAutoConfiguration.class, //
        WebsocketSecurityConfig.class, //
        ProjectServiceAutoConfiguration.class, //
        DocumentServiceAutoConfiguration.class, //
        EventLoggingAutoConfiguration.class, //
        CasStorageServiceAutoConfiguration.class, //
        RepositoryAutoConfiguration.class, //
        AnnotationSchemaServiceAutoConfiguration.class, //
        DocumentImportExportServiceAutoConfiguration.class })
@EntityScan({ //
        "org.eclipse.inception.model", //
        "org.eclipse.inception.security.model", //
        "org.eclipse.inception.log.model" })
class RecommendationEventWebsocketControllerImplTest
{
    private static final Logger LOG = getLogger(lookup().lookupClass());

    private static final String USER = "user";
    private static final String PASS = "pass";

    private @LocalServerPort int port;
    private String websocketUrl;

    private @Autowired ProjectService projectService;
    private @Autowired RepositoryProperties repositoryProperties;
    private @Autowired EntityManager entityManager;
    private @Autowired UserDao userService;
    private @Autowired ApplicationEventPublisher appEventPublisher;

    private static @TempDir File repositoryDir;

    private static User user;
    private static Project project;

    @BeforeEach
    void setup() throws Exception
    {
        websocketUrl = "ws://localhost:" + port + WS_ENDPOINT;

        setupOnce();
    }

    void setupOnce() throws Exception
    {
        if (project != null) {
            return;
        }

        repositoryProperties.setPath(repositoryDir);
        MDC.put(Logging.KEY_REPOSITORY_PATH, repositoryProperties.getPath().toString());

        user = new User(USER, ROLE_USER);
        user.setPassword(PASS);
        userService.create(user);

        project = new Project("test-project");
        projectService.createProject(project);
    }

    @AfterEach
    void tearDown()
    {
        entityManager.clear();
    }

    @SuppressFBWarnings("RV_RETURN_VALUE_IGNORED")
    @Test
    void thatSubscriptionWithoutProjectPermissionIsRejected() throws Exception
    {
        projectService.revokeAllRoles(project, user);

        var channel = "/topic" + RecommendationEventWebsocketControllerImpl.getChannel(project,
                user.getUsername());

        try (var client = new WebSocketStompTestClient(USER, PASS)) {
            client.expectSuccessfulConnection().connect(websocketUrl);
            client.expectError(
                    "Failed to send message to ExecutorSubscribableChannel[clientInboundChannel]");
            client.subscribe(channel);
        }
    }

    @SuppressFBWarnings("RV_RETURN_VALUE_IGNORED")
    @Test
    void thatSubscriptionAsOtherUserIsRejected() throws Exception
    {
        var channel = "/topic" + RecommendationEventWebsocketControllerImpl.getChannel(project,
                "USER_WITHOUT_ACCESS");

        try (var client = new WebSocketStompTestClient(USER, PASS)) {
            client.expectSuccessfulConnection().connect(websocketUrl);
            client.expectError(
                    "Failed to send message to ExecutorSubscribableChannel[clientInboundChannel]");
            client.subscribe(channel);
        }
    }

    @Test
    void thatSubscriptionWithProjectPermissionIsAccepted() throws Exception
    {
        projectService.assignRole(project, user, MANAGER);

        var channel = "/topic" + RecommendationEventWebsocketControllerImpl.getChannel(project,
                user.getUsername());

        var message = new RRecommenderLogMessage(LogLevel.INFO, "Test message");

        try (var client = new WebSocketStompTestClient(USER, PASS)) {
            client.expectSuccessfulConnection().connect(websocketUrl);
            client.subscribe(channel);
            client.expect(message).perform(() -> {
                appEventPublisher.publishEvent(
                        RecommenderTaskNotificationEvent.builder(this, project, user.getUsername()) //
                                .withMessage(LogMessage.info(this, "Test message")) //
                                .build());
            });
        }
    }

    @SpringBootConfiguration
    public static class SpringConfig
    {
        @Bean
        public ChannelInterceptor csrfChannelInterceptor()
        {
            // Disable CSRF
            return new ChannelInterceptor()
            {
            };
        }

        @Bean
        public ApplicationContextProvider applicationContextProvider()
        {
            return new ApplicationContextProvider();
        }

        @Bean
        public DaoAuthenticationProvider authenticationProvider(PasswordEncoder aEncoder,
                @Lazy UserDetailsService aUserDetailsManager)
        {
            var authProvider = new InceptionDaoAuthenticationProvider(aUserDetailsManager);
            authProvider.setPasswordEncoder(aEncoder);
            return authProvider;
        }

        @Order(100)
        @Bean
        public SecurityFilterChain wsFilterChain(HttpSecurity aHttp) throws Exception
        {
            aHttp.securityMatcher(WS_ENDPOINT);
            aHttp.authorizeHttpRequests(rules -> rules //
                    .requestMatchers("/**").authenticated() //
                    .anyRequest().denyAll());
            aHttp.sessionManagement(session -> session //
                    .sessionCreationPolicy(STATELESS));
            aHttp.httpBasic(withDefaults());
            return aHttp.build();
        }
    }
}
