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
package org.eclipse.inception.workload.config;

import java.util.List;

import org.eclipse.inception.workload.extension.WorkloadManagerExtension;
import org.eclipse.inception.workload.extension.WorkloadManagerExtensionPoint;
import org.eclipse.inception.workload.extension.WorkloadManagerExtensionPointImpl;
import org.eclipse.inception.workload.model.WorkloadManagementService;
import org.eclipse.inception.workload.model.WorkloadManagementServiceImpl;
import org.eclipse.inception.workload.model.WorkloadManager;
import org.eclipse.inception.workload.task.exporter.WorkloadManagerExporter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import de.tudarmstadt.ukp.inception.scheduling.SchedulingService;
import jakarta.persistence.EntityManager;

@Configuration
public class WorkloadManagementAutoConfiguration<T>
{
    @Bean
    public WorkloadManagerExtensionPoint workloadExtensionPoint(
            @Lazy @Autowired(required = false) List<WorkloadManagerExtension<?>> aWorkloadExtensions)
    {
        return new WorkloadManagerExtensionPointImpl(aWorkloadExtensions);
    }

    @Bean
    public WorkloadManagementService workloadManagementService(EntityManager aEntityManager,
            WorkloadManagerExtensionPoint aWorkloadManagerExtensionPoint,
            SchedulingService aSchedulingService)
    {
        return new WorkloadManagementServiceImpl(aEntityManager, aWorkloadManagerExtensionPoint,
                aSchedulingService);
    }

    @Bean
    public WorkloadManager workloadManager()
    {
        return new WorkloadManager();
    }

    @Bean
    public WorkloadManagerExporter workloadManagerExporter(
            WorkloadManagementService aWorkloadManagementService)
    {
        return new WorkloadManagerExporter(aWorkloadManagementService);
    }
}
