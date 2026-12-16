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

import java.io.IOException;
import java.util.Optional;

import org.apache.wicket.model.IModel;
import org.springframework.core.annotation.Order;

import com.networknt.schema.Schema;

import de.agilecoders.wicket.core.markup.html.bootstrap.image.Icon;
import de.agilecoders.wicket.extensions.markup.html.bootstrap.icon.FontAwesome7IconType;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.AnnotationSidebarFactory_ImplBase;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.AnnotationSidebar_ImplBase;
import de.tudarmstadt.ukp.inception.diam.sidebar.config.AnnotationBrowserSidebarAutoConfiguration;
import de.tudarmstadt.ukp.inception.preferences.ClientSidePreferenceKey;
import de.tudarmstadt.ukp.inception.preferences.ClientSideUserPreferencesProvider;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorViewState;
import de.tudarmstadt.ukp.inception.support.io.WatchedResourceFile;
import de.tudarmstadt.ukp.inception.support.json.JSONUtil;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.SidebarContext;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link AnnotationBrowserSidebarAutoConfiguration#annotationBrowserSidebarFactory}.
 * </p>
 */
@Order(1000)
public class DiamSidebarFactory
    extends AnnotationSidebarFactory_ImplBase
    implements ClientSideUserPreferencesProvider
{
    private static final ClientSidePreferenceKey<DiamSidebarFactoryUserPreferences> KEY_ANNOTATION_BROWSER_SIDEBAR_PREFS = //
            new ClientSidePreferenceKey<>(DiamSidebarFactoryUserPreferences.class,
                    "annotation/annotation-browser-sidebar");
    private WatchedResourceFile<Schema> userPreferencesSchema;

    public DiamSidebarFactory()
    {
        var userPreferencesSchemaFile = getClass()
                .getResource("DiamSidebarFactoryUserPreferences.schema.json");
        userPreferencesSchema = new WatchedResourceFile<>(userPreferencesSchemaFile,
                JSONUtil::loadJsonSchema);
    }

    @Override
    public String getDisplayName()
    {
        return "Annotations";
    }

    @Override
    public String getDescription()
    {
        return "List of annnotations.";
    }

    @Override
    public org.apache.wicket.Component createIcon(String aId, IModel<AnnotatorViewState> aState)
    {
        return new Icon(aId, FontAwesome7IconType.list_s);
    }

    @Override
    public AnnotationSidebar_ImplBase create(String aId, SidebarContext aContext)
    {
        return new DiamSidebar(aId, aContext, getUserPreferencesKey().get().getClientSideKey());
    }

    @SuppressWarnings({ "unchecked" })
    @Override
    public Optional<ClientSidePreferenceKey<DiamSidebarFactoryUserPreferences>> getUserPreferencesKey()
    {
        return Optional.of(KEY_ANNOTATION_BROWSER_SIDEBAR_PREFS);
    }

    @Override
    public Optional<Schema> getUserPreferencesSchema() throws IOException
    {
        return userPreferencesSchema.get();
    }
}
