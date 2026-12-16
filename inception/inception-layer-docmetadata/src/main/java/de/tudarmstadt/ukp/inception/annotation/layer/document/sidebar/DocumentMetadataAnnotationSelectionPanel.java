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
package de.tudarmstadt.ukp.inception.annotation.layer.document.sidebar;

import static de.tudarmstadt.ukp.clarin.webanno.curation.casdiff.CasDiff.doDiff;
import static de.tudarmstadt.ukp.inception.annotation.layer.document.api.DocumentMetadataLayerSupport.FEATURE_NAME_ORDER;
import static de.tudarmstadt.ukp.inception.recommendation.api.model.LearningRecordChangeLocation.MAIN_EDITOR;
import static de.tudarmstadt.ukp.inception.support.WebAnnoConst.CURATION_USER;
import static de.tudarmstadt.ukp.inception.support.lambda.HtmlElementEvents.CHANGE_EVENT;
import static de.tudarmstadt.ukp.inception.support.lambda.HtmlElementEvents.CLICK_EVENT;
import static de.tudarmstadt.ukp.inception.support.lambda.LambdaBehavior.enabledWhen;
import static de.tudarmstadt.ukp.inception.support.lambda.LambdaBehavior.visibleWhen;
import static de.tudarmstadt.ukp.inception.support.lambda.LambdaBehavior.visibleWhenNot;
import static de.tudarmstadt.ukp.inception.support.uima.ICasUtil.selectFsByAddr;
import static java.lang.String.format;
import static java.util.Collections.emptyList;
import static java.util.Comparator.comparing;
import static java.util.Optional.empty;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static org.apache.commons.lang3.StringUtils.defaultIfEmpty;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.join;
import static org.apache.uima.fit.util.FSUtil.getFeature;
import static org.apache.wicket.event.Broadcast.BREADTH;

import java.io.IOException;
import java.io.Serializable;
import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.uima.UIMAException;
import org.apache.uima.cas.CAS;
import org.apache.uima.jcas.cas.AnnotationBase;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.Session;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.feedback.IFeedback;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.GenericPanel;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.wicketstuff.event.annotation.OnEvent;

import de.tudarmstadt.ukp.clarin.webanno.constraints.evaluator.ConstraintsEvaluator;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationLayer;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.annotation.events.AnnotationEvent;
import de.tudarmstadt.ukp.inception.annotation.events.FeatureValueUpdatedEvent;
import de.tudarmstadt.ukp.inception.annotation.layer.document.api.DocumentMetadataLayerAdapter;
import de.tudarmstadt.ukp.inception.annotation.layer.document.api.DocumentMetadataLayerSupport;
import de.tudarmstadt.ukp.inception.annotation.layer.document.api.event.DocumentMetadataEvent;
import de.tudarmstadt.ukp.inception.curation.api.CurationSessionService;
import de.tudarmstadt.ukp.inception.curation.api.CurationVID;
import de.tudarmstadt.ukp.inception.curation.api.DiffAdapterRegistry;
import de.tudarmstadt.ukp.inception.curation.api.DocumentAnnotationMergeService;
import de.tudarmstadt.ukp.inception.curation.api.Position;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.recommendation.api.RecommendationService;
import de.tudarmstadt.ukp.inception.recommendation.api.event.AjaxRecommendationAcceptedEvent;
import de.tudarmstadt.ukp.inception.recommendation.api.event.AjaxRecommendationRejectedEvent;
import de.tudarmstadt.ukp.inception.recommendation.api.model.MetadataSuggestion;
import de.tudarmstadt.ukp.inception.recommendation.api.model.Predictions;
import de.tudarmstadt.ukp.inception.recommendation.api.model.SuggestionDocumentGroup;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DocumentEditorManager;
import de.tudarmstadt.ukp.inception.rendering.selection.EditorContentReplacedEvent;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import de.tudarmstadt.ukp.inception.schema.api.feature.FeatureSupportRegistry;
import de.tudarmstadt.ukp.inception.schema.api.feature.TypeUtil;
import de.tudarmstadt.ukp.inception.schema.api.layer.LayerSupportRegistry;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxEventBehavior;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxFormComponentUpdatingBehavior;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxLink;

public class DocumentMetadataAnnotationSelectionPanel
    extends GenericPanel<AnnotatorState>
{
    private static final long serialVersionUID = 8318858582025740458L;

    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
    private static final String CID_LABEL = "label";
    private static final String CID_SCORE = "score";
    private static final String CID_LAYER = "layer";
    private static final String CID_LAYERS = "layers";
    private static final String CID_LAYERS_CONTAINER = "layersContainer";
    private static final String CID_ANNOTATION = "annotation";
    private static final String CID_ANNOTATIONS = "annotations";
    private static final String CID_ANNOTATIONS_CONTAINER = "annotationsContainer";
    private static final String CID_ANNOTATION_DETAILS = "annotationDetails";
    private static final String CID_NO_LAYERS_WARNING = "noLayersWarning";
    private static final String CID_CREATE = "create";
    private static final String CID_DELETE = "delete";
    private static final String CID_ACCEPT = "accept";
    private static final String CID_MERGE = "merge";
    private static final String CID_REJECT = "reject";
    private static final String CID_ACTION_GROUP = "actionGroup";
    private static final String CID_OPEN = "open";
    private static final String CID_CLOSE = "close";
    private static final String CID_VALIDATION_WARNING = "validationWarning";

    private @SpringBean LayerSupportRegistry layerSupportRegistry;
    private @SpringBean FeatureSupportRegistry fsRegistry;
    private @SpringBean AnnotationSchemaService annotationService;
    private @SpringBean RecommendationService recommendationService;
    private @SpringBean CurationSessionService curationSessionService;
    private @SpringBean DiffAdapterRegistry diffAdapterRegistry;
    private @SpringBean DocumentAnnotationMergeService documentAnnotationMergeService;
    private @SpringBean DocumentService documentService;
    private @SpringBean UserDao userService;

    private final DocumentEditorManager manager;
    private final IModel<Project> project;
    private final WebMarkupContainer layersContainer;

    private final IModel<AnnotationLayer> selectedLayer;
    private final IModel<List<LayerGroup>> layers;

    private VID selectedAnnotationVid;
    private int createdAnnotationAddress;

    public DocumentMetadataAnnotationSelectionPanel(String aId, DocumentEditorManager aManager,
            IModel<Project> aProject)
    {
        super(aId,
                () -> aManager.getActiveEditor().map(DiamContext::getAnnotatorState).orElse(null));

        setOutputMarkupPlaceholderTag(true);

        manager = aManager;
        project = aProject;

        selectedLayer = Model.of(listCreatableMetadataLayers().stream().findFirst().orElse(null));
        layers = LoadableDetachableModel.of(this::listLayers);
        var availableLayers = LoadableDetachableModel.of(this::listCreatableMetadataLayers);

        var content = new WebMarkupContainer("content");
        content.add(visibleWhenNot(layers.map(List::isEmpty).orElse(true)));
        add(content);

        var layer = new DropDownChoice<AnnotationLayer>(CID_LAYER);
        layer.setModel(selectedLayer);
        layer.setChoices(availableLayers);
        layer.setChoiceRenderer(new ChoiceRenderer<>("uiName"));
        layer.add(new LambdaAjaxFormComponentUpdatingBehavior(CHANGE_EVENT));
        layer.add(visibleWhenNot(availableLayers.map(List::isEmpty).orElse(true)));
        content.add(layer);

        content.add(new LambdaAjaxLink(CID_CREATE, this::actionCreate)
                .add(enabledWhen(this::isEditable)) //
                .add(visibleWhenNot(availableLayers.map(List::isEmpty).orElse(true))));

        layersContainer = new WebMarkupContainer(CID_LAYERS_CONTAINER);
        layersContainer.setOutputMarkupPlaceholderTag(true);
        layersContainer.add(createLayerGroupList());
        content.add(layersContainer);

        add(new WebMarkupContainer(CID_NO_LAYERS_WARNING)
                .add(visibleWhen(layers.map(List::isEmpty).orElse(true))));
    }

    private boolean isEditable()
    {
        return manager.getActiveEditor() //
                .map(context -> context.getActionHandler().isEditable()) //
                .orElse(false);
    }

    private void actionAcceptSuggestion(AjaxRequestTarget aTarget, AnnotationListItem aItem)
    {
        try {
            var context = manager.getActiveEditor().orElseThrow();
            context.getActionHandler().ensureIsEditable();

            acceptSuggestion(aTarget, aItem, context);
        }
        catch (Exception e) {
            handleException(this, aTarget, e);
        }
    }

    private void actionMergeCuration(AjaxRequestTarget aTarget, AnnotationListItem aItem)
    {
        try {
            var context = manager.getActiveEditor().orElseThrow();
            context.getActionHandler().ensureIsEditable();

            mergeCuration(aTarget, aItem, context);
        }
        catch (Exception e) {
            handleException(this, aTarget, e);
        }
    }

    private void acceptSuggestion(AjaxRequestTarget aTarget, AnnotationListItem aItem,
            DiamContext aContext)
        throws AnnotationException, IOException
    {
        var state = getModelObject();
        var dataOwner = state.getUser().getUsername();
        var sessionOwner = userService.getCurrentUser();
        var maybeSuggestion = recommendationService.getSuggestionByVID(sessionOwner,
                state.getDocument(), aItem.vid);

        if (maybeSuggestion.isEmpty()) {
            if (aTarget != null) {
                aTarget.addChildren(getPage(), IFeedback.class);
            }
            error("Suggestion no longer available, please refresh.");
            return;
        }

        var cas = aContext.getEditorCas();

        recommendationService.acceptSuggestion(sessionOwner.getUsername(), state.getDocument(),
                dataOwner, cas, maybeSuggestion.get().getKey(), maybeSuggestion.get().getValue(),
                MAIN_EDITOR);

        aContext.getActionHandler().writeEditorCas(cas);

        send(getPage(), BREADTH, new AjaxRecommendationAcceptedEvent(aTarget, state, aItem.vid));
    }

    private void mergeCuration(AjaxRequestTarget aTarget, AnnotationListItem aItem,
            DiamContext aContext)
        throws AnnotationException, IOException
    {
        var state = getModelObject();
        var curationVid = parseCurationVid(aItem.vid)
                .orElseThrow(() -> new IllegalStateException("Invalid curation item identifier"));
        var sourceVid = VID.parse(curationVid.getExtensionPayload());

        var sourceCas = documentService.readAnnotationCas(state.getDocument(),
                AnnotationSet.forUser(curationVid.getUsername()));
        var sourceFs = selectFsByAddr(sourceCas, sourceVid.getId());

        if (!(sourceFs instanceof AnnotationBase sourceAnnotation)) {
            throw new IllegalStateException("Curation source annotation could not be resolved");
        }

        var targetCas = aContext.getEditorCas();
        documentAnnotationMergeService.mergeDocumentAnnotation(state.getDocument(),
                state.getUser().getUsername(), aItem.layer, targetCas, sourceAnnotation);
        aContext.getActionHandler().writeEditorCas(targetCas);
        aTarget.add(layersContainer);
        aContext.actionRefreshDocument(aTarget);
    }

    private void actionRejectSuggestion(AjaxRequestTarget aTarget, AnnotationListItem aItem)
    {
        try {
            var context = manager.getActiveEditor().orElseThrow();
            context.getActionHandler().ensureIsEditable();

            var state = getModelObject();
            var dataOwner = state.getUser().getUsername();
            var sessionOwner = userService.getCurrentUser();
            var maybeSuggestion = recommendationService
                    .getSuggestionByVID(sessionOwner, state.getDocument(), aItem.vid)
                    .map(Pair::getValue);

            if (maybeSuggestion.isEmpty()) {
                return;
            }

            var aCas = context.getEditorCas();

            recommendationService.rejectSuggestion(sessionOwner.getUsername(), state.getDocument(),
                    dataOwner, maybeSuggestion.get(), MAIN_EDITOR);

            context.getActionHandler().writeEditorCas(aCas);

            send(getPage(), BREADTH,
                    new AjaxRecommendationRejectedEvent(aTarget, state, aItem.vid));
        }
        catch (Exception e) {
            handleException(this, aTarget, e);
        }
    }

    private void actionCreate(AjaxRequestTarget aTarget) throws AnnotationException, IOException
    {
        try {
            var context = manager.getActiveEditor().orElseThrow();
            context.getActionHandler().ensureIsEditable();

            var state = getModelObject();
            var adapter = (DocumentMetadataLayerAdapter) annotationService
                    .getAdapter(selectedLayer.getObject());
            var cas = context.getEditorCas();
            var fs = adapter.add(state.getDocument(), state.getUser().getUsername(), cas);

            createdAnnotationAddress = fs.getAddress();
            context.getActionHandler().writeEditorCas(cas);

            aTarget.add(layersContainer);

            context.actionRefreshDocument(aTarget);
        }
        catch (Exception e) {
            handleException(this, aTarget, e);
        }
    }

    private void actionDelete(AjaxRequestTarget aTarget,
            DocumentMetadataAnnotationDetailPanel aDetailPanel)
    {
        try {
            var context = manager.getActiveEditor().orElseThrow();
            context.getActionHandler().ensureIsEditable();

            // Load the boiler-plate
            var state = getModelObject();
            var cas = context.getEditorCas();
            var fs = selectFsByAddr(cas, aDetailPanel.getModelObject().getId());
            var adapter = annotationService.findAdapter(state.getProject(), fs);

            // Perform actual actions
            adapter.delete(state.getDocument(), state.getUser().getUsername(), cas, VID.of(fs));

            // persist changes
            context.getActionHandler().writeEditorCas(cas);

            if (Objects.equals(selectedAnnotationVid, aDetailPanel.getModelObject())) {
                selectedAnnotationVid = null;
            }

            remove(aDetailPanel);

            context.actionRefreshDocument(aTarget);
            aTarget.add(layersContainer);
        }
        catch (Exception e) {
            handleException(this, aTarget, e);
        }
    }

    private void actionSelect(AjaxRequestTarget aTarget,
            DocumentMetadataAnnotationDetailPanel detailPanel)
    {
        var clickedVid = detailPanel.getModelObject();
        if (Objects.equals(selectedAnnotationVid, clickedVid)) {
            // if already selected, de-select and close annotation
            selectedAnnotationVid = null;
        }
        else {
            selectedAnnotationVid = clickedVid;
        }

        aTarget.add(layersContainer);
    }

    private ListView<LayerGroup> createLayerGroupList()
    {
        return new ListView<LayerGroup>(CID_LAYERS, layers)
        {
            private static final long serialVersionUID = 1L;

            @Override
            protected void populateItem(ListItem<LayerGroup> aItem)
            {
                var layerGroup = aItem.getModelObject();
                var annotations = Model.ofList(layerGroup.annotations);

                aItem.add(new Label("layerName", layerGroup.layer.getUiName()));

                var layerInvalidFeatures = layerGroup.annotations.stream() //
                        .filter(item -> item.kind == ItemKind.ANNOTATION) //
                        .flatMap(item -> item.invalidFeatures.stream()) //
                        .distinct() //
                        .toList();

                var layerValidationWarning = new WebMarkupContainer(CID_VALIDATION_WARNING);
                layerValidationWarning.add(visibleWhen(() -> !layerInvalidFeatures.isEmpty()));
                layerValidationWarning.add(AttributeModifier.replace("title",
                        "Invalid or missing value in: " + join(layerInvalidFeatures, ", ")));
                aItem.add(layerValidationWarning);

                var container = new WebMarkupContainer(CID_ANNOTATIONS_CONTAINER);
                container.setOutputMarkupPlaceholderTag(true);
                container.add(createAnnotationList(annotations));
                aItem.add(container);

            }
        };
    }

    private ListView<AnnotationListItem> createAnnotationList(
            IModel<List<AnnotationListItem>> aAnnotations)
    {
        return new ListView<AnnotationListItem>(CID_ANNOTATIONS, aAnnotations)
        {
            private static final long serialVersionUID = -6833373063896777785L;

            @Override
            protected void populateItem(ListItem<AnnotationListItem> aItem)
            {
                aItem.setModel(CompoundPropertyModel.of(aItem.getModel()));

                var vid = aItem.getModelObject().vid;
                var itemState = aItem.getModelObject();
                var isRecommendation = itemState.kind == ItemKind.RECOMMENDATION;
                var isCuration = itemState.kind == ItemKind.CURATION;
                var hoverTarget = itemState.kind == ItemKind.ANNOTATION ? null : aItem;

                var container = new WebMarkupContainer(CID_ANNOTATION);
                container.setOutputMarkupId(true);
                container.add(visibleWhen(
                        () -> !itemState.singleton || itemState.kind != ItemKind.ANNOTATION));
                if (hoverTarget == null) {
                    applySidebarItemAttributes(container, itemState);
                }
                else {
                    applySidebarItemAttributes(hoverTarget, itemState);
                }
                aItem.add(container);

                Component detailPanel;
                if (itemState.kind == ItemKind.ANNOTATION) {
                    detailPanel = new DocumentMetadataAnnotationDetailPanel(CID_ANNOTATION_DETAILS,
                            Model.of(vid), manager,
                            DocumentMetadataAnnotationSelectionPanel.this.getModel());
                }
                else {
                    detailPanel = new WebMarkupContainer(CID_ANNOTATION_DETAILS);
                    detailPanel.setVisible(false);
                }
                aItem.add(detailPanel);

                if (itemState.kind == ItemKind.ANNOTATION) {
                    container.add(new LambdaAjaxEventBehavior(CLICK_EVENT, $ -> actionSelect($,
                            (DocumentMetadataAnnotationDetailPanel) detailPanel)));
                }

                if (detailPanel instanceof DocumentMetadataAnnotationDetailPanel metadataDetailPanel) {
                    metadataDetailPanel.add(visibleWhen(() -> isExpanded(aItem)));
                }

                if (itemState.kind == ItemKind.ANNOTATION
                        && createdAnnotationAddress == vid.getId()) {
                    createdAnnotationAddress = -1;
                    selectedAnnotationVid = vid;
                }

                var close = new WebMarkupContainer(CID_CLOSE);
                close.add(visibleWhen(
                        () -> isExpanded(aItem) && itemState.kind == ItemKind.ANNOTATION));
                close.setOutputMarkupId(true);
                container.add(close);

                var open = new WebMarkupContainer(CID_OPEN);
                open.add(visibleWhen(
                        () -> !isExpanded(aItem) && itemState.kind == ItemKind.ANNOTATION));
                open.setOutputMarkupId(true);
                container.add(open);

                container.add(new Label(CID_LABEL, defaultIfEmpty(itemState.label, "[No label]"))
                        .add(visibleWhen(() -> itemState.kind != ItemKind.ANNOTATION
                                || (!itemState.singleton && !isExpanded(aItem)))));

                var validationWarning = new WebMarkupContainer(CID_VALIDATION_WARNING);
                validationWarning.add(visibleWhen(() -> itemState.kind == ItemKind.ANNOTATION
                        && !itemState.invalidFeatures.isEmpty()));
                validationWarning.add(AttributeModifier.replace("title",
                        "Invalid or missing value in: " + join(itemState.invalidFeatures, ", ")));
                container.add(validationWarning);

                var actionGroup = new WebMarkupContainer(CID_ACTION_GROUP);
                if (isCuration) {
                    actionGroup.add(AttributeModifier.append("class", "curation-action-group"));
                }
                aItem.queue(actionGroup);

                aItem.queue(new LambdaAjaxLink(CID_DELETE,
                        $ -> actionDelete($, (DocumentMetadataAnnotationDetailPanel) detailPanel))
                                .add(AttributeModifier.replace("title", itemState.vid))
                                .add(visibleWhen(() -> itemState.kind == ItemKind.ANNOTATION
                                        && !itemState.singleton))
                                .add(enabledWhen(
                                        () -> isEditable() && !itemState.layer.isReadonly())));

                aItem.queue(new Label(CID_SCORE,
                        format(Session.get().getLocale(), "%.2f", itemState.score)).add(
                                visibleWhen(() -> isRecommendation && itemState.score != 0.0d)));

                aItem.queue(new Label("mergeScore",
                        format(Session.get().getLocale(), "%.2f", itemState.score))
                                .add(visibleWhen(() -> isCuration && itemState.score != 0.0d)));

                aItem.queue(
                        new LambdaAjaxLink(CID_ACCEPT, $ -> actionAcceptSuggestion($, itemState))
                                .add(AttributeModifier.replace("title", itemState.vid))
                                .add(visibleWhen(() -> isRecommendation && isEditable()
                                        && !itemState.layer.isReadonly())));

                aItem.queue(new LambdaAjaxLink(CID_MERGE, $ -> actionMergeCuration($, itemState))
                        .add(AttributeModifier.replace("title", itemState.vid))
                        .add(visibleWhen(() -> isCuration && isEditable()
                                && !itemState.layer.isReadonly())));

                aItem.queue(
                        new LambdaAjaxLink(CID_REJECT, $ -> actionRejectSuggestion($, itemState))
                                .add(AttributeModifier.replace("title", itemState.vid))
                                .add(visibleWhen(() -> isRecommendation && isEditable()
                                        && !itemState.layer.isReadonly())));

                aItem.setOutputMarkupId(true);
            }

            private boolean isExpanded(ListItem<AnnotationListItem> aItem)
            {
                var itemState = aItem.getModelObject();
                return itemState.kind == ItemKind.ANNOTATION
                        && (Objects.equals(selectedAnnotationVid, itemState.vid)
                                || itemState.singleton);
            }
        };
    }

    private void applySidebarItemAttributes(Component aComponent, AnnotationListItem aItem)
    {
        aComponent.add(AttributeModifier.replace("data-annotation-sidebar-item", true));
        aComponent.add(
                AttributeModifier.replace("data-annotation-sidebar-vid", aItem.vid.toString()));
        aComponent.add(
                AttributeModifier.replace("data-annotation-sidebar-layer-id", aItem.layer.getId()));
        aComponent.add(AttributeModifier.replace("data-annotation-sidebar-layer-name",
                aItem.layer.getUiName()));
        aComponent.add(AttributeModifier.replace("data-annotation-sidebar-kind",
                aItem.kind.name().toLowerCase(Locale.ROOT)));
        aComponent.add(AttributeModifier.replace("data-annotation-sidebar-label",
                defaultIfEmpty(aItem.label, "")));
        aComponent.add(AttributeModifier.replace("data-annotation-sidebar-score", aItem.score));
    }

    private List<AnnotationLayer> listMetadataLayers()
    {
        return annotationService.listAnnotationLayer(project.getObject()).stream()
                .filter(layer -> DocumentMetadataLayerSupport.TYPE.equals(layer.getType())
                        && layer.isEnabled()) //
                .toList();
    }

    private List<AnnotationLayer> listCreatableMetadataLayers()
    {
        return listMetadataLayers().stream() //
                .filter(layer -> !layer.isReadonly()) //
                .filter(layer -> !getLayerSupport(layer).readTraits(layer).isSingleton()) //
                .toList();
    }

    private DocumentMetadataLayerSupport getLayerSupport(AnnotationLayer aLayer)
    {
        return (DocumentMetadataLayerSupport) layerSupportRegistry.getLayerSupport(aLayer);
    }

    private List<LayerGroup> listLayers()
    {
        CAS cas;
        try {
            cas = manager.getActiveEditor().orElseThrow().getEditorCas();
        }
        catch (IOException | NoSuchElementException e) {
            LOG.error("Unable to load CAS", e);
            return emptyList();
        }

        var curationCandidatesByLayer = listCurationCandidatesByLayer(cas);

        return listMetadataLayers().stream() //
                .map(layer -> new LayerGroup(layer, listAnnotations(layer, cas,
                        curationCandidatesByLayer.getOrDefault(layer.getName(), emptyList()))))
                .toList();
    }

    private List<AnnotationListItem> listAnnotations(AnnotationLayer aLayer, CAS aCas,
            List<CurationCandidate> aCurationCandidates)
    {
        // Bulk-load all the features of this layer to avoid having to do repeated DB accesses
        // later
        var features = annotationService.listSupportedFeatures(aLayer);
        var layerSupport = getLayerSupport(aLayer);
        var singleton = layerSupport.readTraits(aLayer).isSingleton();

        var items = new ArrayList<AnnotationListItem>();
        generateAnnotationItems(aLayer, layerSupport, singleton, aCas, items, features);
        generateSuggestionItems(aLayer, layerSupport, singleton, aCas, items, features);
        generateCurationItems(aLayer, singleton, aCas, items, aCurationCandidates);
        return items;
    }

    private void generateAnnotationItems(AnnotationLayer aLayer,
            DocumentMetadataLayerSupport aLayerSupport, boolean aSingleton, CAS aCas,
            List<AnnotationListItem> aItems, List<AnnotationFeature> aFeatures)
    {
        var adapter = annotationService.getAdapter(aLayer);
        var renderer = aLayerSupport.createRenderer(aLayer,
                () -> annotationService.listAnnotationFeature(aLayer));

        var maybeType = adapter.getAnnotationType(aCas);
        if (!maybeType.isPresent()) {
            return;
        }

        var type = maybeType.get();
        var annotations = aCas.select(type).asList();
        var hasOrderFeature = type.getFeatureByBaseName(FEATURE_NAME_ORDER) != null;
        if (hasOrderFeature) {
            annotations.sort(comparing(fs -> getFeature(fs, FEATURE_NAME_ORDER, Integer.class)));
        }

        var constraintsEvaluator = new ConstraintsEvaluator();
        var constraints = getModelObject().getConstraints();

        for (var fs : annotations) {
            var renderedFeatures = renderer.renderLabelFeatureValues(adapter, fs, aFeatures);
            var labelText = TypeUtil.getUiLabelText(renderedFeatures);
            var order = hasOrderFeature ? getFeature(fs, FEATURE_NAME_ORDER, Integer.class) : 0;
            var invalidFeatures = new ArrayList<String>();
            for (var feature : aFeatures) {
                if (!feature.isEnabled()) {
                    continue;
                }

                if (!adapter.isFeatureDeclared(fs, feature)) {
                    continue;
                }

                if (constraintsEvaluator.isHiddenConditionalFeature(constraints, fs, feature)) {
                    continue;
                }

                if (!adapter.isFeatureValueValid(feature, fs)) {
                    invalidFeatures.add(feature.getUiName());
                }
            }
            aItems.add(new AnnotationListItem(VID.of(fs), labelText, aLayer, aSingleton, 0.0d,
                    order, ItemKind.ANNOTATION, invalidFeatures));
        }
    }

    private void generateSuggestionItems(AnnotationLayer aLayer,
            DocumentMetadataLayerSupport aLayerSupport, boolean aSingleton, CAS aCas,
            List<AnnotationListItem> aItems, List<AnnotationFeature> aFeatures)
    {
        var sessionOwner = userService.getSessionOwner();
        var predictions = recommendationService.getPredictions(sessionOwner, aLayer.getProject())
                .values();
        for (var preds : predictions) {
            generateSuggestionItems(preds, aLayer, aLayerSupport, aSingleton, aCas, aItems,
                    aFeatures);
        }
    }

    private void generateSuggestionItems(Predictions aPredictions, AnnotationLayer aLayer,
            DocumentMetadataLayerSupport aLayerSupport, boolean aSingleton, CAS aCas,
            List<AnnotationListItem> aItems, List<AnnotationFeature> aFeatures)
    {
        var state = getModelObject();
        var featuresIndex = aFeatures.stream()
                .collect(toMap(AnnotationFeature::getName, identity()));

        if (aPredictions != null) {
            var predictionsByDocument = aPredictions
                    .getPredictionsByDocument(state.getDocument().getId());

            var group = SuggestionDocumentGroup.groupsOfType(MetadataSuggestion.class,
                    predictionsByDocument);

            var sessionOwner = userService.getSessionOwner();
            recommendationService.calculateSuggestionVisibility(sessionOwner.getUsername(),
                    state.getDocument(), aCas, state.getUser().getUsername(), aLayer, group, -1,
                    -1);

            var pref = recommendationService.getPreferences(sessionOwner, state.getProject());

            for (var suggestion : predictionsByDocument) {
                if ((!suggestion.isVisible() && !pref.isShowAllPredictions())
                        || !Objects.equals(suggestion.getLayerId(), aLayer.getId())) {
                    continue;
                }

                if (suggestion instanceof MetadataSuggestion metadataSuggestion) {
                    var feature = featuresIndex.get(metadataSuggestion.getFeature());

                    // Retrieve the UI display label for the given feature value
                    var featureSupport = fsRegistry.findExtension(feature).orElseThrow();
                    var annotation = featureSupport.renderFeatureValue(feature,
                            metadataSuggestion.getLabel());
                    aItems.add(new AnnotationListItem(metadataSuggestion.getVID(), annotation,
                            aLayer, false, metadataSuggestion.getScore(), aItems.size(),
                            ItemKind.RECOMMENDATION));
                }
            }
        }
    }

    private void generateCurationItems(AnnotationLayer aLayer, boolean aSingleton, CAS aTargetCas,
            List<AnnotationListItem> aItems, List<CurationCandidate> aCurationCandidates)
    {
        if (aCurationCandidates.isEmpty()) {
            return;
        }

        var adapter = (DocumentMetadataLayerAdapter) annotationService.getAdapter(aLayer);

        for (var candidate : aCurationCandidates) {
            if (isBlank(candidate.label()) && existsAnyAnnotation(aTargetCas, adapter)) {
                continue;
            }

            aItems.add(new AnnotationListItem(
                    new CurationVID(candidate.sourceUser(), candidate.sourceVid()),
                    candidate.label(), aLayer, aSingleton, candidate.score(), candidate.order(),
                    ItemKind.CURATION));
        }
    }

    private Map<String, List<CurationCandidate>> listCurationCandidatesByLayer(CAS aTargetCas)
    {
        var state = getModelObject();
        var targetUser = state.getUser().getUsername();

        // The curation target can only be opened on the curation pages, so this also limits the
        // curation items to these pages - and in a split view to the pane showing the target
        if (!CURATION_USER.equals(targetUser)) {
            return Map.of();
        }

        var selectedDataOwners = curationSessionService.listDataOwnersReadyForCuration(
                userService.getSessionOwnerName(), state.getProject(), state.getDocument());

        if (selectedDataOwners.isEmpty()) {
            return Map.of();
        }

        // The editable target CAS goes first, then the read-only CASes of the other data owners.
        var casses = new LinkedHashMap<String, CAS>();
        casses.put(targetUser, aTargetCas);
        documentService.readAllAnnotationCases(state.getDocument(), selectedDataOwners)
                .forEach(casses::putIfAbsent);

        if (casses.size() <= 1) {
            return Map.of();
        }

        var metadataLayers = listMetadataLayers();
        var adapters = diffAdapterRegistry.getDiffAdapters(metadataLayers);
        var diff = doDiff(adapters, casses).toResult();
        var layersByName = metadataLayers.stream()
                .collect(toMap(AnnotationLayer::getName, identity()));
        var candidatesByLayer = new LinkedHashMap<String, List<CurationCandidate>>();
        // Derive the denominator from the CASes actually read (excluding the target CAS) so it
        // stays consistent with the numerator - readAllAnnotationCases silently omits owners
        // whose CAS fails to read, which would otherwise inflate the denominator.
        var totalAnnotatorCount = casses.size() - 1;

        for (var cfgSet : diff.getConfigurationSets()) {
            var layer = layersByName.get(cfgSet.getPosition().getType());
            if (layer == null || !isDocumentMetadataBasePosition(layer, cfgSet.getPosition())) {
                continue;
            }

            var adapter = (DocumentMetadataLayerAdapter) annotationService.getAdapter(layer);
            var features = annotationService.listSupportedFeatures(layer);
            var renderer = getLayerSupport(layer).createRenderer(layer,
                    () -> annotationService.listAnnotationFeature(layer));
            var candidates = candidatesByLayer.computeIfAbsent(layer.getName(),
                    $ -> new ArrayList<>());

            for (var cfg : cfgSet.getConfigurations()) {
                if (cfg.getCasGroupIds().contains(targetUser)) {
                    continue;
                }

                var representativeFs = cfg.getRepresentative(casses);
                if (!(representativeFs instanceof AnnotationBase representative)) {
                    continue;
                }

                var renderedFeatures = renderer.renderLabelFeatureValues(adapter, representative,
                        features);
                var labelText = TypeUtil.getUiLabelText(renderedFeatures);
                var order = representative.getType()
                        .getFeatureByBaseName(FEATURE_NAME_ORDER) != null
                                ? getFeature(representative, FEATURE_NAME_ORDER, Integer.class)
                                : candidates.size();
                var score = totalAnnotatorCount > 0
                        ? (double) cfg.getCasGroupIds().stream()
                                .filter(user -> !targetUser.equals(user)).count()
                                / (double) totalAnnotatorCount
                        : 0.0d;

                candidates.add(new CurationCandidate(cfg.getRepresentativeCasGroupId(),
                        VID.of(representative), labelText, score, order));
            }
        }

        return candidatesByLayer;
    }

    private boolean isDocumentMetadataBasePosition(AnnotationLayer aLayer, Position aPosition)
    {
        return Objects.equals(aLayer.getName(), aPosition.getType())
                && !aPosition.isLinkFeaturePosition();
    }

    private boolean existsAnyAnnotation(CAS aTargetCas, DocumentMetadataLayerAdapter aAdapter)
    {
        var targetType = aAdapter.getAnnotationType(aTargetCas);
        if (targetType.isEmpty()) {
            return false;
        }

        return aTargetCas.select(targetType.get()).findAny().isPresent();
    }

    private Optional<CurationVID> parseCurationVid(VID aVid)
    {
        if (aVid instanceof CurationVID curationVid) {
            return Optional.of(curationVid);
        }
        return empty();
    }

    @OnEvent
    public void onDocumentMetadataEvent(DocumentMetadataEvent aEvent)
    {
        if (!appliesToThisEditor(aEvent)) {
            return;
        }

        aEvent.getRequestTarget().ifPresent(target -> target.add(layersContainer));
        manager.getActiveEditor().ifPresent(
                ctx -> ctx.actionRefreshDocument(aEvent.getRequestTarget().orElse(null)));
    }

    @OnEvent
    public void onFeatureValueUpdated(FeatureValueUpdatedEvent aEvent)
    {
        if (!appliesToThisEditor(aEvent)) {
            return;
        }

        aEvent.getRequestTarget().ifPresent(target -> target.add(layersContainer));
        manager.getActiveEditor().ifPresent(
                ctx -> ctx.actionRefreshDocument(aEvent.getRequestTarget().orElse(null)));
    }

    /**
     * The document in this editor was replaced in place, e.g. by a curation re-merge, so the
     * annotations and curation suggestions listed here may no longer exist. The editor has just
     * reloaded itself, so only the list needs to be repainted.
     */
    @OnEvent
    public void onEditorContentReplaced(EditorContentReplacedEvent aEvent)
    {
        if (aEvent.getRequestHandler() == null || !aEvent.isFor(getModelObject())) {
            return;
        }

        aEvent.getRequestHandler().add(layersContainer);
    }

    /**
     * These are backend (hybrid) events broadcast page-wide, so - now that a page may host more
     * than one editor - we must check that the change actually concerns the document/owner shown in
     * this editor before reacting. Mirrors the content-tuple guard in
     * {@code AnnotationPageBase2.onFeatureValueUpdatedEvent}.
     */
    private boolean appliesToThisEditor(AnnotationEvent aEvent)
    {
        var state = getModelObject();
        if (state == null) {
            return false;
        }

        return Objects.equals(state.getProject(), aEvent.getProject())
                && Objects.equals(state.getDocument(), aEvent.getDocument())
                && Objects.equals(state.getUser().getUsername(), aEvent.getDocumentOwner());
    }

    protected static void handleException(Component aComponent, AjaxRequestTarget aTarget,
            Exception aException)
    {
        if (aTarget != null) {
            aTarget.addChildren(aComponent.getPage(), IFeedback.class);
        }

        try {
            throw aException;
        }
        catch (AnnotationException e) {
            aComponent.error("Error: " + e.getMessage());
            LOG.error("Error: " + ExceptionUtils.getRootCauseMessage(e), e);
        }
        catch (UIMAException e) {
            aComponent.error("Error: " + ExceptionUtils.getRootCauseMessage(e));
            LOG.error("Error: " + ExceptionUtils.getRootCauseMessage(e), e);
        }
        catch (Exception e) {
            aComponent.error("Error: " + e.getMessage());
            LOG.error("Error: " + e.getMessage(), e);
        }
    }

    private record LayerGroup(AnnotationLayer layer, List<AnnotationListItem> annotations)
        implements Serializable
    {}

    private record CurationCandidate(String sourceUser, VID sourceVid, String label, double score,
            int order)
        implements Serializable
    {}

    private enum ItemKind
    {
        ANNOTATION, RECOMMENDATION, CURATION
    }

    private record AnnotationListItem(VID vid, String label, AnnotationLayer layer,
            boolean singleton, double score, int order, ItemKind kind, List<String> invalidFeatures)
        implements Serializable
    {
        AnnotationListItem(VID vid, String label, AnnotationLayer layer, boolean singleton,
                double score, int order, ItemKind kind)
        {
            this(vid, label, layer, singleton, score, order, kind, emptyList());
        }
    }
}
