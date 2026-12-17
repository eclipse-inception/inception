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
package de.tudarmstadt.ukp.inception.app.ui.externalsearch.sidebar;

import org.apache.wicket.Component;
import org.apache.wicket.model.IModel;
import org.springframework.core.annotation.Order;

import de.agilecoders.wicket.core.markup.html.bootstrap.image.Icon;
import de.agilecoders.wicket.extensions.markup.html.bootstrap.icon.FontAwesome7IconType;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.AnnotationSidebarFactory_ImplBase;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.AnnotationSidebar_ImplBase;
import de.tudarmstadt.ukp.inception.app.ui.externalsearch.config.ExternalSearchUIAutoConfiguration;
import de.tudarmstadt.ukp.inception.externalsearch.ExternalSearchService;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorViewState;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.SidebarContext;
import de.tudarmstadt.ukp.inception.workload.model.WorkloadManagementService;

/**
 * Sidebar to access the external search on the annotation page.
 * <p>
 * This class is exposed as a Spring Component via
 * {@link ExternalSearchUIAutoConfiguration#externalSearchAnnotationSidebarFactory}.
 * </p>
 */
@Order(3600)
public class ExternalSearchAnnotationSidebarFactory
    extends AnnotationSidebarFactory_ImplBase
{
    private final ExternalSearchService externalSearchService;
    private final WorkloadManagementService workloadManagementService;

    public ExternalSearchAnnotationSidebarFactory(ExternalSearchService aExternalSearchService,
            WorkloadManagementService aWorkloadManagementService)
    {
        externalSearchService = aExternalSearchService;
        workloadManagementService = aWorkloadManagementService;
    }

    @Override
    public String getDisplayName()
    {
        return "External Search";
    }

    @Override
    public String getDescription()
    {
        return "Allows searching document repositories and importing documents. Only available if "
                + "there are document repositories defined in the project and the user may open "
                + "documents in any order.";
    }

    @Override
    public Component createIcon(String aId, IModel<AnnotatorViewState> aState)
    {
        return new Icon(aId, FontAwesome7IconType.database_s);
    }

    @Override
    public boolean available(Project aProject)
    {
        return externalSearchService.existsEnabledDocumentRepository(aProject)
                && workloadManagementService.getWorkloadManagerExtension(aProject)
                        .isDocumentRandomAccessAllowed(aProject);
    }

    @Override
    public AnnotationSidebar_ImplBase create(String aId, SidebarContext aContext)
    {
        return new ExternalSearchAnnotationSidebar(aId, aContext);
    }
}
