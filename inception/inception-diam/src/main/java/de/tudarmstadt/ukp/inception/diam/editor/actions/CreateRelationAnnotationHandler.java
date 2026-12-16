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
package de.tudarmstadt.ukp.inception.diam.editor.actions;

import static de.tudarmstadt.ukp.inception.support.uima.ICasUtil.selectAnnotationByAddr;
import static java.util.Arrays.asList;

import java.io.IOException;
import java.util.List;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.feedback.IFeedback;
import org.apache.wicket.request.IRequestParameters;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.exception.IllegalPlacementException;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.exception.NotEditableException;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationLayer;
import de.tudarmstadt.ukp.dkpro.core.api.segmentation.type.Sentence;
import de.tudarmstadt.ukp.dkpro.core.api.segmentation.type.Token;
import de.tudarmstadt.ukp.inception.annotation.layer.chain.api.ChainAdapter;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.api.CreateRelationAnnotationRequest;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.api.RelationAdapter;
import de.tudarmstadt.ukp.inception.diam.editor.DiamRequest;
import de.tudarmstadt.ukp.inception.diam.editor.config.DiamAutoConfig;
import de.tudarmstadt.ukp.inception.diam.model.ajax.DefaultAjaxResponse;
import de.tudarmstadt.ukp.inception.editor.ContextMenuLookup;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import de.tudarmstadt.ukp.inception.schema.api.config.AnnotationSchemaProperties;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaMenuItem;
import de.tudarmstadt.ukp.inception.support.lambda.MenuCategoryHeader;
import de.tudarmstadt.ukp.inception.support.spring.ApplicationContextProvider;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link DiamAutoConfig#createRelationAnnotationHandler}.
 * </p>
 */
@Order(EditorAjaxRequestHandler.PRIO_ANNOTATION_HANDLER)
public class CreateRelationAnnotationHandler
    extends EditorAjaxRequestHandlerBase
{
    private static final List<String> SEGMENTATION_TYPES = asList(Sentence._TypeName,
            Token._TypeName);

    public static final String COMMAND = "arcOpenDialog";

    private final AnnotationSchemaService schemaService;
    private final AnnotationSchemaProperties schemaProperties;

    public CreateRelationAnnotationHandler(AnnotationSchemaService aSchemaService,
            AnnotationSchemaProperties aSchemaProperties)
    {
        schemaService = aSchemaService;
        schemaProperties = aSchemaProperties;
    }

    @Override
    public String getCommand()
    {
        return COMMAND;
    }

    @Override
    public DefaultAjaxResponse handle(DiamRequest aRequest, AjaxRequestTarget aTarget)
    {
        try {
            actionArc(aRequest, aTarget, aRequest.getRequestParameters());
            return new DefaultAjaxResponse(getAction(aRequest));
        }
        catch (Exception e) {
            return handleError("Unable to create relation annotation", e);
        }
    }

    private void actionArc(DiamRequest aRequest, AjaxRequestTarget aTarget,
            IRequestParameters aParams)
        throws IOException, AnnotationException
    {
        var originSpan = VID.parse(aParams.getParameterValue(PARAM_ORIGIN_SPAN_ID).toString());
        var targetSpan = VID.parse(aParams.getParameterValue(PARAM_TARGET_SPAN_ID).toString());

        var cm = aRequest.getContextMenuLookup().getContextMenu();
        var clientX = cm.getClientX().getAsInt();
        var clientY = cm.getClientY().getAsInt();

        actionArc(aRequest.getContext(), aRequest.getContextMenuLookup(), aTarget, originSpan,
                targetSpan, clientX, clientY);
    }

    public void actionArc(DiamContext aContext, ContextMenuLookup aBehavior,
            AjaxRequestTarget aTarget, VID originSpan, VID targetSpan, int aClientX, int aClientY)
        throws NotEditableException, IOException, AnnotationException, IllegalPlacementException
    {
        aContext.getActionHandler().ensureIsEditable();
        aContext.activate(aTarget);

        if (originSpan.isSynthetic() || targetSpan.isSynthetic()) {
            var page = getPage();
            page.error("Relations cannot be created from/to synthetic annotations");
            aTarget.addChildren(page, IFeedback.class);
            return;
        }

        var cas = aContext.getEditorCas();
        var originFs = selectAnnotationByAddr(cas, originSpan.getId());
        var originLayer = schemaService.findLayer(aContext.getProject(), originFs);
        var originAdapter = schemaService.getAdapter(originLayer);

        if (originAdapter instanceof ChainAdapter chainAdapter) {
            createChainLink(aContext, chainAdapter, aTarget, originSpan, targetSpan);
        }
        else {
            createRelationAnnotation(aContext, aBehavior, aTarget, originLayer, originSpan,
                    targetSpan, aClientX, aClientY);
        }
    }

    private void createChainLink(DiamContext aContext, ChainAdapter chainAdapter,
            AjaxRequestTarget aTarget, VID aOriginSpan, VID aTargetSpan)
        throws IOException, AnnotationException
    {
        var cas = aContext.getEditorCas();
        var originFs = selectAnnotationByAddr(cas, aOriginSpan.getId());
        var targetFs = selectAnnotationByAddr(cas, aTargetSpan.getId());

        if (!originFs.getType().equals(targetFs.getType())) {
            throw new IllegalPlacementException(
                    "Cannot create links between chain elements on different layers");
        }

        var state = aContext.getViewState();
        var request = new CreateRelationAnnotationRequest(state.getDocument(),
                state.getUser().getUsername(), cas, originFs, targetFs);

        var ann = chainAdapter.handle(request);
        var selection = chainAdapter.selectLink(ann);

        try (var ctx = chainAdapter.updateFeatureValues(state.getDocument(),
                state.getUser().getUsername(), ann)) {
            for (var feature : chainAdapter.listFeatures()) {
                if (feature.isRemember()) {
                    var value = aContext.getAnnotatorState().getRememberedArcFeatures()
                            .get(feature);
                    ctx.setFeatureValue(feature, value);
                }
            }
        }

        commitAnnotation(aTarget, aContext, selection);

    }

    private void createRelationAnnotation(DiamContext aContext, ContextMenuLookup aBehavior,
            AjaxRequestTarget aTarget, AnnotationLayer originLayer, VID aOriginSpan,
            VID aTargetSpan, int aClientX, int aClientY)
        throws AnnotationException, IllegalPlacementException, IOException
    {
        var candidateLayers = schemaService.getRelationLayersFor(originLayer);
        if (candidateLayers.isEmpty()) {
            throw new IllegalPlacementException(
                    "There are no relation layers that can be created between these endpoints");
        }

        if (candidateLayers.size() == 1) {
            var relationLayer = candidateLayers.get(0);
            createRelationAnnotation(aContext, aTarget, relationLayer, aOriginSpan, aTargetSpan);
            return;
        }

        var cm = aBehavior.getContextMenu();
        var items = cm.getItemList();
        items.clear();

        items.add(new MenuCategoryHeader("Select layer..."));
        for (var layer : candidateLayers) {
            items.add(new LambdaMenuItem(layer.getUiName(), $ -> {
                // The handler is a Spring bean and thus not serializable, so we re-resolve it
                // here where the AJAX callback needs to be serializable. The context, on the
                // other hand, is held by the (serializable) DiamAjaxBehavior and can be carried
                // across the serialization boundary, so we keep serving the editor that opened
                // the menu instead of re-deriving the main editor's page.
                var handler = ApplicationContextProvider.getApplicationContext()
                        .getBean(CreateRelationAnnotationHandler.class);
                aContext.getActionHandler().ensureIsEditable();
                handler.createRelationAnnotation(aContext, $, layer, aOriginSpan, aTargetSpan);
            }));
        }

        cm.onOpen(aTarget, aClientX, aClientY);
    }

    private void createRelationAnnotation(DiamContext aContext, AjaxRequestTarget aTarget,
            AnnotationLayer relationLayer, VID origin, VID target)
        throws AnnotationException, IOException
    {
        var state = aContext.getAnnotatorState();

        var cas = aContext.getEditorCas();
        var originFs = selectAnnotationByAddr(cas, origin.getId());
        var targetFs = selectAnnotationByAddr(cas, target.getId());

        if (SEGMENTATION_TYPES.contains(originFs.getType().getName())
                || SEGMENTATION_TYPES.contains(targetFs.getType().getName())) {
            throw new IllegalPlacementException("Cannot create relations on segmentation units.");
        }

        if (!schemaProperties.isCrossLayerRelationsEnabled()
                && !originFs.getType().equals(targetFs.getType())) {
            throw new IllegalPlacementException(
                    "Cannot create relation between spans on different layers");
        }

        var request = new CreateRelationAnnotationRequest(state.getDocument(),
                state.getUser().getUsername(), cas, originFs, targetFs);
        var relationAdapter = (RelationAdapter) schemaService.getAdapter(relationLayer);
        var ann = relationAdapter.handle(request);
        var selection = relationAdapter.select(VID.of(ann), ann);

        try (var ctx = relationAdapter.updateFeatureValues(state.getDocument(),
                state.getUser().getUsername(), ann)) {
            for (var feature : relationAdapter.listFeatures()) {
                if (feature.isRemember()) {
                    var value = state.getRememberedArcFeatures().get(feature);
                    ctx.setFeatureValue(feature, value);
                }
            }
        }

        aContext.activate(aTarget);

        commitAnnotation(aTarget, aContext, selection);
    }
}
