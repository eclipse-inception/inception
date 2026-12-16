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
package de.tudarmstadt.ukp.inception.workload.dynamic.annotation;

import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState.FINISHED;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentStateChangeFlag.EXPLICIT_ANNOTATOR_USER_ACTION;
import static de.tudarmstadt.ukp.inception.support.lambda.LambdaBehavior.enabledWhen;
import static de.tudarmstadt.ukp.inception.support.lambda.LambdaBehavior.visibleWhen;

import java.io.IOException;

import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.extensions.ajax.markup.html.modal.ModalDialog;
import org.apache.wicket.feedback.IFeedback;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LambdaModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.spring.injection.annot.SpringBean;

import de.agilecoders.wicket.core.markup.html.bootstrap.behavior.CssClassNameModifier;
import de.agilecoders.wicket.extensions.markup.html.bootstrap.icon.FontAwesome7IconType;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.ActionBarContext;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.DocumentStateHandler;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.finish.FinishDocumentDialogContent;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.finish.FinishDocumentDialogModel;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.exception.ValidationException;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.page.AnnotationPageBase;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.bootstrap.BootstrapModalDialog;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DocumentEditor;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxLink;
import de.tudarmstadt.ukp.inception.workload.dynamic.DynamicWorkloadExtension;
import de.tudarmstadt.ukp.inception.workload.dynamic.trait.DynamicWorkloadTraits;
import de.tudarmstadt.ukp.inception.workload.dynamic.workflow.WorkflowExtensionPoint;
import de.tudarmstadt.ukp.inception.workload.model.WorkloadManagementService;
import de.tudarmstadt.ukp.inception.workload.ui.ResetAnnotationDocumentConfirmationDialogContentPanel;

/**
 * This is only enabled for annotators of a project with the dynamic workload enabled. An annotator
 * is no more able to switch between documents before finishing the current one. This increases the
 * usablility of the data, as all documents are finished and not only "started". Depending on the
 * workflow strategy selected by the project manager, the document distribution varies.
 */
public class DynamicAnnotatorWorkflowActionBarItemGroup
    extends Panel
    implements DocumentStateHandler
{
    private static final long serialVersionUID = 9215276761731631710L;

    private AnnotationPageBase page;

    private ModalDialog dialog;
    private final DocumentEditor editorContext;
    private final IModel<DynamicWorkloadTraits> traits;

    // SpringBeans
    private @SpringBean DocumentService documentService;
    private @SpringBean ProjectService projectService;
    private @SpringBean DynamicWorkloadExtension dynamicWorkloadExtension;
    private @SpringBean WorkloadManagementService workloadManagementService;
    private @SpringBean WorkflowExtensionPoint workflowExtensionPoint;

    public DynamicAnnotatorWorkflowActionBarItemGroup(String aId, ActionBarContext aContext)
    {
        super(aId);

        page = aContext.page();
        editorContext = aContext.editor();

        traits = LoadableDetachableModel
                .of(() -> dynamicWorkloadExtension.readTraits(workloadManagementService
                        .loadOrCreateWorkloadManagerConfiguration(getModelObject().getProject())));

        dialog = new BootstrapModalDialog("dialog");
        add(dialog);

        queue(createFinishDocumentLink("showFinishDocumentDialog"));

        queue(createResetDocumentLink("showResetDocumentDialog"));

        queue(new Label("state")
                .add(new CssClassNameModifier(LambdaModel.of(this::getStateClass))));
    }

    private LambdaAjaxLink createFinishDocumentLink(String aId)
    {
        var link = new LambdaAjaxLink(aId, this::actionFinishDocument);
        link.setOutputMarkupId(true);
        link.add(enabledWhen(this::isHostEditorEditable));
        return link;
    }

    private Component createResetDocumentLink(String aString)
    {
        var link = new LambdaAjaxLink(aString, this::actionRequestResetDocumentConfirmation);
        link.add(enabledWhen(this::isHostEditorEditable));
        link.add(visibleWhen(
                traits.map(DynamicWorkloadTraits::isDocumentResetAllowed).orElse(false)));
        return link;
    }

    private boolean isHostEditorEditable()
    {
        var context = editorContext;
        return context != null && context.getActionHandler().isEditable();
    }

    public AnnotatorState getModelObject()
    {
        return editorContext.getAnnotatorState();
    }

    public String getStateClass()
    {
        return FontAwesome7IconType.check_circle_r.cssClassName();
    }

    protected void actionRequestResetDocumentConfirmation(AjaxRequestTarget aTarget)
        throws IOException, AnnotationException
    {
        var content = new ResetAnnotationDocumentConfirmationDialogContentPanel(
                ModalDialog.CONTENT_ID);

        content.setExpectedResponseModel(editorContext.getStateModel()
                .map(AnnotatorState::getDocument).map(SourceDocument::getName));
        content.setConfirmAction(_target -> {
            editorContext.getActionHandler().ensureIsEditable();

            var state = getModelObject();
            documentService.resetAnnotationCas(state.getDocument(), state.getUser(),
                    EXPLICIT_ANNOTATOR_USER_ACTION);
            editorContext.actionLoadDocument(_target);
        });

        dialog.open(content, aTarget);
    }

    @Override
    public void actionFinishOrReopenDocument(AjaxRequestTarget aTarget)
        throws IOException, AnnotationException
    {
        if (getModelObject().getDocument() == null || !isHostEditorEditable()) {
            return;
        }

        actionFinishDocument(aTarget);
    }

    /**
     * This method represents the opening dialog upon clicking "Finish" for the current document.
     */
    private void actionFinishDocument(AjaxRequestTarget aTarget)
        throws IOException, AnnotationException
    {
        var manager = workloadManagementService
                .loadOrCreateWorkloadManagerConfiguration(getModelObject().getProject());
        var traits = dynamicWorkloadExtension.readTraits(manager);

        try {
            page.actionValidateDocument(aTarget, editorContext);
        }
        catch (ValidationException e) {
            page.error("Document cannot be marked as finished: " + e.getMessage());
            aTarget.addChildren(page, IFeedback.class);
            return;
        }

        if (traits.isConfirmFinishingDocuments()) {
            var content = new FinishDocumentDialogContent(ModalDialog.CONTENT_ID,
                    Model.of(new FinishDocumentDialogModel()),
                    this::actionFinishDocumentDialogSubmitted);
            dialog.open(content, aTarget);
        }
        else {
            actionFinishDocumentConfirmedNoDialog(aTarget);
        }
    }

    private void actionFinishDocumentDialogSubmitted(AjaxRequestTarget aTarget,
            Form<FinishDocumentDialogModel> aForm)
        throws IOException, AnnotationException
    {
        var state = getModelObject();

        var newState = aForm.getModelObject().getState();

        var annotationDocument = documentService.getAnnotationDocument(state.getDocument(),
                state.getUser());
        annotationDocument.setAnnotatorComment(aForm.getModelObject().getComment());
        documentService.setAnnotationDocumentState(annotationDocument, newState,
                EXPLICIT_ANNOTATOR_USER_ACTION);

        goToNextDocument(aTarget);
    }

    private void actionFinishDocumentConfirmedNoDialog(AjaxRequestTarget aTarget)
        throws IOException, AnnotationException
    {
        var state = getModelObject();

        var annotationDocument = documentService.getAnnotationDocument(state.getDocument(),
                state.getUser());
        annotationDocument.setAnnotatorComment(null);
        documentService.setAnnotationDocumentState(annotationDocument, FINISHED,
                EXPLICIT_ANNOTATOR_USER_ACTION);

        goToNextDocument(aTarget);
    }

    private void goToNextDocument(AjaxRequestTarget aTarget)
    {
        var state = getModelObject();
        var user = state.getUser();
        var project = state.getProject();
        var nextDocument = dynamicWorkloadExtension.nextDocumentToAnnotate(project, user);

        if (!nextDocument.isPresent()) {
            // Nothing left, so returning to homepage and showing hint
            page.getSession().info("There are no more documents to annotate available for you.");
            page.setResponsePage(page.getApplication().getHomePage());
            return;
        }

        // Assign a new document with actionLoadDocument
        state.setDocument(nextDocument.get(),
                documentService.listSourceDocuments(nextDocument.get().getProject()));

        editorContext.actionLoadDocument(aTarget);
    }
}
