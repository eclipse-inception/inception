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
package de.tudarmstadt.ukp.inception.project.export.config;

import static de.tudarmstadt.ukp.clarin.webanno.ui.core.page.ProjectPageBase.NS_PROJECT;
import static de.tudarmstadt.ukp.inception.websocket.config.MessageExpressionAuthorizationManager.expression;
import static de.tudarmstadt.ukp.inception.websocket.config.WebSocketConstants.PARAM_PROJECT;

import java.lang.invoke.MethodHandles;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import de.tudarmstadt.ukp.clarin.webanno.api.export.ProjectExporter;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.project.export.ProjectExportExtension;
import de.tudarmstadt.ukp.inception.project.export.ProjectExportExtensionPoint;
import de.tudarmstadt.ukp.inception.project.export.ProjectExportExtensionPointImpl;
import de.tudarmstadt.ukp.inception.project.export.ProjectExportService;
import de.tudarmstadt.ukp.inception.project.export.ProjectExportServiceImpl;
import de.tudarmstadt.ukp.inception.project.export.legacy.LegacyExportProjectSettingsPanelFactory;
import de.tudarmstadt.ukp.inception.project.export.settings.ExportProjectSettingsPanelFactory;
import de.tudarmstadt.ukp.inception.project.export.task.backup.BackupProjectExportExtension;
import de.tudarmstadt.ukp.inception.project.export.task.curated.CuratedDocumentsProjectExportExtension;
import de.tudarmstadt.ukp.inception.project.export.task.export.TransformingProjectExportExtension;
import de.tudarmstadt.ukp.inception.scheduling.SchedulingService;
import de.tudarmstadt.ukp.inception.websocket.security.StompSecurityConfigurer;

@Configuration
@AutoConfigureAfter(name = {
        "de.tudarmstadt.ukp.clarin.webanno.project.config.ProjectServiceAutoConfiguration" })
@ConditionalOnBean(ProjectService.class)
public class ProjectExportServiceAutoConfiguration
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    @Bean
    public ProjectExportService projectExportService(ApplicationContext aApplicationContext,
            @Lazy @Autowired(required = false) List<ProjectExporter> aExporters,
            ProjectService aProjectService, SchedulingService aSchedulingService,
            ApplicationEventPublisher aApplicationEventPublisher)
    {
        return new ProjectExportServiceImpl(aApplicationContext, aExporters, aProjectService,
                aSchedulingService, aApplicationEventPublisher);
    }

    @ConditionalOnProperty(prefix = "dashboard.legacy-export", name = "enabled", havingValue = "false", matchIfMissing = true)
    @Bean
    public ExportProjectSettingsPanelFactory exportProjectSettingsPanelFactory()
    {
        return new ExportProjectSettingsPanelFactory();
    }

    /**
     * @deprecated Old export page code - to be removed in a future release.
     */
    @Deprecated
    @ConditionalOnProperty(prefix = "dashboard.legacy-export", name = "enabled", havingValue = "true", matchIfMissing = false)
    @Bean
    public LegacyExportProjectSettingsPanelFactory legacyExportProjectSettingsPanelFactory()
    {
        return new LegacyExportProjectSettingsPanelFactory();
    }

    @Bean
    public ProjectExportExtensionPoint projectExportExtensionPoint(
            @Lazy @Autowired(required = false) List<ProjectExportExtension> aExtensions)
    {
        return new ProjectExportExtensionPointImpl(aExtensions);
    }

    @Bean
    public BackupProjectExportExtension backupProjectExportExtension()
    {
        return new BackupProjectExportExtension();
    }

    @Bean
    @ConditionalOnProperty(name = "dashboard.transforming-export.enabled", havingValue = "true", matchIfMissing = false)
    public TransformingProjectExportExtension transformingProjectExportExtension()
    {
        return new TransformingProjectExportExtension();
    }

    @Bean
    public CuratedDocumentsProjectExportExtension curatedDocumentsProjectExportExtension(
            DocumentService aDocumentService)
    {
        return new CuratedDocumentsProjectExportExtension(aDocumentService);
    }

    @Bean
    public StompSecurityConfigurer projectExportWebsocketSecurity()
    {
        return (aBuilder, aMAH) -> {
            LOG.debug("Configuring websocket security for project export controller");

            aBuilder.simpSubscribeDestMatchers(
                    "/*" + NS_PROJECT + "/{" + PARAM_PROJECT + "}/exports")
                    .access(expression(aMAH,
                            "@projectAccess.canManageProject(#" + PARAM_PROJECT + ")"));

            // permissions for export canceling are currently managed in the controller
            aBuilder.simpMessageDestMatchers("/**/export/*/cancel") //
                    .hasRole("USER");
        };
    }
}
