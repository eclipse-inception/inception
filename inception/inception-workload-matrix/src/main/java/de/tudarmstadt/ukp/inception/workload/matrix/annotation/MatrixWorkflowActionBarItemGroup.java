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
package de.tudarmstadt.ukp.inception.workload.matrix.annotation;

import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState.FINISHED;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState.IN_PROGRESS;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentStateChangeFlag.EXPLICIT_ANNOTATOR_USER_ACTION;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.CURATOR;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.MANAGER;
import static de.tudarmstadt.ukp.inception.support.lambda.LambdaBehavior.enabledWhen;
import static de.tudarmstadt.ukp.inception.support.lambda.LambdaBehavior.visibleWhen;

import java.io.IOException;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.extensions.ajax.markup.html.modal.ModalDialog;
import org.apache.wicket.feedback.IFeedback;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.ResourceModel;
import org.apache.wicket.spring.injection.annot.SpringBean;

import de.agilecoders.wicket.core.markup.html.bootstrap.behavior.CssClassNameModifier;
import de.agilecoders.wicket.extensions.markup.html.bootstrap.icon.FontAwesome7IconType;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.ActionBarContext;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.DocumentStateHandler;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.finish.FinishDocumentDialogContent;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.finish.FinishDocumentDialogModel;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.exception.ValidationException;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.page.AnnotationPageBase;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentStateChangeFlag;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.bootstrap.BootstrapModalDialog;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DocumentEditor;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxLink;
import de.tudarmstadt.ukp.inception.workload.matrix.MatrixWorkloadExtension;
import de.tudarmstadt.ukp.inception.workload.matrix.trait.MatrixWorkloadTraits;
import de.tudarmstadt.ukp.inception.workload.model.WorkloadManagementService;
import de.tudarmstadt.ukp.inception.workload.ui.ResetAnnotationDocumentConfirmationDialogContentPanel;

public class MatrixWorkflowActionBarItemGroup
    extends Panel
    implements DocumentStateHandler
{
    private static final long serialVersionUID = 4139817495914347777L;

    private @SpringBean DocumentService documentService;
    private @SpringBean ProjectService projectService;
    private @SpringBean UserDao userRepository;
    private @SpringBean WorkloadManagementService workloadManagementService;
    private @SpringBean MatrixWorkloadExtension matrixWorkloadExtension;
    private @SpringBean PreferencesService preferencesService;

    private final AnnotationPageBase page;
    private final DocumentEditor editorContext;
    private final ModalDialog dialog;
    private final IModel<MatrixWorkloadTraits> traits;
    private final LoadableDetachableModel<Boolean> reopenableByUser;

    public MatrixWorkflowActionBarItemGroup(String aId, ActionBarContext aContext)
    {
        super(aId);

        page = aContext.page();
        editorContext = aContext.editor();

        traits = LoadableDetachableModel
                .of(() -> matrixWorkloadExtension.readTraits(workloadManagementService
                        .loadOrCreateWorkloadManagerConfiguration(editorContext.getProject())));

        dialog = new BootstrapModalDialog("dialog");
        add(dialog);

        reopenableByUser = LoadableDetachableModel.of(this::isReopenableByUser);

        add(createToggleDocumentStateLink("toggleDocumentState"));

        add(createResetDocumentLink("showResetDocumentDialog"));
    }

    @Override
    protected void onDetach()
    {
        super.onDetach();
        reopenableByUser.detach();
        traits.detach();
    }

    private Component createResetDocumentLink(String aString)
    {
        var link = new LambdaAjaxLink(aString, this::actionRequestResetDocumentConfirmation);
        link.add(enabledWhen(this::isHostEditorEditable));
        link.add(visibleWhen(
                traits.map(MatrixWorkloadTraits::isDocumentResetAllowed).orElse(false)));
        return link;
    }

    private LambdaAjaxLink createToggleDocumentStateLink(String aId)
    {
        var link = new LambdaAjaxLink(aId, this::actionFinishOrReopen);
        link.setOutputMarkupId(true);
        link.add(enabledWhen(() -> isHostEditorEditable() || reopenableByUser.getObject()));

        var stateLabel = new Label("state");
        stateLabel.add(new CssClassNameModifier(LoadableDetachableModel.of(this::getStateClass)));
        stateLabel.add(AttributeModifier.replace("title", LoadableDetachableModel.of(() -> {
            var tooltip = this.getStateTooltip();
            return tooltip.wrapOnAssignment(stateLabel).getObject();
        })));

        link.add(stateLabel);

        return link;
    }

    private void actionFinishOrReopen(AjaxRequestTarget aTarget)
        throws AnnotationException, IOException
    {
        if (reopenableByUser.getObject()) {
            actionToggleDocumentState(aTarget);
        }
        else {
            actionRequestFinishDocumentConfirmation(aTarget);
        }
    }

    @Override
    public void actionFinishOrReopenDocument(AjaxRequestTarget aTarget)
        throws IOException, AnnotationException
    {
        if (editorContext.getViewState().getDocument() == null
                || !(isHostEditorEditable() || reopenableByUser.getObject())) {
            return;
        }

        actionFinishOrReopen(aTarget);
    }

    private boolean isHostEditorEditable()
    {
        var context = editorContext;
        return context != null && context.getActionHandler().isEditable();
    }

    private boolean isReopenableByUser()
    {
        var srcDoc = editorContext.getViewState().getDocument();

        if (srcDoc == null) {
            return false;
        }

        return matrixWorkloadExtension.isReopenableByUser(userRepository.getCurrentUser(), srcDoc);
    }

    protected AnnotationPageBase getAnnotationPage()
    {
        return page;
    }

    public ResourceModel getStateTooltip()
    {
        var state = editorContext.getViewState();

        if (documentService.isAnnotationFinished(state.getDocument(), state.getUser())) {
            return new ResourceModel(
                    reopenableByUser.getObject() ? "stateToggle.annotationFinishedReopenable"
                            : "stateToggle.annotationFinished");
        }
        else {
            return new ResourceModel("stateToggle.annotationInProgress");
        }
    }

    /**
     * The button shows the state that clicking it leads to (the tooltip says the current one), so
     * the symbols are the other way round than in status displays such as the monitoring page. The
     * curator's button on the curation pages follows the same convention.
     */
    public String getStateClass()
    {
        var state = editorContext.getViewState();

        if (documentService.isAnnotationFinished(state.getDocument(), state.getUser())) {
            // Re-open: AnnotationDocumentState.IN_PROGRESS.symbol()
            return FontAwesome7IconType.play_circle_r.cssClassName();
        }
        else {
            // Finish: AnnotationDocumentState.FINISHED.symbol()
            return FontAwesome7IconType.check_circle_r.cssClassName();
        }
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

            var state = editorContext.getViewState();
            documentService.resetAnnotationCas(state.getDocument(), state.getUser(),
                    EXPLICIT_ANNOTATOR_USER_ACTION);
            editorContext.actionLoadDocument(_target);
        });

        dialog.open(content, aTarget);
    }

    protected void actionRequestFinishDocumentConfirmation(AjaxRequestTarget aTarget)
        throws IOException, AnnotationException
    {
        try {
            page.actionValidateDocument(aTarget, editorContext);
        }
        catch (ValidationException e) {
            page.error("Document cannot be marked as finished: " + e.getMessage());
            aTarget.addChildren(page, IFeedback.class);
            return;
        }

        var dialogContent = new FinishDocumentDialogContent(ModalDialog.CONTENT_ID,
                Model.of(new FinishDocumentDialogModel()),
                this::actionFinishDocumentDialogSubmitted);

        dialog.open(dialogContent, aTarget);
    }

    private void actionFinishDocumentDialogSubmitted(AjaxRequestTarget aTarget,
            Form<FinishDocumentDialogModel> aForm)
    {
        var state = editorContext.getAnnotatorState();

        var newState = aForm.getModelObject().getState();

        var annotationDocument = documentService.getAnnotationDocument(state.getDocument(),
                state.getUser());
        annotationDocument.setAnnotatorComment(aForm.getModelObject().getComment());
        documentService.setAnnotationDocumentState(annotationDocument, newState,
                EXPLICIT_ANNOTATOR_USER_ACTION);

        if (newState == AnnotationDocumentState.IGNORE) {
            // Document is no longer accessible so it needs to be unloaded
            state.reset();
            editorContext.actionUnloadDocument(aTarget);
            return;
        }

        editorContext.refreshAfterDocumentStateChange(aTarget);
    }

    private void actionToggleDocumentState(AjaxRequestTarget aTarget)
        throws IOException, AnnotationException
    {
        var state = editorContext.getAnnotatorState();
        var document = state.getDocument();

        var sessionOwner = userRepository.getCurrentUser();
        var isOwnDocument = sessionOwner.equals(state.getUser());
        var canOverrideState = projectService.hasRole(sessionOwner, state.getProject(), CURATOR,
                MANAGER);

        if (!isOwnDocument && !canOverrideState) {
            page.error("You are not allowed to change the state of another user's document.");
            aTarget.addChildren(getPage(), IFeedback.class);
            return;
        }

        var annDoc = documentService.getAnnotationDocument(document, state.getUser());
        if (isOwnDocument && annDoc.getAnnotatorState() != annDoc.getState() && !canOverrideState) {
            page.error("Annotation state has been overridden by a project manager or curator. "
                    + "You cannot change it.");
            aTarget.addChildren(getPage(), IFeedback.class);
            return;
        }

        var actAsOverrider = !isOwnDocument
                || (annDoc.getAnnotatorState() != annDoc.getState() && canOverrideState);

        var flags = actAsOverrider ? new AnnotationDocumentStateChangeFlag[0]
                : new AnnotationDocumentStateChangeFlag[] { EXPLICIT_ANNOTATOR_USER_ACTION };

        // As manager/curator, we should be able to set the state. However, if we are a normal
        // annotator, we look at the annotator state here because annotators should only be able to
        // re-open documents that they closed themselves - not documents that were closed e.g. by a
        // manager
        var annState = actAsOverrider ? annDoc.getState() : annDoc.getAnnotatorState();
        switch (annState) {
        case IN_PROGRESS:
            documentService.setAnnotationDocumentState(annDoc, FINISHED, flags);
            editorContext.refreshAfterDocumentStateChange(aTarget);
            break;
        case FINISHED:
            documentService.setAnnotationDocumentState(annDoc, IN_PROGRESS, flags);
            editorContext.refreshAfterDocumentStateChange(aTarget);
            break;
        default:
            page.error(
                    "Can only change document state for documents that are finished or in progress, "
                            + "but document is in state [" + annState + "]");
            aTarget.addChildren(getPage(), IFeedback.class);
            break;
        }
    }
}
