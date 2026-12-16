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
package de.tudarmstadt.ukp.inception.guidelines.sidebar;

import static java.util.Collections.emptyList;
import static org.apache.wicket.markup.html.link.PopupSettings.RESIZABLE;
import static org.apache.wicket.markup.html.link.PopupSettings.SCROLLBARS;

import java.util.List;

import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.PopupSettings;
import org.apache.wicket.markup.html.link.ResourceLink;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.spring.injection.annot.SpringBean;

import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.AnnotationSidebar_ImplBase;
import de.tudarmstadt.ukp.inception.guidelines.GuidelineResource;
import de.tudarmstadt.ukp.inception.guidelines.GuidelinesService;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.SidebarContext;

public class GuidelinesSidebar
    extends AnnotationSidebar_ImplBase
{
    private static final long serialVersionUID = -3358829174917663533L;

    private @SpringBean GuidelinesService guidelinesService;

    public GuidelinesSidebar(String aId, SidebarContext aContext)
    {
        super(aId, aContext);

        var guidelines = LoadableDetachableModel.of(this::listGuidelines);

        add(new ListView<String>("guidelines", guidelines)
        {
            private static final long serialVersionUID = 1L;

            @Override
            protected void populateItem(ListItem<String> aItem)
            {
                var name = aItem.getModelObject();

                var resource = new GuidelineResource(
                        guidelinesService.getGuideline(getProject(), name));
                var link = new ResourceLink<Void>("guideline", resource);
                link.setPopupSettings(
                        new PopupSettings(RESIZABLE | SCROLLBARS).setHeight(500).setWidth(700));
                link.add(new Label("guidelineName", name));

                aItem.add(link);
            }
        });
    }

    private List<String> listGuidelines()
    {
        var project = getProject();

        if (project == null) {
            return emptyList();
        }

        return guidelinesService.listGuidelines(project);
    }
}
