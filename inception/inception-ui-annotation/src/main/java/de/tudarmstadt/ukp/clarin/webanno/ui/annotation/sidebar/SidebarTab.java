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
package de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar;

import org.apache.wicket.Component;
import org.apache.wicket.extensions.markup.html.tabs.AbstractTab;
import org.apache.wicket.markup.html.panel.EmptyPanel;
import org.apache.wicket.model.IModel;

import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorViewState;
import de.tudarmstadt.ukp.inception.support.spring.ApplicationContextProvider;

public abstract class SidebarTab
    extends AbstractTab
{
    private static final long serialVersionUID = -3205381571000021331L;

    private final String factoryId;

    public SidebarTab(IModel<String> aTitle, String aFactoryId)
    {
        super(aTitle);
        factoryId = aFactoryId;
    }

    public String getFactoryId()
    {
        return factoryId;
    }

    public Component getIcon(String aId, IModel<AnnotatorViewState> aState)
    {
        try {
            // We need to get the methods and services directly in here so
            // that the lambda doesn't have a dependency on the non-serializable
            // AnnotationSidebarFactory class.
            var ctx = ApplicationContextProvider.getApplicationContext();
            return ctx.getBean(AnnotationSidebarRegistry.class) //
                    .getExtension(factoryId) //
                    .map($ -> $.createIcon(aId, aState)) //
                    .orElseGet(() -> new EmptyPanel(aId));
        }
        catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
