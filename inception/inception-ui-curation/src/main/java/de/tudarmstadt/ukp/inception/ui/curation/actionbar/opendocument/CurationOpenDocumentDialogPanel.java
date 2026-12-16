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
package de.tudarmstadt.ukp.inception.ui.curation.actionbar.opendocument;

import static de.tudarmstadt.ukp.inception.curation.settings.CurationNavigationUserPrefs.KEY_CURATION_NAVIGATION_USER_PREFS;
import static de.tudarmstadt.ukp.inception.support.lambda.HtmlElementEvents.CHANGE_EVENT;
import static java.util.Collections.emptyMap;
import static wicket.contrib.input.events.EventType.click;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.apache.wicket.RestartResponseException;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.extensions.ajax.markup.html.modal.ModalDialog;
import org.apache.wicket.markup.html.form.CheckBox;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LambdaModel;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.danekja.java.util.function.serializable.SerializableBiConsumer;
import org.wicketstuff.event.annotation.OnEvent;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.page.AnnotationPageBase;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.ui.core.page.ProjectPageBase;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.search.DocumentStatistics;
import de.tudarmstadt.ukp.inception.search.SearchService;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxFormComponentUpdatingBehavior;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxLink;
import de.tudarmstadt.ukp.inception.support.wicket.input.InputBehavior;
import wicket.contrib.input.events.key.KeyType;

/**
 * A panel used as Open dialog. It Lists all projects a user is member of for annotation/curation
 * and associated documents
 */
public class CurationOpenDocumentDialogPanel
    extends Panel
{
    private static final long serialVersionUID = 1299869948010875439L;

    private static final String CID_TABLE = "table";
    private static final String CID_CLOSE_DIALOG = "closeDialog";
    private static final String CID_FINISHED_DOCUMENTS_SKIPPED_BY_NAVIGATION = "finishedDocumentsSkippedByNavigation";

    private @SpringBean ProjectService projectService;
    private @SpringBean DocumentService documentService;
    private @SpringBean UserDao userService;
    private @SpringBean PreferencesService preferencesService;
    private @SpringBean SearchService searchService;

    private final CurationDocumentTable table;

    private final IModel<List<SourceDocument>> documentList;
    private final IModel<Boolean> finishedDocumentsSkippedByNavigation;
    private final IModel<Project> project;
    private final SerializableBiConsumer<AjaxRequestTarget, SourceDocument> onDocumentSelected;

    /**
     * @param aProject
     *            the project whose documents are offered.
     * @param aDocumentList
     *            the documents to offer.
     * @param aOnDocumentSelected
     *            invoked with the chosen document.
     */
    public CurationOpenDocumentDialogPanel(String aId, IModel<Project> aProject,
            IModel<List<SourceDocument>> aDocumentList,
            SerializableBiConsumer<AjaxRequestTarget, SourceDocument> aOnDocumentSelected)
    {
        super(aId);

        project = aProject;
        documentList = aDocumentList;
        onDocumentSelected = aOnDocumentSelected;

        queue(new LambdaAjaxLink(CID_CLOSE_DIALOG, this::actionCancel)
                .add(new InputBehavior(new KeyType[] { KeyType.Escape }, click)));

        table = new CurationDocumentTable(CID_TABLE, documentList);
        table.setStatisticsLoader(this::loadStatistics);
        queue(table);

        finishedDocumentsSkippedByNavigation = LambdaModel.of(
                this::isFinishedDocumentsSkippedByNavigation,
                this::setFinishedDocumentsSkippedByNavigation);
        queue(new CheckBox(CID_FINISHED_DOCUMENTS_SKIPPED_BY_NAVIGATION,
                finishedDocumentsSkippedByNavigation) //
                        .add(new LambdaAjaxFormComponentUpdatingBehavior(CHANGE_EVENT)));
    }

    private Map<Long, DocumentStatistics> loadStatistics(Collection<SourceDocument> aDocuments)
    {
        var proj = project.getObject();

        if (proj == null || aDocuments == null || aDocuments.isEmpty()) {
            return emptyMap();
        }

        try {
            return searchService.getAnnotationCountsPerDocument(AnnotationSet.CURATION_SET, proj,
                    aDocuments);
        }
        catch (Exception e) {
            return emptyMap();
        }
    }

    private boolean isFinishedDocumentsSkippedByNavigation()
    {
        var project = this.project.getObject();
        var sessionOwner = userService.getCurrentUser();
        return preferencesService.loadTraitsForUserAndProject(KEY_CURATION_NAVIGATION_USER_PREFS,
                sessionOwner, project).isFinishedDocumentsSkippedByNavigation();
    }

    private void setFinishedDocumentsSkippedByNavigation(boolean aBoolean)
    {
        var project = this.project.getObject();
        var sessionOwner = userService.getCurrentUser();
        var prefs = preferencesService.loadTraitsForUserAndProject(
                KEY_CURATION_NAVIGATION_USER_PREFS, sessionOwner, project);
        prefs.setFinishedDocumentsSkippedByNavigation(aBoolean);
        preferencesService.saveTraitsForUserAndProject(KEY_CURATION_NAVIGATION_USER_PREFS,
                sessionOwner, project, prefs);
    }

    @OnEvent
    public void onCurationDocumentOpenDocumentEvent(CurationDocumentOpenDocumentEvent aEvent)
    {
        onDocumentSelected.accept(aEvent.getTarget(), aEvent.getSourceDocument());

        findParent(ModalDialog.class).close(aEvent.getTarget());
    }

    private boolean hasDocumentOnScreen()
    {
        return getPage() instanceof AnnotationPageBase page
                && page.getDocumentEditorManager().hasOpenDocument();
    }

    private void actionCancel(AjaxRequestTarget aTarget)
    {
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
}
