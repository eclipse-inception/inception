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
package org.eclipse.inception.documents.config;

import java.util.List;

import org.eclipse.inception.api.casstorage.CasStorageService;
import org.eclipse.inception.api.export.DocumentImportExportService;
import org.eclipse.inception.documents.DocumentAccessImpl;
import org.eclipse.inception.documents.DocumentFootprintProvider;
import org.eclipse.inception.documents.DocumentServiceImpl;
import org.eclipse.inception.documents.DocumentStorageServiceImpl;
import org.eclipse.inception.documents.api.DocumentAccess;
import org.eclipse.inception.documents.api.DocumentService;
import org.eclipse.inception.documents.api.DocumentStorageService;
import org.eclipse.inception.documents.api.RepositoryProperties;
import org.eclipse.inception.documents.api.export.CrossDocumentExporter;
import org.eclipse.inception.documents.api.export.CrossDocumentExporterRegistry;
import org.eclipse.inception.documents.cli.StateUpdatedFieldsMigration;
import org.eclipse.inception.documents.exporters.CrossDocumentExporterRegistryImpl;
import org.eclipse.inception.documents.exporters.SourceDocumentExporter;
import org.eclipse.inception.log.api.EventRepository;
import org.eclipse.inception.security.UserDao;
import org.eclipse.inception.workload.model.WorkloadManagementService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Configuration
public class DocumentServiceAutoConfiguration
{
    private @PersistenceContext EntityManager entityManager;

    @Bean
    public StateUpdatedFieldsMigration StateUpdatedFieldsMigration(ProjectService aProjectService,
            EventRepository aEventRepository, DocumentService aDocumentService)
    {
        return new StateUpdatedFieldsMigration(aProjectService, aEventRepository, aDocumentService);
    }

    @Bean
    public DocumentService documentService(RepositoryProperties aRepositoryProperties,
            CasStorageService aCasStorageService, DocumentImportExportService aImportExportService,
            ProjectService aProjectService, ApplicationEventPublisher aApplicationEventPublisher,
            DocumentStorageService aDocumentStorageService)
    {
        return new DocumentServiceImpl(aRepositoryProperties, aCasStorageService,
                aImportExportService, aProjectService, aApplicationEventPublisher, entityManager,
                aDocumentStorageService);
    }

    @Bean
    public DocumentAccess documentAccess(ProjectService aProjectService, UserDao aUserService,
            DocumentService aDocumentService,
            ObjectProvider<WorkloadManagementService> aWorkloadManagementService)
    {
        return new DocumentAccessImpl(aProjectService, aUserService, aDocumentService,
                aWorkloadManagementService);
    }

    @Bean
    public SourceDocumentExporter sourceDocumentExporter(DocumentService aDocumentService,
            RepositoryProperties aRepositoryProperties,
            DocumentStorageService aDocumentStorageService,
            DocumentImportExportService aDocumentImportExportService)
    {
        return new SourceDocumentExporter(aDocumentService, aDocumentStorageService,
                aRepositoryProperties, aDocumentImportExportService);
    }

    @Bean
    public DocumentStorageService documentStorageService(RepositoryProperties aRepositoryProperties)
    {
        return new DocumentStorageServiceImpl(aRepositoryProperties);
    }

    @Bean
    public DocumentFootprintProvider sourceDocumentFootprintProvider(
            DocumentStorageServiceImpl aDocumentStorageService)
    {
        return new DocumentFootprintProvider(aDocumentStorageService);
    }

    @Bean
    public CrossDocumentExporterRegistry crossDocumentExporterRegistry(
            @Lazy @Autowired(required = false) List<CrossDocumentExporter> aExtensions)
    {
        return new CrossDocumentExporterRegistryImpl(aExtensions);
    }
}
