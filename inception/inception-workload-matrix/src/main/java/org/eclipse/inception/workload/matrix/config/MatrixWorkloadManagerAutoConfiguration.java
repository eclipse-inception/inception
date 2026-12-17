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
package org.eclipse.inception.workload.matrix.config;

import org.eclipse.inception.security.UserDao;
import org.eclipse.inception.workload.matrix.MatrixWorkloadExtension;
import org.eclipse.inception.workload.matrix.MatrixWorkloadExtensionImpl;
import org.eclipse.inception.workload.matrix.annotation.MatrixWorkflowActionBarExtension;
import org.eclipse.inception.workload.matrix.annotation.MatrixWorkflowNoRandomAccessDocumentNavigationActionBarExtension;
import org.eclipse.inception.workload.matrix.event.MatrixWorkloadStateWatcher;
import org.eclipse.inception.workload.matrix.management.MatrixWorkloadManagementPageMenuItem;
import org.eclipse.inception.workload.matrix.service.MatrixWorkloadService;
import org.eclipse.inception.workload.matrix.service.MatrixWorkloadServiceImpl;
import org.eclipse.inception.workload.model.WorkloadManagementService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.scheduling.SchedulingService;

@Configuration
@ConditionalOnProperty(prefix = "workload.matrix", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MatrixWorkloadManagerAutoConfiguration
{
    @Bean
    public MatrixWorkloadExtension matrixWorkloadExtension(
            WorkloadManagementService aWorkloadManagementService, DocumentService aDocumentService,
            ProjectService aProjectService, UserDao aUserRepository)
    {
        return new MatrixWorkloadExtensionImpl(aWorkloadManagementService, aDocumentService,
                aProjectService, aUserRepository);
    }

    @Bean
    public MatrixWorkloadStateWatcher matrixWorkloadStateWatcher(
            SchedulingService aSchedulingService)
    {
        return new MatrixWorkloadStateWatcher(aSchedulingService);
    }

    @Bean
    public MatrixWorkflowActionBarExtension matrixWorkflowActionBarExtension()
    {
        return new MatrixWorkflowActionBarExtension();
    }

    @Bean
    public MatrixWorkflowNoRandomAccessDocumentNavigationActionBarExtension //
            matrixWorkflowNoRandomAccessDocumentNavigationActionBarExtension(
                    DocumentService aDocumentService,
                    WorkloadManagementService aWorkloadManagementService,
                    MatrixWorkloadExtension aMatrixWorkloadExtension,
                    ProjectService aProjectService, UserDao aUserService)
    {
        return new MatrixWorkflowNoRandomAccessDocumentNavigationActionBarExtension(
                aDocumentService, aWorkloadManagementService, aMatrixWorkloadExtension,
                aProjectService, aUserService);
    }

    @Bean
    public MatrixWorkloadService matrixWorkloadService(DocumentService aDocumentService,
            ProjectService aProjectService)
    {
        return new MatrixWorkloadServiceImpl(aDocumentService, aProjectService);
    }

    @Bean
    public MatrixWorkloadManagementPageMenuItem matrixWorkloadManagementPageMenuItem(
            UserDao aUserRepo, ProjectService aProjectService,
            WorkloadManagementService aWorkloadManagementService)
    {
        return new MatrixWorkloadManagementPageMenuItem(aUserRepo, aProjectService,
                aWorkloadManagementService);
    }
}
