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
package de.tudarmstadt.ukp.inception.assistant.sidebar;

import static de.tudarmstadt.ukp.inception.assistant.sidebar.AssistantSidebarPrefs.KEY_ASSISTANT_SIDEBAR_PREFS;
import static de.tudarmstadt.ukp.inception.support.lambda.HtmlElementEvents.CHANGE_EVENT;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.wicketstuff.event.annotation.OnEvent;

import de.agilecoders.wicket.extensions.markup.html.bootstrap.icon.FontAwesome7IconType;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.AnnotationSidebar_ImplBase;
import de.tudarmstadt.ukp.inception.annotation.events.FeatureValueUpdatedEvent;
import de.tudarmstadt.ukp.inception.assistant.AssistantService;
import de.tudarmstadt.ukp.inception.assistant.documents.DocumentQueryService;
import de.tudarmstadt.ukp.inception.bootstrap.IconToggleBox;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;
import de.tudarmstadt.ukp.inception.scheduling.SchedulingService;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxFormComponentUpdatingBehavior;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxFormSubmittingBehavior;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxLink;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaModelAdapter;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.SidebarContext;

public class AssistantSidebar
    extends AnnotationSidebar_ImplBase
{
    private static final long serialVersionUID = -1585047099720374119L;

    private @SpringBean UserDao userService;
    private @SpringBean AssistantService assistantService;
    private @SpringBean DocumentQueryService documentQueryService;
    private @SpringBean SchedulingService schedulingService;
    private @SpringBean PreferencesService preferencesService;

    private AssistantPanel chat;

    private CompoundPropertyModel<AssistantSidebarPrefs> sidebarPrefs;
    private IModel<Boolean> debugMode;

    public AssistantSidebar(String aId, SidebarContext aContext)
    {
        super(aId, aContext);

        sidebarPrefs = new CompoundPropertyModel<>(Model.of(loadSidebarPrefs()));

        debugMode = new LambdaModelAdapter<>( //
                () -> assistantService.isDebugMode(userService.getCurrentUsername(),
                        getContext().getProject()), //
                onOff -> assistantService.setDebugMode(userService.getCurrentUsername(),
                        getContext().getProject(), onOff));

        chat = new AssistantPanel("chat", getDocumentEditorManager());
        queue(chat);

        var form = new Form<>("form", sidebarPrefs);
        add(form);

        form.add(new LambdaAjaxLink("reindex", this::actionReindex));

        form.add(new LambdaAjaxLink("clear", this::actionClear));

        form.add(new IconToggleBox("watchMode") //
                .setCheckedIcon(FontAwesome7IconType.eye_s) //
                .setCheckedTitle(Model.of("Watching annotation actions and commenting")) //
                .setUncheckedIcon(FontAwesome7IconType.eye_slash_s) //
                .setUncheckedTitle(Model.of("Not watching annotation actions")) //
                .add(new LambdaAjaxFormSubmittingBehavior(CHANGE_EVENT,
                        _target -> saveSidebarPrefs())));

        form.add(new IconToggleBox("debugMode") //
                .setCheckedIcon(FontAwesome7IconType.bug_s) //
                .setCheckedTitle(Model.of("Recording and showing internal messages")) //
                .setUncheckedIcon(FontAwesome7IconType.bug_slash_s) //
                .setUncheckedTitle(Model.of("Not recoording and showing internal messages")) //
                .setModel(debugMode) //
                .add(new LambdaAjaxFormComponentUpdatingBehavior(CHANGE_EVENT,
                        _target -> _target.add(chat))));
    }

    private AssistantSidebarPrefs loadSidebarPrefs()
    {
        var sessionOwner = userService.getCurrentUser();
        return preferencesService.loadTraitsForUserAndProject(KEY_ASSISTANT_SIDEBAR_PREFS,
                sessionOwner, getContext().getProject());
    }

    private void saveSidebarPrefs()
    {
        var sessionOwner = userService.getCurrentUser();
        preferencesService.saveTraitsForUserAndProject(KEY_ASSISTANT_SIDEBAR_PREFS, sessionOwner,
                getContext().getProject(), sidebarPrefs.getObject());
    }

    private void actionReindex(AjaxRequestTarget aTarget)
    {
        documentQueryService.rebuildIndexAsync(getContext().getProject());
    }

    private void actionClear(AjaxRequestTarget aTarget)
    {
        var sessionOwner = userService.getCurrentUsername();
        var project = getContext().getProject();
        assistantService.clearConversation(sessionOwner, project);
    }

    @OnEvent
    public void onFeatureValueUpdated(FeatureValueUpdatedEvent aEvent)
    {
        if (!sidebarPrefs.map(AssistantSidebarPrefs::isWatchMode).orElse(false).getObject()
                && aEvent.getNewValue() == null) {
            return;
        }

        var sessionOwner = userService.getCurrentUser();

        schedulingService.enqueue(WatchAnnotationTask.builder() //
                .withTrigger("Assistant watching") //
                .withSessionOwner(sessionOwner) //
                .withProject(aEvent.getProject()) //
                .withDocument(aEvent.getDocument()) //
                .withDataOwner(aEvent.getDocumentOwner()) //
                .withAnnotation(VID.of(aEvent.getFS())) //
                .build());
    }
}
