/*
 * Licensed to the Technische Universität Darmstadt under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The Technische Universität Darmstadt
 * licenses this file to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.tudarmstadt.ukp.clarin.webanno.ui.annotation.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.AnnotationPageMenuItem;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.layer.LayerVisibilitySidebarFactory;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.addeditor.AddEditorSidebarFooterItemFactory;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.closesession.CloseSessionSidebarFooterItemFactory;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.preferences.PreferencesSidebarFooterItemFactory;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.undo.AnnotationUndoActionBarExtension;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import jakarta.servlet.ServletContext;

@ConditionalOnWebApplication
@Configuration
@EnableConfigurationProperties(DiffModePropertiesImpl.class)
public class AnnotationUIAutoConfiguration
{
    @Bean
    public AnnotationPageMenuItem annotationPageMenuItem(UserDao aUserRepo,
            ProjectService aProjectService, ServletContext aServletContext)
    {
        return new AnnotationPageMenuItem(aUserRepo, aProjectService, aServletContext);
    }

    @Bean
    public AnnotationUndoActionBarExtension annotationUndoActionBarExtension()
    {
        return new AnnotationUndoActionBarExtension();
    }

    @Bean
    public LayerVisibilitySidebarFactory layerVisibilitySidebarFactory()
    {
        return new LayerVisibilitySidebarFactory();
    }

    @Bean
    public AddEditorSidebarFooterItemFactory addEditorSidebarFooterItemFactory()
    {
        return new AddEditorSidebarFooterItemFactory();
    }

    @Bean
    public CloseSessionSidebarFooterItemFactory closeSessionSidebarFooterItemFactory()
    {
        return new CloseSessionSidebarFooterItemFactory();
    }

    @Bean
    public PreferencesSidebarFooterItemFactory preferencesSidebarFooterItemFactory(
            PreferencesService aPreferencesService)
    {
        return new PreferencesSidebarFooterItemFactory(aPreferencesService);
    }
}
