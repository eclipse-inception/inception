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
package de.tudarmstadt.ukp.inception.ui.refdoc;

import org.apache.wicket.Component;
import org.apache.wicket.model.IModel;
import org.springframework.core.annotation.Order;

import de.agilecoders.wicket.core.markup.html.bootstrap.image.Icon;
import de.agilecoders.wicket.extensions.markup.html.bootstrap.icon.FontAwesome7IconType;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.AnnotationSidebarFactory_ImplBase;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.AnnotationSidebar_ImplBase;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorViewState;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.SidebarContext;
import de.tudarmstadt.ukp.inception.workload.model.WorkloadManagementService;

@Order(4500)
public class ReferenceDocumentSidebarFactory
    extends AnnotationSidebarFactory_ImplBase
{
    private final WorkloadManagementService workloadManagementService;

    public ReferenceDocumentSidebarFactory(WorkloadManagementService aWorkloadManagementService)
    {
        workloadManagementService = aWorkloadManagementService;
    }

    /**
     * The sidebar is only offered to users whom the workload manager lets open documents in any
     * order. A workload manager handing out one document after the other would have annotators
     * browse ahead of it. This mirrors {@code SplitEditorWorkspace#getMaxEditors()}.
     */
    @Override
    public boolean available(Project aProject)
    {
        return workloadManagementService.getWorkloadManagerExtension(aProject)
                .isDocumentRandomAccessAllowed(aProject);
    }

    @Override
    public String getDisplayName()
    {
        return "Reference document";
    }

    @Override
    public String getDescription()
    {
        return "Opens another document from the project in a read-only editor for reference.";
    }

    @Override
    public Component createIcon(String aId, IModel<AnnotatorViewState> aState)
    {
        return new Icon(aId, FontAwesome7IconType.book_s);
    }

    @Override
    public AnnotationSidebar_ImplBase create(String aId, SidebarContext aContext)
    {
        return new ReferenceDocumentSidebar(aId, aContext);
    }
}
