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
package de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.preferences;

import static de.tudarmstadt.ukp.clarin.webanno.api.annotation.page.AnnotationEditorManagerPrefs.KEY_ANNOTATION_EDITOR_MANAGER_PREFS;

import org.apache.wicket.markup.html.panel.Panel;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.ActionBarExtension;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.page.AnnotationPageBase;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.AnnotationPageBase2;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.SidebarFooterItemFactory_ImplBase;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;

@Order(ActionBarExtension.ORDER_SETTINGS)
public class PreferencesSidebarFooterItemFactory
    extends SidebarFooterItemFactory_ImplBase
{
    private final PreferencesService preferencesService;

    public PreferencesSidebarFooterItemFactory(PreferencesService aPreferencesService)
    {
        preferencesService = aPreferencesService;
    }

    @Override
    public boolean accepts(AnnotationPageBase aContext)
    {
        var editorState = preferencesService.loadDefaultTraitsForProject(
                KEY_ANNOTATION_EDITOR_MANAGER_PREFS, aContext.getProject());

        return editorState.isPreferencesAccessAllowed();
    }

    @Override
    public Panel create(String aId, AnnotationPageBase2 aAnnotationPage)
    {
        return new PreferencesSidebarFooterItem(aId, aAnnotationPage);
    }
}
