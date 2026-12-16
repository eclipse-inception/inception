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
package de.tudarmstadt.ukp.inception.diam.editor.config;

import static de.tudarmstadt.ukp.inception.diam.service.DiamWebsocketController.PARAM_SESSION_OWNER;
import static de.tudarmstadt.ukp.inception.diam.service.DiamWebsocketController.TOPIC_ELEMENT_SESSION_OWNER;
import static de.tudarmstadt.ukp.inception.websocket.config.MessageExpressionAuthorizationManager.expression;
import static de.tudarmstadt.ukp.inception.websocket.config.WebSocketConstants.PARAM_DOCUMENT;
import static de.tudarmstadt.ukp.inception.websocket.config.WebSocketConstants.PARAM_PROJECT;
import static de.tudarmstadt.ukp.inception.websocket.config.WebSocketConstants.PARAM_USER;
import static de.tudarmstadt.ukp.inception.websocket.config.WebSocketConstants.TOPIC_ELEMENT_DOCUMENT;
import static de.tudarmstadt.ukp.inception.websocket.config.WebSocketConstants.TOPIC_ELEMENT_PROJECT;
import static de.tudarmstadt.ukp.inception.websocket.config.WebSocketConstants.TOPIC_ELEMENT_USER;

import java.lang.invoke.MethodHandles;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.annotation.menu.ContextMenuItemRegistry;
import de.tudarmstadt.ukp.inception.diam.editing.AnnotationEditingService;
import de.tudarmstadt.ukp.inception.diam.editing.AnnotationEditingServiceImpl;
import de.tudarmstadt.ukp.inception.diam.editor.actions.CreateRelationAnnotationHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.CreateSpanAnnotationHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.DeleteAnnotationHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.EditorAjaxRequestHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.EditorAjaxRequestHandlerExtensionPoint;
import de.tudarmstadt.ukp.inception.diam.editor.actions.EditorAjaxRequestHandlerExtensionPointImpl;
import de.tudarmstadt.ukp.inception.diam.editor.actions.ExtensionActionHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.FillSlotWithExistingAnnotationHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.FillSlotWithNewAnnotationHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.ImplicitUnarmSlotHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.LazyDetailsHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.LinkToContextMenuItem;
import de.tudarmstadt.ukp.inception.diam.editor.actions.LoadAnnotationsHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.LoadPreferences;
import de.tudarmstadt.ukp.inception.diam.editor.actions.MoveSpanAnnotationHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.RefreshHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.SavePreferences;
import de.tudarmstadt.ukp.inception.diam.editor.actions.ScrollToHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.SelectAnnotationHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.ShowContextMenuHandler;
import de.tudarmstadt.ukp.inception.diam.editor.lazydetails.LazyDetailsLookupService;
import de.tudarmstadt.ukp.inception.diam.editor.lazydetails.LazyDetailsLookupServiceImpl;
import de.tudarmstadt.ukp.inception.diam.model.compact.CompactSerializer;
import de.tudarmstadt.ukp.inception.diam.model.compact.CompactSerializerImpl;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.editor.AnnotationEditorExtensionRegistry;
import de.tudarmstadt.ukp.inception.preferences.ClientSiderUserPreferencesProviderRegistry;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;
import de.tudarmstadt.ukp.inception.rendering.pipeline.RenderingPipeline;
import de.tudarmstadt.ukp.inception.rendering.vmodel.serialization.VDocumentSerializerExtensionPoint;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import de.tudarmstadt.ukp.inception.schema.api.config.AnnotationSchemaProperties;
import de.tudarmstadt.ukp.inception.schema.api.feature.FeatureSupportRegistry;
import de.tudarmstadt.ukp.inception.schema.api.layer.LayerSupportRegistry;
import de.tudarmstadt.ukp.inception.websocket.security.StompSecurityConfigurer;

@Configuration
public class DiamAutoConfig
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    @Bean
    public EditorAjaxRequestHandlerExtensionPoint editorAjaxRequestHandlerExtensionPoint(
            @Lazy @Autowired(required = false) List<EditorAjaxRequestHandler> aExtensions)
    {
        return new EditorAjaxRequestHandlerExtensionPointImpl(aExtensions);
    }

    @Bean
    public SelectAnnotationHandler selectAnnotationHandler(AnnotationSchemaService aSchemaService)
    {
        return new SelectAnnotationHandler(aSchemaService);
    }

    @Bean
    public ScrollToHandler scrollToHandler(DocumentService aDocumentService)
    {
        return new ScrollToHandler(aDocumentService);
    }

    @Bean
    public ExtensionActionHandler extensionActionHandler(
            AnnotationEditorExtensionRegistry aExtensionRegistry)
    {
        return new ExtensionActionHandler(aExtensionRegistry);
    }

    @Bean
    public CreateSpanAnnotationHandler createSpanAnnotationHandler(
            AnnotationSchemaService aSchemaService)
    {
        return new CreateSpanAnnotationHandler(aSchemaService);
    }

    @Bean
    public MoveSpanAnnotationHandler moveSpanAnnotationHandler(
            AnnotationSchemaService aAnnotationService)
    {
        return new MoveSpanAnnotationHandler(aAnnotationService);
    }

    @Bean
    public CreateRelationAnnotationHandler createRelationAnnotationHandler(
            AnnotationSchemaService aSchemaService,
            AnnotationSchemaProperties aAnnotationSchemaProperties)
    {
        return new CreateRelationAnnotationHandler(aSchemaService, aAnnotationSchemaProperties);
    }

    @Bean
    public ShowContextMenuHandler showContextMenuHandler(
            ContextMenuItemRegistry aContextMenuItemRegistry)
    {
        return new ShowContextMenuHandler(aContextMenuItemRegistry);
    }

    @Bean
    public DeleteAnnotationHandler deleteAnnotationHandler(
            AnnotationSchemaService aAnnotationService)
    {
        return new DeleteAnnotationHandler(aAnnotationService);
    }

    @Bean
    public FillSlotWithExistingAnnotationHandler fillSlotWithExistingAnnotationHandler()
    {
        return new FillSlotWithExistingAnnotationHandler();
    }

    @Bean
    public FillSlotWithNewAnnotationHandler fillSlotWithNewAnnotationHandler()
    {
        return new FillSlotWithNewAnnotationHandler();
    }

    @Bean
    public LazyDetailsHandler lazyDetailHandler(LazyDetailsLookupService aLazyDetailsLookupService)
    {
        return new LazyDetailsHandler(aLazyDetailsLookupService);
    }

    @Bean
    public ImplicitUnarmSlotHandler implicitUnarmSlotHandler()
    {
        return new ImplicitUnarmSlotHandler();
    }

    @Bean
    public LazyDetailsLookupService lazyDetailsLookupService(
            AnnotationSchemaService aAnnotationService,
            AnnotationEditorExtensionRegistry aExtensionRegistry,
            LayerSupportRegistry aLayerSupportRegistry,
            FeatureSupportRegistry aFeatureSupportRegistry)
    {
        return new LazyDetailsLookupServiceImpl(aAnnotationService, aExtensionRegistry,
                aLayerSupportRegistry, aFeatureSupportRegistry);
    }

    @Bean
    public LoadAnnotationsHandler loadAnnotationsHandler(RenderingPipeline aRenderingPipeline,
            VDocumentSerializerExtensionPoint aVDocumentSerializerExtensionPoint,
            UserDao aUserService)
    {
        return new LoadAnnotationsHandler(aRenderingPipeline, aVDocumentSerializerExtensionPoint,
                aUserService);
    }

    @Bean
    public RefreshHandler refreshHandler()
    {
        return new RefreshHandler();
    }

    @Bean
    public CompactSerializer compactSerializer(AnnotationSchemaProperties aProperties)
    {
        return new CompactSerializerImpl(aProperties);
    }

    @Bean
    public LoadPreferences loadPreferences(UserDao aUserService,
            PreferencesService aPreferencesService)
    {
        return new LoadPreferences(aUserService, aPreferencesService);
    }

    @Bean
    public SavePreferences savePreferences(UserDao aUserService,
            PreferencesService aPreferencesService,
            ClientSiderUserPreferencesProviderRegistry aClientSiderUserPreferencesProviderRegistry)
    {
        return new SavePreferences(aUserService, aPreferencesService,
                aClientSiderUserPreferencesProviderRegistry);
    }

    @Bean
    public LinkToContextMenuItem linkToContextMenuItem(AnnotationSchemaService aSchemaService,
            CreateRelationAnnotationHandler aCreateRelationAnnotationHandler)
    {
        return new LinkToContextMenuItem(aSchemaService, aCreateRelationAnnotationHandler);
    }

    @Bean
    public StompSecurityConfigurer annotationEditorWebsocketSecurity()
    {
        return (aBuilder, aMAH) -> {
            LOG.debug("Configuring websocket security for annotation editor controller");

            final var annotationEditorBaseTopic = TOPIC_ELEMENT_PROJECT + "{" + PARAM_PROJECT + "}"
                    + TOPIC_ELEMENT_DOCUMENT + "{" + PARAM_DOCUMENT + "}" + TOPIC_ELEMENT_USER + "{"
                    + PARAM_USER + "}";

            final var annotationEditorTopic = annotationEditorBaseTopic + "/**";

            final var viewportTopic = annotationEditorBaseTopic + TOPIC_ELEMENT_SESSION_OWNER + "{"
                    + PARAM_SESSION_OWNER + "}/**";

            final var canViewAsSelf = "@documentAccess.canViewAnnotationDocument(#" + PARAM_PROJECT
                    + ", #" + PARAM_DOCUMENT + ", #" + PARAM_USER + ") and #" + PARAM_SESSION_OWNER
                    + " == authentication.name";

            aBuilder.simpSubscribeDestMatchers("/app" + viewportTopic)
                    .access(expression(aMAH, canViewAsSelf));

            aBuilder.simpSubscribeDestMatchers("/topic" + viewportTopic)
                    .access(expression(aMAH, canViewAsSelf));

            aBuilder.simpSubscribeDestMatchers("/app" + annotationEditorTopic)
                    .access(expression(aMAH, "@documentAccess.canViewAnnotationDocument(#"
                            + PARAM_PROJECT + ", #" + PARAM_DOCUMENT + ", #" + PARAM_USER + ")"));

            aBuilder.simpSubscribeDestMatchers("/topic" + annotationEditorTopic)
                    .access(expression(aMAH, "@documentAccess.canViewAnnotationDocument(#"
                            + PARAM_PROJECT + ", #" + PARAM_DOCUMENT + ", #" + PARAM_USER + ")"));
        };
    }

    @Bean
    public AnnotationEditingService annotationEditingService(
            AnnotationSchemaService aAnnotationService)
    {
        return new AnnotationEditingServiceImpl(aAnnotationService);
    }
}
