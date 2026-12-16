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
package de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.open;

import static de.tudarmstadt.ukp.clarin.webanno.api.annotation.page.AnnotationNavigationUserPrefs.KEY_ANNOTATION_NAVIGATION_USER_PREFS;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState.FINISHED;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState.IGNORE;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState.IN_PROGRESS;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState.NEW;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.ANNOTATOR;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.CURATOR;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.MANAGER;
import static de.tudarmstadt.ukp.inception.support.lambda.HtmlElementEvents.CHANGE_EVENT;
import static de.tudarmstadt.ukp.inception.support.lambda.LambdaBehavior.visibleWhen;
import static java.util.Collections.emptyMap;
import static java.util.stream.Collectors.toList;
import static org.apache.commons.lang3.StringUtils.defaultIfEmpty;
import static wicket.contrib.input.events.EventType.click;

import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.apache.wicket.RestartResponseException;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.OnChangeAjaxBehavior;
import org.apache.wicket.extensions.ajax.markup.html.modal.ModalDialog;
import org.apache.wicket.feedback.IFeedback;
import org.apache.wicket.markup.html.form.CheckBox;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.panel.GenericPanel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LambdaModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.ResourceModel;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.danekja.java.util.function.serializable.SerializableBiFunction;
import org.wicketstuff.event.annotation.OnEvent;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.config.KeyBindingsProperties;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.page.AnnotationPageBase;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.clarin.webanno.ui.core.page.ProjectPageBase;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DocumentEditor;
import de.tudarmstadt.ukp.inception.search.DocumentStatistics;
import de.tudarmstadt.ukp.inception.search.SearchService;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxFormComponentUpdatingBehavior;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxLink;
import de.tudarmstadt.ukp.inception.support.wicket.DecoratedObject;

/**
 * A panel used as Open dialog. It Lists all projects a user is member of for annotation/curation
 * and associated documents
 */
public class OpenDocumentDialogPanel
    extends GenericPanel<Project>
{
    private static final long serialVersionUID = 1299869948010875439L;

    private static final String CID_CLOSE_DIALOG = "closeDialog";
    private static final String CID_TABLE = "table";
    private static final String CID_FINISHED_DOCUMENTS_SKIPPED_BY_NAVIGATION = "finishedDocumentsSkippedByNavigation";
    private static final String CID_USER = "user";

    private @SpringBean ProjectService projectService;
    private @SpringBean DocumentService documentService;
    private @SpringBean UserDao userRepository;
    private @SpringBean PreferencesService preferencesService;
    private @SpringBean KeyBindingsProperties keyBindings;
    private @SpringBean SearchService searchService;

    private final DropDownChoice<DecoratedObject<User>> userListChoice;
    private final AnnotationDocumentTable table;

    private final IModel<Boolean> finishedDocumentsSkippedByNavigation;

    private final IModel<AnnotationSet> dataOwnerModel;
    private final SerializableBiFunction<Project, User, List<AnnotationDocument>> docListProvider;
    private final DocumentSelectedCallback onDocumentSelected;
    private final DocumentEditor requestingEditor;

    public OpenDocumentDialogPanel(String aId, IModel<Project> aProject,
            IModel<AnnotationSet> aDataOwner,
            SerializableBiFunction<Project, User, List<AnnotationDocument>> aDocListProvider)
    {
        this(aId, aProject, aDataOwner, aDocListProvider, null);
    }

    /**
     * @param aDataOwner
     *            whose annotations are pre-selected when the dialog opens. If {@code null} or
     *            resolving to {@code null} the session owner is used.
     * @param aOnDocumentSelected
     *            callback to be invoked with the chosen document and data owner on selection. If
     *            {@code null}, the document editor manager of the enclosing annotation page is
     *            asked to show it.
     */
    public OpenDocumentDialogPanel(String aId, IModel<Project> aProject,
            IModel<AnnotationSet> aDataOwner,
            SerializableBiFunction<Project, User, List<AnnotationDocument>> aDocListProvider,
            DocumentSelectedCallback aOnDocumentSelected)
    {
        this(aId, aProject, aDataOwner, aDocListProvider, aOnDocumentSelected, null);
    }

    /**
     * @param aRequestingEditor
     *            the editor that asked, or {@code null} for "no preference".
     */
    public OpenDocumentDialogPanel(String aId, IModel<Project> aProject,
            IModel<AnnotationSet> aDataOwner,
            SerializableBiFunction<Project, User, List<AnnotationDocument>> aDocListProvider,
            DocumentSelectedCallback aOnDocumentSelected, DocumentEditor aRequestingEditor)
    {
        super(aId, aProject);

        dataOwnerModel = aDataOwner;
        docListProvider = aDocListProvider;
        onDocumentSelected = aOnDocumentSelected;
        requestingEditor = aRequestingEditor;

        queue(userListChoice = createUserListChoice(CID_USER));

        queue(new LambdaAjaxLink(CID_CLOSE_DIALOG, this::actionCancel)
                .add(keyBindings.getDialog().getCloseDialog().toInputBehavior(click)));

        finishedDocumentsSkippedByNavigation = LambdaModel.of(
                this::isFinishedDocumentsSkippedByNavigation,
                this::setFinishedDocumentsSkippedByNavigation);
        var skipCheckBox = new CheckBox(CID_FINISHED_DOCUMENTS_SKIPPED_BY_NAVIGATION,
                finishedDocumentsSkippedByNavigation);
        // Navigation skips every TERMINAL state, i.e. FINISHED as well as IGNORE (locked). Only
        // managers and curators ever get locked documents in their list, so only they are told
        // about that half of the behaviour.
        skipCheckBox.setLabel(new ResourceModel(
                mayViewLocked() ? "finishedDocumentsSkippedByNavigation.withLocked"
                        : "finishedDocumentsSkippedByNavigation"));
        skipCheckBox.add(new LambdaAjaxFormComponentUpdatingBehavior(CHANGE_EVENT));
        queue(skipCheckBox);

        table = new AnnotationDocumentTable(CID_TABLE,
                LoadableDetachableModel.of(this::listDocuments), filterableStates());
        table.setOutputMarkupId(true);
        table.setStatisticsLoader(this::loadStatistics);
        queue(table);
    }

    /**
     * @return the states offered as filter chips. Locked (IGNORE) documents are listed for managers
     *         and curators - {@code DocumentAccess} lets them view locked documents - so they also
     *         get a chip to find them. Plain annotators never see locked documents of their own and
     *         are not offered the filter.
     */
    private AnnotationDocumentState[] filterableStates()
    {
        if (mayViewLocked()) {
            return new AnnotationDocumentState[] { NEW, IN_PROGRESS, FINISHED, IGNORE };
        }

        return new AnnotationDocumentState[] { NEW, IN_PROGRESS, FINISHED };
    }

    private boolean mayViewLocked()
    {
        var project = getModelObject();
        return project != null && projectService.hasRole(userRepository.getCurrentUser(), project,
                MANAGER, CURATOR);
    }

    private Map<Long, DocumentStatistics> loadStatistics(Collection<SourceDocument> aDocuments)
    {
        var project = getModelObject();
        var user = userListChoice.getModel().map(DecoratedObject::get).orElse(null).getObject();

        if (project == null || user == null || aDocuments == null || aDocuments.isEmpty()) {
            return emptyMap();
        }

        try {
            return searchService.getAnnotationCountsPerDocument(AnnotationSet.forUser(user),
                    project, aDocuments);
        }
        catch (Exception e) {
            // Search index may be missing/invalid (e.g. still being built or never created on
            // standalone install) — the dialog should still be usable without the count columns.
            return emptyMap();
        }
    }

    private boolean isFinishedDocumentsSkippedByNavigation()
    {
        var project = getModelObject();
        var sessionOwner = userRepository.getCurrentUser();
        return preferencesService.loadTraitsForUserAndProject(KEY_ANNOTATION_NAVIGATION_USER_PREFS,
                sessionOwner, project).isFinishedDocumentsSkippedByNavigation();
    }

    private void setFinishedDocumentsSkippedByNavigation(boolean aBoolean)
    {
        var project = getModelObject();
        var sessionOwner = userRepository.getCurrentUser();
        var prefs = preferencesService.loadTraitsForUserAndProject(
                KEY_ANNOTATION_NAVIGATION_USER_PREFS, sessionOwner, project);
        prefs.setFinishedDocumentsSkippedByNavigation(aBoolean);
        preferencesService.saveTraitsForUserAndProject(KEY_ANNOTATION_NAVIGATION_USER_PREFS,
                sessionOwner, project, prefs);
    }

    private DropDownChoice<DecoratedObject<User>> createUserListChoice(String aId)
    {
        var sessionOwner = userRepository.getCurrentUser();
        var decoratedSessionOwner = DecoratedObject.of(sessionOwner);
        var dataOwner = resolveDataOwner();

        var choice = new DropDownChoice<>(aId, Model.of(), listUsers());
        choice.setChoiceRenderer(new ChoiceRenderer<DecoratedObject<User>>()
        {
            private static final long serialVersionUID = 1L;

            @Override
            public Object getDisplayValue(DecoratedObject<User> aUser)
            {
                var user = aUser.get();
                var username = defaultIfEmpty(aUser.getLabel(), user.getUiName());
                if (user.equals(sessionOwner)) {
                    username += " (me)";
                }
                return username + (user.isEnabled() ? "" : " (deactivated)");
            }
        });
        choice.setOutputMarkupId(true);
        choice.add(visibleWhen(
                getModel().map(p -> projectService.hasRole(sessionOwner, p, MANAGER, CURATOR))));
        choice.add(OnChangeAjaxBehavior.onChange(this::actionSelectUser));

        if (choice.getChoices().contains(dataOwner)) {
            choice.setModelObject(dataOwner);
        }
        else if (choice.getChoices().contains(decoratedSessionOwner)) {
            choice.setModelObject(decoratedSessionOwner);
        }
        else if (!choice.getChoices().isEmpty()) {
            choice.setModelObject(choice.getChoices().get(0));
        }
        else {
            choice.setModelObject(null);
        }

        return choice;
    }

    private DecoratedObject<User> resolveDataOwner()
    {
        var dataOwner = dataOwnerModel != null ? dataOwnerModel.getObject() : null;
        if (dataOwner == null) {
            return null;
        }

        var user = userRepository.getUserOrCurationUser(dataOwner.id());
        return user != null ? DecoratedObject.of(user) : null;
    }

    private void actionSelectUser(AjaxRequestTarget aTarget)
    {
        table.getDataProvider().getModel().setObject(listDocuments());

        // Statistics are specific to the selected data owner and document list, so the cached
        // values are no longer valid once a different user is picked.
        table.getDataProvider().clearStatistics();

        aTarget.add(table);
    }

    private List<DecoratedObject<User>> listUsers()
    {
        var project = getModelObject();
        var sessionOwner = userRepository.getCurrentUser();

        var users = new ArrayList<DecoratedObject<User>>();

        if (!projectService.hasRole(sessionOwner, project, MANAGER, CURATOR)) {
            var du = DecoratedObject.of(sessionOwner);
            du.setLabel(sessionOwner.getUiName());
            users.add(du);
            return users;
        }

        var seen = new HashSet<String>();
        for (var user : projectService.listUsersWithRoleInProject(project, ANNOTATOR)) {
            seen.add(user.getUsername());
            var du = DecoratedObject.of(user);
            du.setLabel(user.getUiName());
            if (user.equals(sessionOwner)) {
                users.add(0, du);
            }
            else {
                users.add(du);
            }
        }

        // Former annotators: users that left annotation data behind but no longer hold the
        // ANNOTATOR permission (e.g. removed from the project or assigned a different role). Their
        // data stays accessible here as long as their account still exists - the display name
        // already flags them as former annotators. Data owners whose account was deleted entirely
        // cannot be opened in the editor yet (there is no User to drive the annotation state).
        for (var dataOwner : documentService.listDataOwners(project)) {
            if (seen.contains(dataOwner.id())) {
                continue;
            }

            var user = userRepository.get(dataOwner.id());
            if (user == null) {
                continue;
            }

            var du = DecoratedObject.of(user);
            du.setLabel(dataOwner.displayName());
            users.add(du);
        }

        return users;
    }

    private List<AnnotationDocument> listDocuments()
    {
        var project = getModelObject();
        var user = userListChoice.getModel().map(DecoratedObject::get).orElse(null).getObject();

        if (project == null || user == null) {
            return new ArrayList<>();
        }

        return docListProvider.apply(project, user);
    }

    @OnEvent
    public void onSourceDocumentOpenDocumentEvent(AnnotationDocumentOpenDocumentEvent aEvent)
    {
        if (onDocumentSelected != null) {
            var annDoc = aEvent.getAnnotationDocument();
            var documents = listDocuments().stream() //
                    .map(AnnotationDocument::getDocument) //
                    .collect(toList());
            onDocumentSelected.accept(aEvent.getTarget(), annDoc.getDocument(),
                    annDoc.getAnnotationSet(), documents);
        }
        else {
            var page = (AnnotationPageBase) getPage();
            try {
                var annDoc = aEvent.getAnnotationDocument();
                var manager = page.getDocumentEditorManager();

                manager.actionShowDocument(aEvent.getTarget(), requestingEditor,
                        annDoc.getDocument(), annDoc.getAnnotationSet());
            }
            catch (IOException | AnnotationException e) {
                getPage().error(e.getMessage());
                aEvent.getTarget().addChildren(getPage(), IFeedback.class);
                findParent(ModalDialog.class).close(aEvent.getTarget());
                return;
            }
        }

        findParent(ModalDialog.class).close(aEvent.getTarget());
    }

    private boolean hasDocumentOnScreen()
    {
        return getPage() instanceof AnnotationPageBase page
                && page.getDocumentEditorManager().hasOpenDocument();
    }

    private void actionCancel(AjaxRequestTarget aTarget)
    {
        userListChoice.detach();

        if (!hasDocumentOnScreen()) {
            try {
                var ppb = findParent(ProjectPageBase.class);
                if (ppb != null) {
                    ((ProjectPageBase) ppb).backToProjectPage();
                }
            }
            catch (RestartResponseException e) {
                throw e;
            }
            catch (Exception e) {
                setResponsePage(getApplication().getHomePage());
            }
        }

        findParent(ModalDialog.class).close(aTarget);
    }

    @FunctionalInterface
    public interface DocumentSelectedCallback
        extends Serializable
    {
        /**
         * @param aDocuments
         *            the documents that were on offer for {@code aDataOwner}. Pass this to
         *            {@link AnnotatorState#setDocument} as-is: it derives the document index and
         *            count from it, and any other list would put the editor at a position the user
         *            never saw.
         */
        void accept(AjaxRequestTarget aTarget, SourceDocument aDocument, AnnotationSet aDataOwner,
                List<SourceDocument> aDocuments);
    }
}
