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

import static de.tudarmstadt.ukp.clarin.webanno.security.WicketSecurityUtils.getCsrfTokenFromSession;
import static de.tudarmstadt.ukp.inception.diam.sidebar.preferences.DiamSidebarManagerPrefs.KEY_DIAM_SIDEBAR_MANAGER_PREFS;
import static de.tudarmstadt.ukp.inception.websocket.config.WebsocketConfig.WS_ENDPOINT;
import static java.lang.String.format;
import static org.apache.wicket.markup.head.JavaScriptHeaderItem.forReference;

import java.util.Map;

import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.Url;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.spring.injection.annot.SpringBean;

import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DocumentEditorManager;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.diam.editor.DiamAjaxBehavior;
import de.tudarmstadt.ukp.inception.diam.editor.DiamJavaScriptReference;
import de.tudarmstadt.ukp.inception.diam.model.compactv2.CompactSerializerV2Impl;
import de.tudarmstadt.ukp.inception.diam.model.websocket.ViewportDefinition;
import de.tudarmstadt.ukp.inception.editor.AnnotationEditorExtensionRegistry;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;
import de.tudarmstadt.ukp.inception.support.svelte.SvelteBehavior;
import de.tudarmstadt.ukp.inception.support.wicket.ContextMenu;
import jakarta.servlet.ServletContext;

public class DiamAnnotationBrowser
    extends WebMarkupContainer
{
    private static final long serialVersionUID = 3956364643964484470L;

    private @SpringBean ServletContext servletContext;
    private @SpringBean PreferencesService userPrefService;
    private @SpringBean AnnotationEditorExtensionRegistry extensionRegistry;
    private @SpringBean UserDao userService;

    private final String userPreferencesKey;
    private final ContextMenu contextMenu;

    private DiamAjaxBehavior diamBehavior;

    private final DocumentEditorManager manager;

    public DiamAnnotationBrowser(String aId, String aUserPreferencesKey, ContextMenu aContextMenu,
            DocumentEditorManager aManager)
    {
        super(aId);

        manager = aManager;
        userPreferencesKey = aUserPreferencesKey;
        contextMenu = aContextMenu;

        setOutputMarkupPlaceholderTag(true);
    }

    @Override
    protected void onInitialize()
    {
        super.onInitialize();

        add(diamBehavior = createDiamBehavior());
        add(new SvelteBehavior());
    }

    @Override
    protected void onConfigure()
    {
        super.onConfigure();

        var maybeState = manager.getActiveEditor().map(DiamContext::getAnnotatorState);

        var sessionOwner = userService.getCurrentUsername();

        if (maybeState.isEmpty() || maybeState.get().getDocument() == null
                || sessionOwner == null) {
            setDefaultModel(null);
            setVisible(false);
            return;
        }

        setVisible(true);

        var state = maybeState.get();

        var viewport = ViewportDefinition.builder() //
                .withDocument(state.getDocument()) //
                .withDataOwner(state.getUser().getUsername()) //
                .withSessionOwner(sessionOwner) //
                .withFormat(CompactSerializerV2Impl.ID) //
                .build();

        var managerPrefs = userPrefService
                .loadDefaultTraitsForProject(KEY_DIAM_SIDEBAR_MANAGER_PREFS, state.getProject());

        Map<String, Object> properties = Map.of( //
                "ajaxEndpointUrl", diamBehavior.getCallbackUrl(), //
                "wsEndpointUrl", constructEndpointUrl(), //
                "csrfToken", getCsrfTokenFromSession(), //
                "topicChannel", viewport.getTopic(), //
                "pinnedGroups", managerPrefs.getPinnedGroups(), //
                "enableExtensions", state.getEnabledExtensions(), //
                "userPreferencesKey", userPreferencesKey);

        // model will be added as props to Svelte component
        setDefaultModel(Model.ofMap(properties));
    }

    private String constructEndpointUrl()
    {
        var endPointUrl = Url.parse(format("%s%s", servletContext.getContextPath(), WS_ENDPOINT));
        endPointUrl.setProtocol("ws");
        var fullUrl = RequestCycle.get().getUrlRenderer().renderFullUrl(endPointUrl);
        return fullUrl;
    }

    protected DiamAjaxBehavior createDiamBehavior()
    {
        return new DiamAjaxBehavior(() -> manager.getActiveEditor().orElse(null), contextMenu);
    }

    @Override
    public void renderHead(IHeaderResponse aResponse)
    {
        aResponse.render(forReference(DiamJavaScriptReference.get()));
    }
}
