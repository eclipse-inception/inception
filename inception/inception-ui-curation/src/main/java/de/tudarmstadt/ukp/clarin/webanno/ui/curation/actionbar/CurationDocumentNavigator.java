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
package de.tudarmstadt.ukp.clarin.webanno.ui.curation.actionbar;

import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.CURATION_FINISHED;
import static de.tudarmstadt.ukp.inception.curation.settings.CurationNavigationUserPrefs.KEY_CURATION_NAVIGATION_USER_PREFS;
import static de.tudarmstadt.ukp.inception.support.lambda.LambdaBehavior.visibleWhen;

import java.util.List;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.feedback.IFeedback;
import org.apache.wicket.markup.html.panel.GenericPanel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.spring.injection.annot.SpringBean;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.ActionBarContext;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.DocumentNavigationHandler;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.export.ExportDocumentDialog;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.config.KeyBindingsProperties;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.config.KeyBindingsUtil;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.page.AnnotationPageBase;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.documents.api.DocumentAccess;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxLink;
import de.tudarmstadt.ukp.inception.ui.curation.actionbar.opendocument.CurationOpenDocumentDialog;

public class CurationDocumentNavigator
    extends GenericPanel<AnnotatorState>
    implements DocumentNavigationHandler
{
    private static final long serialVersionUID = 7061696472939390003L;

    private @SpringBean KeyBindingsProperties keyBindings;
    private @SpringBean ProjectService projectService;
    private @SpringBean DocumentAccess documentAccess;
    private @SpringBean UserDao userService;
    private @SpringBean PreferencesService preferencesService;
    private @SpringBean DocumentService documentService;

    private AnnotationPageBase page;
    private DiamContext editorContext;

    private final ExportDocumentDialog exportDialog;
    private final IModel<List<SourceDocument>> documentList;

    public CurationDocumentNavigator(String aId, ActionBarContext aContext,
            IModel<List<SourceDocument>> aDocumentList)
    {
        super(aId, aContext.editor().getStateModel());

        documentList = aDocumentList;

        page = aContext.page();
        editorContext = aContext.editor();

        queue(new LambdaAjaxLink("showPreviousDocument", t -> actionShowPreviousDocument(t))
                .add(AttributeModifier
                        .append("title",
                                () -> " ("
                                        + KeyBindingsUtil.formatShortcut(
                                                keyBindings.getNavigation().getPreviousDocument())
                                        + ")")));

        queue(new LambdaAjaxLink("showNextDocument", t -> actionShowNextDocument(t))
                .add(AttributeModifier
                        .append("title",
                                () -> " ("
                                        + KeyBindingsUtil.formatShortcut(
                                                keyBindings.getNavigation().getNextDocument())
                                        + ")")));

        queue(new LambdaAjaxLink("showOpenDocumentDialog", this::actionShowOpenDocumentDialog));

        queue(exportDialog = new ExportDocumentDialog("exportDialog", getModel()));

        queue(new LambdaAjaxLink("showExportDialog", exportDialog::show) //
                .add(visibleWhen(this::isExportable)));
    }

    private boolean isExportable()
    {
        var sessionOwner = userService.getCurrentUser();
        return documentAccess.canExportAnnotationDocument(sessionOwner,
                getModelObject().getProject());
    }

    /**
     * Show the previous document, if exist
     * 
     * @param aTarget
     *            the AJAX request target
     */
    @Override
    public void actionShowPreviousDocument(AjaxRequestTarget aTarget)
    {
        var sessionOwner = userService.getCurrentUser();
        var state = getModelObject();
        var documents = documentList.getObject();

        var prefs = preferencesService.loadTraitsForUserAndProject(
                KEY_CURATION_NAVIGATION_USER_PREFS, sessionOwner, state.getProject());

        // Index of the current source document in the list
        var currentDocumentIndex = documents.indexOf(state.getDocument());

        while (true) {
            // If the first document
            if (currentDocumentIndex <= 0) {
                if (prefs.isFinishedDocumentsSkippedByNavigation()) {
                    getPage().info("There is no previous unfinished document.");
                }
                else {
                    getPage().info("There is no previous document.");
                }
                aTarget.addChildren(getPage(), IFeedback.class);
                return;
            }

            currentDocumentIndex--;

            var newDocument = documents.get(currentDocumentIndex);

            if (!prefs.isFinishedDocumentsSkippedByNavigation() || !isTerminal(newDocument)) {
                state.setDocument(documents.get(currentDocumentIndex), documents);
                editorContext.actionLoadDocument(aTarget);
                break;
            }
        }
    }

    /**
     * Show the next document if exist
     * 
     * @param aTarget
     *            the AJAX request target
     */
    @Override
    public void actionShowNextDocument(AjaxRequestTarget aTarget)
    {
        var sessionOwner = userService.getCurrentUser();
        var state = getModelObject();
        var documents = documentList.getObject();

        var prefs = preferencesService.loadTraitsForUserAndProject(
                KEY_CURATION_NAVIGATION_USER_PREFS, sessionOwner, state.getProject());

        // Index of the current source document in the list
        var currentDocumentIndex = documents.indexOf(state.getDocument());

        while (true) {
            // If the last document
            if (currentDocumentIndex < 0 || currentDocumentIndex >= documents.size() - 1) {
                if (prefs.isFinishedDocumentsSkippedByNavigation()) {
                    getPage().info("There is no next unfinished document.");
                }
                else {
                    getPage().info("There is no next document.");
                }
                aTarget.addChildren(getPage(), IFeedback.class);
                return;
            }

            currentDocumentIndex++;

            var newDocument = documents.get(currentDocumentIndex);
            if (!prefs.isFinishedDocumentsSkippedByNavigation() || !isTerminal(newDocument)) {
                state.setDocument(documents.get(currentDocumentIndex), documents);
                editorContext.actionLoadDocument(aTarget);
                break;
            }
        }
    }

    public void actionShowOpenDocumentDialog(AjaxRequestTarget aTarget)
    {
        getModelObject().clearSelection();
        page.getFooterItems().getObject().stream()
                .filter(component -> component instanceof CurationOpenDocumentDialog)
                .map(component -> (CurationOpenDocumentDialog) component) //
                .findFirst() //
                .ifPresent(dialog -> dialog.show(aTarget));
    }

    private boolean isTerminal(SourceDocument aDocument)
    {
        var doc = documentService.getSourceDocument(aDocument.getProject().getId(),
                aDocument.getId());
        return doc.getState() == CURATION_FINISHED;
    }
}
