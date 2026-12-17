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
package de.tudarmstadt.ukp.inception.workload.dynamic.annotation;

import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.CURATOR;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.MANAGER;
import static de.tudarmstadt.ukp.inception.workload.dynamic.DynamicWorkloadExtension.DYNAMIC_WORKLOAD_MANAGER_EXTENSION_ID;

import org.apache.wicket.markup.html.panel.Panel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.ActionBarContext;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.ActionBarExtension;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.workload.dynamic.config.DynamicWorkloadManagerAutoConfiguration;
import de.tudarmstadt.ukp.inception.workload.extension.WorkloadManagerExtension;
import de.tudarmstadt.ukp.inception.workload.model.WorkloadManagementService;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link DynamicWorkloadManagerAutoConfiguration#dynamicWorkflowActionBarExtension}
 * </p>
 */
@Order(1000)
public class DynamicWorkflowActionBarExtension
    implements ActionBarExtension
{
    private final WorkloadManagementService workloadManagementService;
    private final ProjectService projectService;
    private final UserDao userService;

    @Autowired
    public DynamicWorkflowActionBarExtension(WorkloadManagementService aWorkloadManagementService,
            ProjectService aProjectService, UserDao aUserService)
    {
        workloadManagementService = aWorkloadManagementService;
        projectService = aProjectService;
        userService = aUserService;
    }

    @Override
    public String getRole()
    {
        return WorkloadManagerExtension.WORKLOAD_ACTION_BAR_ROLE;
    }

    @Override
    public int getPriority()
    {
        return 1;
    }

    @Override
    public boolean accepts(ActionBarContext aContext)
    {
        if (!aContext.hasDocument()) {
            return false;
        }

        if (!aContext.editor().isEditor()) {
            return false;
        }

        var project = aContext.editor().getProject();
        if (project == null) {
            return false;
        }

        // Curators and managers are excluded from the workflow - they may open any document (see
        // DynamicWorkloadExtension.isDocumentRandomAccessAllowed)
        var sessionOwner = userService.getCurrentUser();
        var workloadConfig = workloadManagementService
                .loadOrCreateWorkloadManagerConfiguration(project);
        return DYNAMIC_WORKLOAD_MANAGER_EXTENSION_ID.equals(workloadConfig.getType())
                && !projectService.hasRole(sessionOwner, project, CURATOR, MANAGER);
    }

    @Override
    public Panel createActionBarItem(String aID, ActionBarContext aContext)
    {
        return new DynamicAnnotatorWorkflowActionBarItemGroup(aID, aContext);
    }
}
