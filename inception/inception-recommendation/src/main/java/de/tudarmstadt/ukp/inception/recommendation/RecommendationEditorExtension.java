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
package de.tudarmstadt.ukp.inception.recommendation;

import static de.tudarmstadt.ukp.clarin.webanno.model.LinkMode.WITH_ROLE;
import static de.tudarmstadt.ukp.clarin.webanno.model.Mode.ANNOTATION;
import static de.tudarmstadt.ukp.inception.recommendation.api.model.LearningRecordChangeLocation.MAIN_EDITOR;
import static java.lang.String.format;
import static org.apache.commons.lang3.StringUtils.defaultIfBlank;
import static org.apache.wicket.event.Broadcast.BREADTH;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.lang3.tuple.Pair;
import org.apache.uima.cas.CAS;
import org.apache.uima.jcas.tcas.Annotation;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.feedback.IFeedback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;

import de.tudarmstadt.ukp.clarin.webanno.brat.message.AcceptActionResponse;
import de.tudarmstadt.ukp.clarin.webanno.brat.message.DoActionResponse;
import de.tudarmstadt.ukp.clarin.webanno.brat.message.RejectActionResponse;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationLayer;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.diam.editor.actions.ScrollToHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.SelectAnnotationHandler;
import de.tudarmstadt.ukp.inception.editor.AnnotationEditorExtension;
import de.tudarmstadt.ukp.inception.editor.AnnotationEditorExtensionImplBase;
import de.tudarmstadt.ukp.inception.recommendation.actionbar.RecommenderActionBarPanel;
import de.tudarmstadt.ukp.inception.recommendation.api.RecommendationService;
import de.tudarmstadt.ukp.inception.recommendation.api.event.AjaxRecommendationAcceptedEvent;
import de.tudarmstadt.ukp.inception.recommendation.api.event.AjaxRecommendationRejectedEvent;
import de.tudarmstadt.ukp.inception.recommendation.api.event.PredictionsSwitchedEvent;
import de.tudarmstadt.ukp.inception.recommendation.api.model.AnnotationSuggestion;
import de.tudarmstadt.ukp.inception.recommendation.api.model.Predictions;
import de.tudarmstadt.ukp.inception.recommendation.api.model.RelationSuggestion;
import de.tudarmstadt.ukp.inception.recommendation.api.model.SpanSuggestion;
import de.tudarmstadt.ukp.inception.recommendation.config.RecommenderServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;
import de.tudarmstadt.ukp.inception.rendering.selection.SelectionChangedEvent;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VLazyDetail;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VLazyDetailGroup;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import de.tudarmstadt.ukp.inception.schema.api.feature.FeatureSupportRegistry;

/**
 * This component hooks into the annotation editor in order to:
 * 
 * <ul>
 * <li>Render annotation suggestions into the main editor area;</li>
 * <li>Intercept user actions on the annotation suggestions, in particular accepting or rejecting
 * annotations.</li>
 * </ul>
 * <p>
 * This class is exposed as a Spring Component via
 * {@link RecommenderServiceAutoConfiguration#recommendationEditorExtension}.
 * </p>
 */
public class RecommendationEditorExtension
    extends AnnotationEditorExtensionImplBase
    implements AnnotationEditorExtension
{
    public static final String BEAN_NAME = AnnotationSuggestion.EXTENSION_ID;

    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private final AnnotationSchemaService annotationService;
    private final RecommendationService recommendationService;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final UserDao userService;
    private final FeatureSupportRegistry featureSupportRegistry;

    public RecommendationEditorExtension(AnnotationSchemaService aAnnotationService,
            RecommendationService aRecommendationService,
            ApplicationEventPublisher aApplicationEventPublisher, UserDao aUserRegistry,
            FeatureSupportRegistry aFeatureSupportRegistry)
    {
        annotationService = aAnnotationService;
        recommendationService = aRecommendationService;
        applicationEventPublisher = aApplicationEventPublisher;
        userService = aUserRegistry;
        featureSupportRegistry = aFeatureSupportRegistry;
    }

    @Override
    public String getBeanName()
    {
        return BEAN_NAME;
    }

    @Override
    public void handleAction(DiamContext aContext, AjaxRequestTarget aTarget, VID aVID,
            String aAction)
        throws IOException, AnnotationException
    {
        // only process actions relevant to recommendation
        if (!aVID.getExtensionId().equals(BEAN_NAME)) {
            return;
        }

        var state = aContext.getAnnotatorState();
        var sessionOwner = userService.getSessionOwner();
        var document = state.getDocument();

        // Create annotation
        if (SelectAnnotationHandler.COMMAND.equals(aAction) || AcceptActionResponse.is(aAction)) {
            aContext.getActionHandler().ensureIsEditable();

            var suggestionVid = VID.parse(aVID.getExtensionPayload());
            var maybeSuggestion = recommendationService.getSuggestionByVID(sessionOwner, document,
                    suggestionVid);

            if (maybeSuggestion.isEmpty()) {
                LOG.error("Could not find annotation in [{}] with id [{}]", document,
                        suggestionVid);
                aTarget.getPage().error("Could not find annotation");
                aTarget.addChildren(aTarget.getPage(), IFeedback.class);
                return;
            }

            actionAcceptPrediction(aContext, aTarget, aVID, maybeSuggestion.get().getKey(),
                    maybeSuggestion.get().getValue(), document);
        }
        else if (DoActionResponse.is(aAction) || RejectActionResponse.is(aAction)) {
            aContext.getActionHandler().ensureIsEditable();

            actionRejectRecommendation(aContext, aTarget, aVID);
        }
        else if (ScrollToHandler.COMMAND.equals(aAction)) {
            var suggestionVid = VID.parse(aVID.getExtensionPayload());
            var maybeSuggestion = recommendationService
                    .getSuggestionByVID(sessionOwner, document, suggestionVid).map(Pair::getValue);

            if (maybeSuggestion.map(p -> p instanceof SpanSuggestion).orElse(false)) {
                var suggestion = (SpanSuggestion) maybeSuggestion.get();
                aContext.getActionHandler().actionJump(aTarget, suggestion.getBegin(),
                        suggestion.getEnd());
            }
            if (maybeSuggestion.map(p -> p instanceof RelationSuggestion).orElse(false)) {
                var suggestion = (RelationSuggestion) maybeSuggestion.get();
                var position = suggestion.getPosition();
                aContext.getActionHandler().actionJump(aTarget, position.getSourceBegin(),
                        position.getSourceEnd());
            }
        }
    }

    /**
     * Accept a suggestion.
     * 
     * <ul>
     * <li>Creates a new annotation or updates an existing one with a new feature value.</li>
     * <li>Marks the suggestions as hidden (not visible).</li>
     * <li>Logs the accepting to the learning log.</li>
     * <li>Sends events to the UI and application informing other components about the action.</li>
     * </ul>
     */
    private void actionAcceptPrediction(DiamContext aContext, AjaxRequestTarget aTarget, VID aVID,
            Predictions aPredictions, AnnotationSuggestion aSuggestion, SourceDocument document)
        throws AnnotationException, IOException
    {
        var state = aContext.getAnnotatorState();
        var cas = aContext.getEditorCas();
        var dataOwner = state.getUser().getUsername();
        var sessionOwner = userService.getSessionOwnerName();
        var layer = annotationService.getLayer(aSuggestion.getLayerId());
        var adapter = annotationService.getAdapter(layer);

        var annotation = (Annotation) recommendationService.acceptSuggestion(sessionOwner, document,
                dataOwner, cas, aPredictions, aSuggestion, MAIN_EDITOR);

        aContext.getActionHandler().writeEditorCas(cas);

        state.setSelection(adapter.select(VID.of(annotation), annotation));
        aContext.actionActivateAndLoadSelectionDetails(aTarget);

        // Send a UI event that the suggestion has been accepted
        var page = aTarget.getPage();
        page.send(page, BREADTH, new AjaxRecommendationAcceptedEvent(aTarget, state, aVID));
    }

    /**
     * Reject a suggestion.
     * 
     * <ul>
     * <li>Marks the suggestions as hidden (not visible).</li>
     * <li>Logs the rejection to the learning log.</li>
     * <li>Sends events to the UI and application informing other components about the action.</li>
     * </ul>
     */
    private void actionRejectRecommendation(DiamContext aContext, AjaxRequestTarget aTarget,
            VID aVid)
        throws AnnotationException, IOException
    {
        var state = aContext.getAnnotatorState();
        var sessionOwner = userService.getSessionOwner();
        var document = state.getDocument();
        var suggestionVid = VID.parse(aVid.getExtensionPayload());
        var maybeSuggestion = recommendationService
                .getSuggestionByVID(sessionOwner, document, suggestionVid).map(Pair::getValue);

        if (!maybeSuggestion.isPresent()) {
            LOG.error("Could not find annotation in [{}] with id [{}]", document, suggestionVid);
            aTarget.getPage().error("Could not find annotation");
            aTarget.addChildren(aTarget.getPage(), IFeedback.class);
            return;
        }

        recommendationService.rejectSuggestion(sessionOwner.getUsername(), document,
                state.getUser().getUsername(), maybeSuggestion.get(), MAIN_EDITOR);

        // Send a UI event that the suggestion has been rejected
        var page = aTarget.getPage();
        page.send(page, BREADTH, new AjaxRecommendationRejectedEvent(aTarget, state, aVid));

        // Trigger a re-rendering of the document
        page.send(page, BREADTH, new SelectionChangedEvent(state, aTarget));
    }

    @Override
    public void renderRequested(AjaxRequestTarget aTarget, AnnotatorState aState)
    {
        LOG.trace("renderRequested()");

        // do not show predictions during curation or when viewing others' work
        var sessionOwner = userService.getSessionOwnerName();
        if (aState.getMode() != ANNOTATION) {
            return;
        }

        // We activate new suggestions during rendering. For one, we don't have a push mechanism
        // at the moment. For another, even if we had it, it would be quite annoying to the user
        // if the UI kept updating itself without any the user expecting an update. The user does
        // expect an update when she makes some interaction, so we piggy-back on this expectation.
        var switched = recommendationService.switchPredictions(sessionOwner, aState.getProject());
        LOG.trace("switchPredictions() returned {}", switched);

        if (!switched) {
            return;
        }

        // Notify other UI components on the page about the prediction switch such that they can
        // also update their state to remain in sync with the new predictions
        applicationEventPublisher.publishEvent(
                new PredictionsSwitchedEvent(this, sessionOwner, aState.getDocument()));

        aTarget.appendJavaScript("document.body.classList.remove('"
                + RecommenderActionBarPanel.STATE_PREDICTIONS_AVAILABLE + "')");
    }

    @Override
    @SuppressWarnings("unchecked")
    public <V> V getFeatureValue(SourceDocument aDocument, User aUser, CAS aCas, VID aVid,
            AnnotationFeature aFeature)
    {
        var sessionOwner = userService.getSessionOwner();

        var suggestionVid = VID.parse(aVid.getExtensionPayload());
        var maybeSuggestion = recommendationService.getSuggestionByVID(sessionOwner, aDocument,
                suggestionVid);

        if (maybeSuggestion.isEmpty()
                || !maybeSuggestion.get().getValue().getFeature().equals(aFeature.getName())) {
            return null;
        }

        return (V) featureSupportRegistry.findExtension(aFeature).map(ext -> ext
                .wrapFeatureValue(aFeature, aCas, maybeSuggestion.get().getValue().getLabel()))
                .orElse(null);
    }

    @Override
    public List<VLazyDetailGroup> lookupLazyDetails(DiamContext aContext, SourceDocument aDocument,
            User aDataOwner, CAS aCas, VID aVid, AnnotationLayer aLayer)
    {
        var sessionOwner = userService.getSessionOwner();

        var suggestionVid = VID.parse(aVid.getExtensionPayload());
        var maybeSuggestion = recommendationService.getSuggestionByVID(sessionOwner, aDocument,
                suggestionVid);

        var detailGroups = new ArrayList<VLazyDetailGroup>();
        for (var aFeature : annotationService.listAnnotationFeature(aLayer)) {
            if (aFeature.getLinkMode() == WITH_ROLE) {
                continue;
            }

            if (maybeSuggestion.isEmpty()
                    || !maybeSuggestion.get().getValue().getFeature().equals(aFeature.getName())) {
                continue;
            }

            var predictions = maybeSuggestion.get().getKey();
            var sao = maybeSuggestion.get().getValue();
            var group = predictions
                    .getGroupedPredictions(AnnotationSuggestion.class, aDocument,
                            aFeature.getLayer(), sao.getWindowBegin(), sao.getWindowEnd())
                    .stream() //
                    .filter(g -> g.contains(sao)) //
                    .findFirst();

            if (group.isEmpty()) {
                continue;
            }

            var pref = recommendationService.getPreferences(sessionOwner, aDocument.getProject());
            var label = defaultIfBlank(sao.getLabel(), null);
            var sortedByScore = group.get().bestSuggestionsByFeatureAndLabel(pref,
                    aFeature.getName(), label);

            var value = getFeatureValue(aDocument, sessionOwner, aCas, aVid, aFeature);
            featureSupportRegistry.findExtension(aFeature).orElseThrow()
                    .lookupLazyDetails(aFeature, value).forEach(detailGroups::add);

            for (var ao : sortedByScore) {
                var detailGroup = new VLazyDetailGroup(ao.getRecommenderName());
                detailGroup.addDetail(new VLazyDetail("Feature", aFeature.getUiName()));
                // detailGroup.addDetail(new VLazyDetail("Age", String.valueOf(ao.getAge())));
                if (ao.getScore() > 0.0d) {
                    detailGroup.addDetail(new VLazyDetail("Score", format("%.2f", ao.getScore())));
                }
                if (ao.getScoreExplanation().isPresent()) {
                    detailGroup.addDetail(
                            new VLazyDetail("Score explanation", ao.getScoreExplanation().get()));
                }
                if (ao.getCorrectionExplanation().isPresent()) {
                    detailGroup.addDetail(new VLazyDetail("Correction explanation",
                            ao.getCorrectionExplanation().get()));
                }
                if (pref.isShowAllPredictions() && !ao.isVisible()) {
                    detailGroup.addDetail(new VLazyDetail("Hidden", ao.getReasonForHiding()));
                }
                detailGroups.add(detailGroup);
            }
        }

        return detailGroups;
    }
}
