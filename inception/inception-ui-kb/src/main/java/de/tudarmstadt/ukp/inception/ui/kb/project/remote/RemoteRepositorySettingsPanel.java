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
package de.tudarmstadt.ukp.inception.ui.kb.project.remote;

import static de.tudarmstadt.ukp.inception.security.client.auth.AuthenticationType.BASIC;
import static de.tudarmstadt.ukp.inception.security.client.auth.AuthenticationType.OAUTH_CLIENT_CREDENTIALS;
import static de.tudarmstadt.ukp.inception.support.lambda.HtmlElementEvents.CHANGE_EVENT;
import static java.util.Arrays.asList;

import java.util.Map;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.event.Broadcast;
import org.apache.wicket.markup.html.form.CheckBox;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.form.EnumChoiceRenderer;
import org.apache.wicket.markup.html.form.RequiredTextField;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import de.tudarmstadt.ukp.inception.kb.yaml.KnowledgeBaseProfile;
import de.tudarmstadt.ukp.inception.security.client.auth.AuthenticationTraitsEditor;
import de.tudarmstadt.ukp.inception.security.client.auth.AuthenticationType;
import de.tudarmstadt.ukp.inception.security.client.auth.NoAuthenticationTraitsEditor;
import de.tudarmstadt.ukp.inception.security.client.auth.basic.BasicAuthenticationTraits;
import de.tudarmstadt.ukp.inception.security.client.auth.basic.BasicAuthenticationTraitsEditor;
import de.tudarmstadt.ukp.inception.security.client.auth.oauth.OAuthClientCredentialsAuthenticationTraits;
import de.tudarmstadt.ukp.inception.security.client.auth.oauth.OAuthClientCredentialsAuthenticationTraitsEditor;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxFormComponentUpdatingBehavior;
import de.tudarmstadt.ukp.inception.ui.kb.project.KnowledgeBaseWrapper;
import de.tudarmstadt.ukp.inception.ui.kb.project.RemoteRepositoryUrlChangedEvent;
import de.tudarmstadt.ukp.inception.ui.kb.project.validators.Validators;

public class RemoteRepositorySettingsPanel
    extends Panel
{
    private static final long serialVersionUID = 8523349361503121641L;

    private static final String CID_AUTHENTICATION_TRAITS_EDITOR = "authenticationTraitsEditor";

    private final TextField<String> urlField;
    private final CheckBox skipSslValidation;
    private final DropDownChoice<AuthenticationType> authenticationType;

    private AuthenticationTraitsEditor<?> authenticationTraitsEditor;

    public RemoteRepositorySettingsPanel(String aId,
            CompoundPropertyModel<KnowledgeBaseWrapper> kbModel,
            Map<String, KnowledgeBaseProfile> aKnowledgeBaseProfiles)
    {
        super(aId, kbModel);

        urlField = new RequiredTextField<>("url");
        urlField.add(Validators.URL_VALIDATOR);
        urlField.add(
                new LambdaAjaxFormComponentUpdatingBehavior(CHANGE_EVENT, this::actionUrlChanged));
        queue(urlField);

        authenticationType = new DropDownChoice<>("authenticationType",
                asList(BASIC, OAUTH_CLIENT_CREDENTIALS), new EnumChoiceRenderer<>(this));
        authenticationType.add(new LambdaAjaxFormComponentUpdatingBehavior(CHANGE_EVENT,
                this::actionAuthenticationTypeSelected));
        authenticationType.setNullValid(true);
        queue(authenticationType);

        authenticationTraitsEditor = updateAuthenticationPanel();

        skipSslValidation = new CheckBox("skipSslValidation", kbModel.bind("kb.skipSslValidation"));
        skipSslValidation.setOutputMarkupPlaceholderTag(true);
        queue(skipSslValidation);
    }

    private void actionUrlChanged(AjaxRequestTarget aTarget)
    {
        // The set of named graphs offered for selection depends on the endpoint. Notify interested
        // components (e.g. the datasets field) that the URL changed so they can drop stale choices.
        send(getPage(), Broadcast.BREADTH, new RemoteRepositoryUrlChangedEvent(aTarget));
    }

    @SuppressWarnings("unchecked")
    public IModel<KnowledgeBaseWrapper> getModel()
    {
        return (IModel<KnowledgeBaseWrapper>) getDefaultModel();
    }

    private void actionAuthenticationTypeSelected(AjaxRequestTarget aTarget)
    {
        updateAuthenticationPanel();
        aTarget.add(authenticationTraitsEditor);
    }

    private AuthenticationTraitsEditor<?> updateAuthenticationPanel()
    {
        AuthenticationTraitsEditor<?> panel;

        KnowledgeBaseWrapper kbw = getModel().getObject();
        if (kbw.getAuthenticationType() != null) {
            switch (kbw.getAuthenticationType()) {
            case BASIC: {
                if (!(kbw.getTraits().getAuthentication() instanceof BasicAuthenticationTraits)) {
                    kbw.getTraits().setAuthentication(new BasicAuthenticationTraits());
                }

                panel = new BasicAuthenticationTraitsEditor(CID_AUTHENTICATION_TRAITS_EDITOR,
                        Model.of((BasicAuthenticationTraits) kbw.getTraits().getAuthentication()));
                break;
            }
            case OAUTH_CLIENT_CREDENTIALS: {
                if (!(kbw.getTraits()
                        .getAuthentication() instanceof OAuthClientCredentialsAuthenticationTraits)) {
                    kbw.getTraits()
                            .setAuthentication(new OAuthClientCredentialsAuthenticationTraits());
                }
                panel = new OAuthClientCredentialsAuthenticationTraitsEditor(
                        CID_AUTHENTICATION_TRAITS_EDITOR,
                        Model.of((OAuthClientCredentialsAuthenticationTraits) kbw.getTraits()
                                .getAuthentication()));
                break;

            }
            default:
                panel = new NoAuthenticationTraitsEditor(CID_AUTHENTICATION_TRAITS_EDITOR);
                break;
            }
        }
        else {
            panel = new NoAuthenticationTraitsEditor(CID_AUTHENTICATION_TRAITS_EDITOR);
        }

        panel.setOutputMarkupId(true);

        if (authenticationTraitsEditor == null
                || panel.getClass() != authenticationTraitsEditor.getClass()) {
            if (authenticationTraitsEditor != null) {
                authenticationTraitsEditor = (AuthenticationTraitsEditor<?>) authenticationTraitsEditor
                        .replaceWith(panel);
            }
            else {
                authenticationTraitsEditor = panel;
                queue(authenticationTraitsEditor);
            }
        }

        return authenticationTraitsEditor;
    }

    public void applyState()
    {
        authenticationTraitsEditor.commit();
    }
}
