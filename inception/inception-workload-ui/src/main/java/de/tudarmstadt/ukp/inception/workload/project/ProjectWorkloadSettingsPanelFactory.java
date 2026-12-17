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
package de.tudarmstadt.ukp.inception.workload.project;

import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.ui.core.settings.ProjectSettingsPanelFactory;
import de.tudarmstadt.ukp.inception.workload.extension.WorkloadManagerExtensionPoint;

@Order(ProjectWorkloadSettingsPanelFactory.ORDER)
@Component
public class ProjectWorkloadSettingsPanelFactory
    implements ProjectSettingsPanelFactory
{
    public static final int ORDER = 260;

    private final WorkloadManagerExtensionPoint workloadManagerExtensionPoint;

    @Autowired
    public ProjectWorkloadSettingsPanelFactory(
            WorkloadManagerExtensionPoint aWorkloadManagerExtensionPoint)
    {
        workloadManagerExtensionPoint = aWorkloadManagerExtensionPoint;
    }

    @Override
    public String getPath()
    {
        return "/workload";
    }

    @Override
    public String getLabel()
    {
        return "Workload";
    }

    @Override
    public boolean applies(Project aProject)
    {
        return workloadManagerExtensionPoint.getExtensions().size() > 1;
    }

    @Override
    public Panel createSettingsPanel(String aID, final IModel<Project> aProjectModel)
    {
        return new WorkloadSettingsPanel(aID, aProjectModel);
    }
}
