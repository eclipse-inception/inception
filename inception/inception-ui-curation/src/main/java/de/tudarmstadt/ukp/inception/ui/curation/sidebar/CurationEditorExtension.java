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
package de.tudarmstadt.ukp.inception.ui.curation.sidebar;

import static de.tudarmstadt.ukp.clarin.webanno.curation.casdiff.CasDiff.doDiff;
import static de.tudarmstadt.ukp.clarin.webanno.model.MultiValueMode.NONE;
import static de.tudarmstadt.ukp.inception.support.uima.ICasUtil.selectAnnotationByAddr;
import static de.tudarmstadt.ukp.inception.support.uima.ICasUtil.selectFsByAddr;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.util.Arrays.asList;
import static java.util.Collections.emptyList;
import static java.util.stream.Collectors.joining;
import static org.apache.commons.lang3.StringUtils.isNotBlank;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Map;

import org.apache.uima.cas.CAS;
import org.apache.uima.cas.FeatureStructure;
import org.apache.uima.cas.text.AnnotationFS;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.exception.NotEditableException;
import de.tudarmstadt.ukp.clarin.webanno.curation.casdiff.CasDiff;
import de.tudarmstadt.ukp.clarin.webanno.curation.casdiff.Configuration;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationLayer;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.annotation.layer.document.api.DocumentMetadataLayerSupport;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.api.RelationAdapter;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.api.RelationLayerSupport;
import de.tudarmstadt.ukp.inception.annotation.layer.span.api.SpanLayerSupport;
import de.tudarmstadt.ukp.inception.curation.api.CurationSessionService;
import de.tudarmstadt.ukp.inception.curation.api.CurationVID;
import de.tudarmstadt.ukp.inception.curation.api.DiffAdapterRegistry;
import de.tudarmstadt.ukp.inception.curation.merge.CasMerge;
import de.tudarmstadt.ukp.inception.diam.editor.actions.ScrollToHandler;
import de.tudarmstadt.ukp.inception.diam.editor.actions.SelectAnnotationHandler;
import de.tudarmstadt.ukp.inception.diam.editor.lazydetails.LazyDetailsLookupService;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.editor.AnnotationEditorExtensionImplBase;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationActionHandler;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;
import de.tudarmstadt.ukp.inception.rendering.selection.Selection;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VLazyDetail;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VLazyDetailGroup;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import de.tudarmstadt.ukp.inception.schema.api.feature.FeatureSupportRegistry;
import de.tudarmstadt.ukp.inception.ui.curation.sidebar.config.CurationSidebarAutoConfiguration;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link CurationSidebarAutoConfiguration#curationEditorExtension}.
 * </p>
 */
public class CurationEditorExtension
    extends AnnotationEditorExtensionImplBase
{
    public static final String EXTENSION_ID = "cur";

    private final static Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private final AnnotationSchemaService annotationService;
    private final DocumentService documentService;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final UserDao userRepository;
    private final CurationSessionService curationSessionService;
    private final CurationSidebarService curationSidebarService;
    private final FeatureSupportRegistry featureSupportRegistry;
    private final LazyDetailsLookupService detailsLookupService;
    private final DiffAdapterRegistry diffAdapterRegistry;

    public CurationEditorExtension(AnnotationSchemaService aAnnotationService,
            DocumentService aDocumentService, ApplicationEventPublisher aApplicationEventPublisher,
            UserDao aUserRepository, CurationSessionService aCurationSessionService,
            CurationSidebarService aCurationSidebarService,
            FeatureSupportRegistry aFeatureSupportRegistry,
            LazyDetailsLookupService aDetailsLookupService,
            DiffAdapterRegistry aDiffAdapterRegistry)
    {
        annotationService = aAnnotationService;
        documentService = aDocumentService;
        applicationEventPublisher = aApplicationEventPublisher;
        userRepository = aUserRepository;
        curationSessionService = aCurationSessionService;
        curationSidebarService = aCurationSidebarService;
        featureSupportRegistry = aFeatureSupportRegistry;
        detailsLookupService = aDetailsLookupService;
        diffAdapterRegistry = aDiffAdapterRegistry;
    }

    @Override
    public String getBeanName()
    {
        return EXTENSION_ID;
    }

    @Override
    public void handleAction(DiamContext aContext, AjaxRequestTarget aTarget, VID aParamId,
            String aAction)
        throws AnnotationException, IOException
    {
        // only process actions relevant to curation
        if (!aParamId.getExtensionId().equals(EXTENSION_ID)) {
            return;
        }

        var curationVid = CurationVID.parse(aParamId.getExtensionPayload());
        if (curationVid == null) {
            return;
        }

        var state = aContext.getAnnotatorState();

        // The VID comes from the client, which could aim a curation action at another annotator's
        // CAS on a page that is not a curation page. The curation extension is only enabled in the
        // server-side editor state on the curation page, so refuse the action otherwise.
        if (!state.isExtensionEnabled(EXTENSION_ID)) {
            return;
        }

        var doc = state.getDocument();
        var srcUser = curationVid.getUsername();

        if (!documentService.existsAnnotationDocument(doc, AnnotationSet.forUser(srcUser))) {
            LOG.error("Source CAS of [{}] for curation not found", srcUser);
            return;
        }

        if (SelectAnnotationHandler.COMMAND.equals(aAction)) {
            actionCurationSuggestionSelected(aContext, aTarget, aAction, curationVid);
        }
        else if (ScrollToHandler.COMMAND.equals(aAction)) {
            actionJumpTo(aContext.getActionHandler(), state, aTarget, curationVid, doc, srcUser);
        }
    }

    private void actionJumpTo(AnnotationActionHandler aActionHandler, AnnotatorState aState,
            AjaxRequestTarget aTarget, CurationVID curationVid, SourceDocument doc, String srcUser)
        throws IOException, AnnotationException
    {
        // get user CAS and annotation (to be merged into curator's)
        var vid = VID.parse(curationVid.getExtensionPayload());

        var srcCas = documentService.readAnnotationCas(doc, AnnotationSet.forUser(srcUser));
        var sourceAnnotation = selectAnnotationByAddr(srcCas, vid.getId());

        var layer = annotationService.findLayer(aState.getProject(), sourceAnnotation);

        if (RelationLayerSupport.TYPE.equals(layer.getType())
                && annotationService.getAdapter(layer) instanceof RelationAdapter relationAdapter) {
            var source = relationAdapter.getSourceAnnotation(sourceAnnotation);
            var target = relationAdapter.getTargetAnnotation(sourceAnnotation);

            if (source != null && target != null) {
                aActionHandler.actionJump(aTarget, min(source.getBegin(), target.getBegin()),
                        max(source.getEnd(), target.getEnd()));
                return;
            }
        }

        aActionHandler.actionJump(aTarget, sourceAnnotation.getBegin(), sourceAnnotation.getEnd());
    }

    private void actionCurationSuggestionSelected(DiamContext aContext, AjaxRequestTarget aTarget,
            String aAction, CurationVID curationVid)
        throws NotEditableException, IOException, AnnotationException
    {
        var state = aContext.getAnnotatorState();

        if (curationSidebarService.isCurationFinished(state)) {
            throw new NotEditableException("Curation is already finished. You can put it back "
                    + "into progress via the monitoring page.");
        }

        aContext.getActionHandler().ensureIsEditable();

        mergeAnnotation(aAction, aContext.getActionHandler(), state, aTarget,
                aContext.getEditorCas(), curationVid);
    }

    @Override
    public <V> V getFeatureValue(SourceDocument aDocument, User aUser, CAS aCas, VID aVid,
            AnnotationFeature aFeature)
        throws IOException
    {
        // only process actions relevant to curation
        if (!aVid.getExtensionId().equals(EXTENSION_ID)) {
            return null;
        }

        var curationVid = CurationVID.parse(aVid.getExtensionPayload());
        if (curationVid == null) {
            return null;
        }

        var srcSet = AnnotationSet.forUser(curationVid.getUsername());

        if (!documentService.existsAnnotationDocument(aDocument, srcSet)) {
            LOG.error("Source CAS of [{}] for curation not found", srcSet);
            return null;
        }

        var vid = VID.parse(curationVid.getExtensionPayload());
        var cas = documentService.readAnnotationCas(aDocument, srcSet);
        var fs = selectFsByAddr(cas, vid.getId());
        var ext = featureSupportRegistry.findExtension(aFeature).orElseThrow();
        return ext.getFeatureValue(aFeature, fs);
    }

    /**
     * Save annotation identified by aVID from user CAS to given curator's CAS
     */
    private void mergeAnnotation(String aAction, AnnotationActionHandler aActionHandler,
            AnnotatorState aState, AjaxRequestTarget aTarget, CAS aTargetCas,
            CurationVID aCurationVid)
        throws IOException, AnnotationException
    {

        var doc = aState.getDocument();
        var srcDataOwner = aCurationVid.getUsername();
        var tgtDataOwner = aState.getUser().getUsername();

        var vid = VID.parse(aCurationVid.getExtensionPayload());

        var srcCas = documentService.readAnnotationCas(doc, AnnotationSet.forUser(srcDataOwner));
        var sourceAnnotation = selectAnnotationByAddr(srcCas, vid.getId());
        var layer = annotationService.findLayer(aState.getProject(), sourceAnnotation);

        if (vid.isSlotSet()) {
            mergeSlot(aState, aTargetCas, vid, tgtDataOwner, sourceAnnotation, layer);
        }
        else if (RelationLayerSupport.TYPE.equals(layer.getType())) {
            mergeRelation(aState, aTargetCas, vid, tgtDataOwner, sourceAnnotation, layer);
        }
        else if (SpanLayerSupport.TYPE.equals(layer.getType())) {
            mergeSpan(aState, aTargetCas, vid, tgtDataOwner, sourceAnnotation, layer);
        }

        aActionHandler.actionLoadSelectedAnnotationDetails(aTarget);
        aActionHandler.writeEditorCas();
    }

    private void mergeSlot(AnnotatorState aState, CAS aTargetCas, VID aVid, String aTargetDataOwner,
            AnnotationFS sourceAnnotation, AnnotationLayer layer)
        throws AnnotationException
    {
        var doc = aState.getDocument();
        var casMerge = new CasMerge(annotationService, applicationEventPublisher);

        var adapter = annotationService.getAdapter(layer);
        var feature = adapter.listFeatures().stream().sequential().skip(aVid.getAttribute())
                .findFirst().get();

        var mergeResult = casMerge.mergeSlotFeature(doc, aTargetDataOwner, layer, aTargetCas,
                sourceAnnotation, feature.getName(), aVid.getSlot());

        // open created/updates FS in annotation detail editor panel
        var mergedAnno = selectAnnotationByAddr(aTargetCas, mergeResult.targetAddress());
        aState.setSelection(Selection.span(mergedAnno));
    }

    private void mergeRelation(AnnotatorState aState, CAS aTargetCas, VID aVid,
            String aTargetDataOwner, AnnotationFS sourceAnnotation, AnnotationLayer layer)
        throws AnnotationException
    {
        var doc = aState.getDocument();
        var casMerge = new CasMerge(annotationService, applicationEventPublisher);
        var mergeResult = casMerge.mergeRelationAnnotation(doc, aTargetDataOwner, layer, aTargetCas,
                sourceAnnotation);

        // open created/updates FS in annotation detail editor panel
        var mergedAnno = selectAnnotationByAddr(aTargetCas, mergeResult.targetAddress());
        aState.setSelection(Selection.arc(mergedAnno));
    }

    private void mergeSpan(AnnotatorState aState, CAS aTargetCas, VID aVid, String aTargetDataOwner,
            AnnotationFS sourceAnnotation, AnnotationLayer layer)
        throws AnnotationException
    {
        var doc = aState.getDocument();
        var casMerge = new CasMerge(annotationService, applicationEventPublisher);
        var mergeResult = casMerge.mergeSpanAnnotation(doc, aTargetDataOwner, layer, aTargetCas,
                sourceAnnotation);

        // open created/updates FS in annotation detail editor panel
        var mergedAnno = selectAnnotationByAddr(aTargetCas, mergeResult.targetAddress());
        aState.setSelection(Selection.span(mergedAnno));
    }

    @Override
    public List<VLazyDetailGroup> lookupLazyDetails(DiamContext aContext, SourceDocument aDocument,
            User aDataOwner, CAS aCas, VID aVid, AnnotationLayer aLayer)
    {
        // The VID comes from the client and names the annotator whose annotations are looked up.
        // Only the curation page enables the curation extension in the server-side editor state, so
        // refuse the lookup elsewhere.
        if (!aContext.getAnnotatorState().isExtensionEnabled(EXTENSION_ID)) {
            return emptyList();
        }

        var detailGroups = new ArrayList<VLazyDetailGroup>();

        try {
            var curationVid = CurationVID.parse(aVid.getExtensionPayload());
            var vid = VID.parse(curationVid.getExtensionPayload());
            var srcUser = curationVid.getUsername();
            var srcCas = documentService.readAnnotationCas(aDocument,
                    AnnotationSet.forUser(srcUser));
            var features = annotationService.listEnabledFeatures(aLayer).stream() //
                    .filter(f -> f.isIncludeInHover()) //
                    .filter(f -> NONE == f.getMultiValueMode()) //
                    .toList();
            // The curatable features need to be all the same across the users for the position
            var curatableFeatures = features.stream() //
                    .filter(f -> f.isCuratable()) //
                    .toList();
            // The non-curatable features (e.g. comments) may differ, so we need to collect them
            var nonCuratableFeatures = features.stream() //
                    .filter(f -> !f.isCuratable()) //
                    .toList();

            // This is where we get the "show on hover" stuff... The renderer must see the same
            // (full) feature set that was used to render the annotation. Otherwise slot/link
            // features - which are excluded from the curatable subset because they are multi-valued
            // - cannot be resolved: the positional feature index stored in the VID is relative to
            // the full feature list, so resolving it against a filtered subset fails. The curatable
            // subset is only relevant for the curation-specific feature comparison below.
            detailsLookupService
                    .lookupLayerLevelDetails(vid, srcCas, aLayer,
                            () -> annotationService.listSupportedFeatures(aLayer))
                    .forEach(detailGroups::add);

            for (var feature : curatableFeatures) {
                detailsLookupService.lookupFeatureLevelDetails(vid, srcCas, feature)
                        .forEach(detailGroups::add);
            }

            lookupFeaturesAcrossAnnotators(aDocument, aDataOwner, aCas, aLayer, vid, srcUser,
                    srcCas, nonCuratableFeatures).forEach(detailGroups::add);
        }
        catch (IOException e) {
            LOG.error("Unable to load lazy details", e);
            var detailGroup = new VLazyDetailGroup();
            detailGroup.addDetail(new VLazyDetail("Error", "Unable to load annotator details"));
            detailGroups.add(detailGroup);
        }

        return detailGroups;
    }

    private List<VLazyDetailGroup> lookupFeaturesAcrossAnnotators(SourceDocument aDocument,
            User aDataOwner, CAS aCas, AnnotationLayer aLayer, VID vid, String aSrcUser,
            CAS aSrcCas, List<AnnotationFeature> aNonCuratableFeatures)
    {
        var casses = new LinkedHashMap<String, CAS>();
        var srcFs = selectFsByAddr(aSrcCas, vid.getId());
        var maybeConfiguration = findConfiguration(aDocument, aDataOwner, aCas, aLayer, aSrcUser,
                srcFs, casses);
        if (maybeConfiguration.isEmpty()) {
            return emptyList();
        }
        var configuration = maybeConfiguration.get();

        var detailGroups = new ArrayList<VLazyDetailGroup>();

        var annotatorsGroup = new VLazyDetailGroup();
        annotatorsGroup.addDetail(new VLazyDetail("Annotators", configuration.getCasGroupIds()
                .stream().filter(a -> !aDataOwner.getUsername().equals(a)).collect(joining(", "))));
        detailGroups.add(annotatorsGroup);

        for (var user : configuration.getCasGroupIds()) {
            var group = new VLazyDetailGroup(user);
            var fs = configuration.getFs(user, casses);
            for (var f : aNonCuratableFeatures) {
                featureSupportRegistry.findExtension(f).ifPresent(support -> {
                    var label = support.renderFeatureValue(f, fs);
                    if (isNotBlank(label)) {
                        group.addDetail(new VLazyDetail(f.getUiName(), label));
                    }
                });
            }
            if (!group.getDetails().isEmpty()) {
                detailGroups.add(group);
            }
        }

        return detailGroups;
    }

    /**
     * Lists the annotators who made the annotation a curation suggestion stands for - the
     * suggestion shows the annotation of one of them (the representative), but all of them agree on
     * it at that position.
     *
     * @param aDocument
     *            the document being curated
     * @param aDataOwner
     *            the curator (the data owner of the curation editor)
     * @param aCas
     *            the curation CAS
     * @param aSuggestionVid
     *            the VID of the curation suggestion as rendered in the curation editor
     * @return the usernames of the annotators, the representative first. The curator is not
     *         included. Just the representative if the group cannot be determined.
     * @throws IOException
     *             if a CAS cannot be read
     */
    public List<String> listSuggestionAnnotators(SourceDocument aDocument, User aDataOwner,
            CAS aCas, VID aSuggestionVid)
        throws IOException
    {
        var curationVid = CurationVID.parse(aSuggestionVid.getExtensionPayload());
        var vid = VID.parse(curationVid.getExtensionPayload());
        var srcUser = curationVid.getUsername();
        var srcCas = documentService.readAnnotationCas(aDocument, AnnotationSet.forUser(srcUser));
        var srcFs = selectFsByAddr(srcCas, vid.getId());
        var layer = annotationService.findLayer(aDocument.getProject(), srcFs);

        var annotators = new ArrayList<String>();
        annotators.add(srcUser);
        findConfiguration(aDocument, aDataOwner, aCas, layer, srcUser, srcFs, new LinkedHashMap<>()) //
                .ifPresent(cfg -> cfg.getCasGroupIds().stream() //
                        .filter(user -> !user.equals(srcUser)) //
                        .filter(user -> !user.equals(aDataOwner.getUsername())) //
                        .sorted() //
                        .forEach(annotators::add));
        return annotators;
    }

    /**
     * Finds the diff configuration the given annotation of the source user belongs to, considering
     * the curator and all data owners ready for curation.
     *
     * @param aCasses
     *            receives the CASes the diff was computed over
     */
    private Optional<Configuration> findConfiguration(SourceDocument aDocument, User aDataOwner,
            CAS aCas, AnnotationLayer aLayer, String aSrcUser, FeatureStructure aSrcFs,
            Map<String, CAS> aCasses)
    {
        var sessionOwner = userRepository.getCurrentUsername();
        var selectedDataOwners = curationSessionService.listDataOwnersReadyForCuration(sessionOwner,
                aDocument.getProject(), aDocument);

        if (selectedDataOwners.isEmpty()) {
            return Optional.empty();
        }

        // The editable target CAS goes first, then the read-only CASes of the other data owners.
        aCasses.put(aDataOwner.getUsername(), aCas);
        documentService.readAllAnnotationCases(aDocument, selectedDataOwners)
                .forEach(aCasses::putIfAbsent);

        var casDiff = createDiff(aCasses, aLayer, aSrcFs);
        return casDiff.toResult().findConfiguration(aSrcUser, aSrcFs);
    }

    private CasDiff createDiff(Map<String, CAS> aCasses, AnnotationLayer aLayer,
            FeatureStructure aSourceFs)
    {
        if (DocumentMetadataLayerSupport.TYPE.equals(aLayer.getType())) {
            var end = aCasses.values().stream() //
                    .findFirst() //
                    .map(cas -> cas.getDocumentAnnotation().getEnd()) //
                    .orElse(0);
            return createDiff(aCasses, aLayer, 0, end);
        }

        var srcAnnotation = (AnnotationFS) aSourceFs;
        return createDiff(aCasses, aLayer, srcAnnotation.getBegin(), srcAnnotation.getEnd());
    }

    private CasDiff createDiff(Map<String, CAS> aCasses, AnnotationLayer aLayer, int aBegin,
            int aEnd)
    {
        var adapters = diffAdapterRegistry.getDiffAdapters(asList(aLayer));
        return doDiff(adapters, aCasses, aBegin, aEnd);
    }
}
