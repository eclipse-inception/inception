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

import static de.tudarmstadt.ukp.inception.support.uima.Range.rangeClippedToDocument;

import java.io.IOException;

import org.apache.uima.cas.CAS;
import org.apache.uima.cas.text.AnnotationFS;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.feedback.IFeedback;
import org.apache.wicket.request.IRequestParameters;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.inception.annotation.layer.chain.api.ChainAdapter;
import de.tudarmstadt.ukp.inception.annotation.layer.span.api.CreateSpanAnnotationRequest;
import de.tudarmstadt.ukp.inception.annotation.layer.span.api.SpanAdapter;
import de.tudarmstadt.ukp.inception.diam.editor.DiamRequest;
import de.tudarmstadt.ukp.inception.diam.editor.config.DiamAutoConfig;
import de.tudarmstadt.ukp.inception.diam.model.ajax.DefaultAjaxResponse;
import de.tudarmstadt.ukp.inception.diam.model.compact.CompactRangeList;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.selection.Selection;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import de.tudarmstadt.ukp.inception.support.json.JSONUtil;
import de.tudarmstadt.ukp.inception.support.uima.Range;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link DiamAutoConfig#createSpanAnnotationHandler}.
 * </p>
 */
@Order(EditorAjaxRequestHandler.PRIO_ANNOTATION_HANDLER)
public class CreateSpanAnnotationHandler
    extends EditorAjaxRequestHandlerBase
{
    public static final String COMMAND = "spanOpenDialog";

    private final AnnotationSchemaService schemaService;

    public CreateSpanAnnotationHandler(AnnotationSchemaService aSchemaService)
    {
        schemaService = aSchemaService;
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
            var context = aRequest.getContext();
            context.getActionHandler().ensureIsEditable();
            context.activate(aTarget);

            var state = context.getAnnotatorState();
            var layer = state.getDefaultAnnotationLayer();
            if (layer == null) {
                var page = getPage();
                page.info(
                        "Cannot create annotation: this project does not define any span annotation layers.");
                aTarget.addChildren(page, IFeedback.class);
                return new DefaultAjaxResponse(getAction(aRequest));
            }

            var cas = context.getEditorCas();
            var range = getRangeFromRequest(state, aRequest.getRequestParameters(), cas);

            var adapter = schemaService.getAdapter(layer);

            var request = CreateSpanAnnotationRequest.builder() //
                    .withDocument(state.getDocument(), state.getUser().getUsername(), cas) //
                    .withRange(range.getBegin(), range.getEnd()) //
                    .withAnchoringMode(state.getAnchoringMode()) //
                    .build();

            Selection selection;
            AnnotationFS ann;
            if (adapter instanceof SpanAdapter spanAdapter) {
                ann = spanAdapter.handle(request);
                selection = adapter.select(VID.of(ann), ann);
            }
            else if (adapter instanceof ChainAdapter chainAdapter) {
                ann = chainAdapter.handle(request);
                selection = adapter.select(VID.of(ann), ann);
            }
            else {
                throw new AnnotationException("Cannot create span annotation on ["
                        + state.getDefaultAnnotationLayer().getUiName() + "] of type ["
                        + state.getDefaultAnnotationLayer().getType() + "]");
            }

            try (var ctx = adapter.updateFeatureValues(state.getDocument(),
                    state.getUser().getUsername(), ann)) {
                for (var feature : adapter.listFeatures()) {
                    if (feature.isRemember()) {
                        var value = state.getRememberedSpanFeatures().get(feature);
                        ctx.setFeatureValue(feature, value);
                    }
                }
            }

            commitAnnotation(aTarget, context, selection);

            return new DefaultAjaxResponse(getAction(aRequest));
        }
        catch (Exception e) {
            return handleError("Unable to create span annotation", e);
        }
    }

    /**
     * Extract offset information from the current request. These are either offsets of an existing
     * selected annotations or offsets contained in the request for the creation of a new
     * annotation.
     */
    static Range getRangeFromRequest(AnnotatorState aState, IRequestParameters request, CAS aCas)
        throws IOException
    {
        var offsets = request.getParameterValue(PARAM_OFFSETS).toString();

        var offsetLists = JSONUtil.fromJsonString(CompactRangeList.class, offsets);

        var begin = aState.getWindowBeginOffset() + offsetLists.get(0).getBegin();
        var end = aState.getWindowBeginOffset() + offsetLists.get(offsetLists.size() - 1).getEnd();

        return rangeClippedToDocument(aCas, begin, end);
    }
}
