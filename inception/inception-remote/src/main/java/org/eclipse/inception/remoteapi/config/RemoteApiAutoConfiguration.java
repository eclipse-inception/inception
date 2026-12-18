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
package org.eclipse.inception.remoteapi.config;

import static org.eclipse.inception.security.UserDao.SPEL_IS_ADMIN_ACCOUNT_RECOVERY_MODE;

import java.security.GeneralSecurityException;
import java.util.List;

import org.eclipse.inception.remoteapi.Controller_ImplBase;
import org.eclipse.inception.remoteapi.aero.AeroAnnotationController;
import org.eclipse.inception.remoteapi.aero.AeroCurationController;
import org.eclipse.inception.remoteapi.aero.AeroDocumentController;
import org.eclipse.inception.remoteapi.aero.AeroKnowledgeBaseController;
import org.eclipse.inception.remoteapi.aero.AeroProjectController;
import org.eclipse.inception.remoteapi.legacy.LegacyRemoteApiController;
import org.eclipse.inception.remoteapi.menubar.SwaggerUiMenuBarItemSupport;
import org.eclipse.inception.remoteapi.next.AnnotationController;
import org.eclipse.inception.remoteapi.next.PermissionController;
import org.eclipse.inception.remoteapi.next.TaskBulkPredictionController;
import org.eclipse.inception.remoteapi.next.TaskController;
import org.eclipse.inception.remoteapi.next.UserController;
import org.eclipse.inception.remoteapi.webhooks.HttpWebhookDriver;
import org.eclipse.inception.remoteapi.webhooks.KafkaWebhookDriver;
import org.eclipse.inception.remoteapi.webhooks.WebhookDriver;
import org.eclipse.inception.remoteapi.webhooks.WebhookService;
import org.eclipse.inception.remoteapi.webhooks.WebhooksConfiguration;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import io.swagger.v3.oas.models.info.Info;

@ConditionalOnWebApplication
@Configuration
@EnableConfigurationProperties({ RemoteApiProperties.class, WebhooksConfiguration.class })
public class RemoteApiAutoConfiguration
{
    static final String REMOTE_API_ENABLED_CONDITION = //
            "(${remote-api.enabled:false} || ${webanno.remote-api.enable:false}) && !"
                    + SPEL_IS_ADMIN_ACCOUNT_RECOVERY_MODE;

    static final String LEGACY_REMOTE_API_ENABLED_CONDITION = //
            "(" + REMOTE_API_ENABLED_CONDITION + ") && ${remote-api.legacy.enabled:false}";

    @ConditionalOnExpression(REMOTE_API_ENABLED_CONDITION)
    @Bean
    public AeroProjectController aeroRemoteApiController()
    {
        return new AeroProjectController();
    }

    @ConditionalOnExpression(REMOTE_API_ENABLED_CONDITION)
    @Bean
    public PermissionController aeroPermissionController()
    {
        return new PermissionController();
    }

    @ConditionalOnExpression("(" + REMOTE_API_ENABLED_CONDITION + ")"
            + "&& ${remote-api.tasks.enabled:false}")
    @Bean
    public TaskController aeroTaskController()
    {
        return new TaskController();
    }

    @ConditionalOnExpression("(" + REMOTE_API_ENABLED_CONDITION + ")"
            + "&& ${remote-api.tasks.enabled:false}"
            + "&& ${remote-api.tasks.bulk-prediction.enabled:false}")
    @Bean
    public TaskBulkPredictionController aeroBulkPredictionSubmissionController()
    {
        return new TaskBulkPredictionController();
    }

    @ConditionalOnExpression(REMOTE_API_ENABLED_CONDITION)
    @Bean
    public AeroDocumentController aeroDocumentController()
    {
        return new AeroDocumentController();
    }

    @ConditionalOnExpression(REMOTE_API_ENABLED_CONDITION)
    @Bean
    public AnnotationController annotationController()
    {
        return new AnnotationController();
    }

    @ConditionalOnExpression(REMOTE_API_ENABLED_CONDITION)
    @Bean
    public AeroAnnotationController aeroAnnotationController()
    {
        return new AeroAnnotationController();
    }

    @ConditionalOnExpression(REMOTE_API_ENABLED_CONDITION)
    @Bean
    public AeroCurationController aeroCurationController()
    {
        return new AeroCurationController();
    }

    /**
     * @return the controller of the legacy remote API.
     * @deprecated The legacy remote API will be removed in a future version.
     */
    @Deprecated
    @ConditionalOnExpression(LEGACY_REMOTE_API_ENABLED_CONDITION)
    @Bean
    public LegacyRemoteApiController legacyRemoteApiController()
    {
        return new LegacyRemoteApiController();
    }

    @ConditionalOnExpression(REMOTE_API_ENABLED_CONDITION)
    @Bean
    public AeroKnowledgeBaseController aeroKnowledgeBaseController()
    {
        return new AeroKnowledgeBaseController();
    }

    @ConditionalOnExpression(REMOTE_API_ENABLED_CONDITION)
    @Bean
    public UserController userController()
    {
        return new UserController();
    }

    @ConditionalOnExpression("!(" + REMOTE_API_ENABLED_CONDITION + ")")
    @Bean
    public GroupedOpenApi defaultDocket()
    {
        return GroupedOpenApi.builder().group("disabled") //
                .pathsToExclude("/**") //
                .addOpenApiCustomizer(openApi -> { //
                    openApi.info(new Info() //
                            .title("Remote API disabled") //
                            .description("The remote API is not enabled."));
                })//
                .build();
    }

    /**
     * @return the OpenAPI group of the legacy remote API.
     * @deprecated The legacy remote API will be removed in a future version.
     */
    @Deprecated
    @ConditionalOnExpression(LEGACY_REMOTE_API_ENABLED_CONDITION)
    @Bean
    public GroupedOpenApi legacyRemoteApiDocket()
    {
        return GroupedOpenApi.builder().group("legacy-v1")
                .pathsToMatch(LegacyRemoteApiController.API_BASE + "/**") //
                .addOpenApiCustomizer(openApi -> { //
                    openApi.info(new Info() //
                            .title("Legacy API (deprecated)") //
                            .version("1") //
                            .description(String.join(" ",
                                    "The legacy WebAnno remote API is deprecated and will be",
                                    "removed in a future version. Use the AERO API instead.")));
                }) //
                .build();
    }

    @ConditionalOnExpression(REMOTE_API_ENABLED_CONDITION)
    @Bean
    public GroupedOpenApi areoRemoteApiDocket()
    {
        return GroupedOpenApi.builder().group("aero-v1")
                .pathsToMatch(Controller_ImplBase.API_BASE + "/**")
                .addOpenApiCustomizer(openApi -> { //
                    openApi.info(new Info() //
                            .title("AERO") //
                            .version("1.0.0")
                            .description(String.join(" ",
                                    "Annotation Editor Remote Operations API. ",
                                    "https://openminted.github.io/releases/aero-spec/1.0.0/omtd-aero/")));
                }) //
                .build();
    }

    @Bean
    public WebhookService webhookService(WebhooksConfiguration aConfiguration,
            @Lazy @Autowired(required = false) List<WebhookDriver> aExtensions)
        throws GeneralSecurityException
    {
        return new WebhookService(aConfiguration, aExtensions);
    }

    @Bean
    public HttpWebhookDriver httpWebhookDriver(RestTemplateBuilder aRestTemplateBuilder)
        throws GeneralSecurityException
    {
        return new HttpWebhookDriver(aRestTemplateBuilder);
    }

    @Bean
    public KafkaWebhookDriver kafkaWebhookDriver()
    {
        return new KafkaWebhookDriver();
    }

    @ConditionalOnExpression(REMOTE_API_ENABLED_CONDITION)
    @Bean
    public SwaggerUiMenuBarItemSupport swaggerUiMenuBarItemSupport()
    {
        return new SwaggerUiMenuBarItemSupport();
    }
}
