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
package de.tudarmstadt.ukp.inception.diam.sidebar;

import org.wicketstuff.event.annotation.OnEvent;

import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.AnnotationSidebar_ImplBase;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.SidebarContext;
import de.tudarmstadt.ukp.inception.support.wicket.ContextMenu;
import de.tudarmstadt.ukp.inception.rendering.selection.ActiveEditorChangedEvent;
import de.tudarmstadt.ukp.inception.rendering.selection.EditorContentReplacedEvent;

public class DiamSidebar
    extends AnnotationSidebar_ImplBase
{
    private static final long serialVersionUID = -3062641971181309172L;

    private final String userPreferencesKey;

    private DiamAnnotationBrowser browser;
    private ContextMenu contextMenu;

    public DiamSidebar(String aId, SidebarContext aContext, String aUserPreferencesKey)
    {
        super(aId, aContext);

        userPreferencesKey = aUserPreferencesKey;

        contextMenu = new ContextMenu("contextMenu");
        add(contextMenu);

        add(browser = new DiamAnnotationBrowser("vis", userPreferencesKey, contextMenu,
                getDocumentEditorManager()));
    }

    @OnEvent
    public void onEditorContentReplaced(EditorContentReplacedEvent aEvent)
    {
        replaceBrowser();

        if (aEvent.getRequestHandler() != null) {
            aEvent.getRequestHandler().add(this);
        }
    }

    @OnEvent
    public void onActiveEditorChanged(ActiveEditorChangedEvent aEvent)
    {
        if (aEvent.getRequestHandler() == null) {
            return;
        }

        replaceBrowser();

        // The replacement has to be rendered, or the sidebar goes blank: the old component is gone
        // from the hierarchy and the new one has never been written to the response.
        aEvent.getRequestHandler().add(this);
    }

    private void replaceBrowser()
    {
        browser = (DiamAnnotationBrowser) browser.replaceWith(new DiamAnnotationBrowser("vis",
                userPreferencesKey, contextMenu, getDocumentEditorManager()));
    }
}
