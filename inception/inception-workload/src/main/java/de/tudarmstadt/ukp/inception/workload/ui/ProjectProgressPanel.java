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
package de.tudarmstadt.ukp.inception.workload.ui;

import static org.apache.wicket.RuntimeConfigurationType.DEVELOPMENT;

import java.util.Map;

import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.spring.injection.annot.SpringBean;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.inception.support.svelte.SvelteBehavior;

public class ProjectProgressPanel
    extends WebMarkupContainer
{
    private static final long serialVersionUID = -9006607500867612027L;

    private @SpringBean ProjectProgressPanelController controller;

    private IModel<Project> project;

    public ProjectProgressPanel(String aId, IModel<Project> aProject)
    {
        super(aId);
        project = aProject;
        setOutputMarkupPlaceholderTag(true);
    }

    @Override
    protected void onInitialize()
    {
        super.onInitialize();

        add(new SvelteBehavior());
    }

    @Override
    protected void onDetach()
    {
        project.detach();

        super.onDetach();
    }

    @Override
    protected void onConfigure()
    {
        super.onConfigure();

        setDefaultModel(Model.ofMap(Map.of( //
                "devMode", DEVELOPMENT.equals(getApplication().getConfigurationType()), //
                "dataUrl", controller.getProgressUrl(project.getObject().getId()))));
    }
}
