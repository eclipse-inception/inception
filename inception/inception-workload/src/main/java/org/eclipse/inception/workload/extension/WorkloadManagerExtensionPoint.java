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
package org.eclipse.inception.workload.extension;

import java.util.List;

import org.eclipse.inception.support.extensionpoint.ExtensionPoint;
import org.eclipse.inception.workload.config.WorkloadManagementAutoConfiguration;
import org.eclipse.inception.workload.model.WorkloadManager;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link WorkloadManagementAutoConfiguration#workloadExtensionPoint}.
 * </p>
 */
public interface WorkloadManagerExtensionPoint
    extends ExtensionPoint<Project, WorkloadManagerExtension<?>>
{
    WorkloadManagerExtension<?> getDefault();

    List<WorkloadManagerType> getTypes();

    WorkloadManagerType getWorkloadManagerType(WorkloadManager aWorkloadManager);
}
