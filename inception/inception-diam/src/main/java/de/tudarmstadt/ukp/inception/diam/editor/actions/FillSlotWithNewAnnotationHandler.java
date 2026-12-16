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

import java.io.IOException;

import org.apache.uima.cas.CAS;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.request.IRequestParameters;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.inception.diam.editor.DiamRequest;
import de.tudarmstadt.ukp.inception.diam.editor.config.DiamAutoConfig;
import de.tudarmstadt.ukp.inception.diam.model.ajax.DefaultAjaxResponse;
import de.tudarmstadt.ukp.inception.diam.model.compact.CompactRange;
import de.tudarmstadt.ukp.inception.diam.model.compact.CompactRangeList;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;
import de.tudarmstadt.ukp.inception.support.json.JSONUtil;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link DiamAutoConfig#fillSlotWithNewAnnotationHandler}.
 * </p>
 */
@Order(EditorAjaxRequestHandler.PRIO_SLOT_FILLER_HANDLER)
public class FillSlotWithNewAnnotationHandler
    extends EditorAjaxRequestHandlerBase
{
    public static final String COMMAND = CreateSpanAnnotationHandler.COMMAND;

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

            actionSpan(context, aTarget, aRequest.getRequestParameters());
            return new DefaultAjaxResponse(getAction(aRequest));
        }
        catch (Exception e) {
            return handleError("Unable to fill slot with new annotation", e);
        }
    }

    @Override
    public boolean accepts(DiamRequest aRequest)
    {
        return super.accepts(aRequest) && aRequest.getContext().getAnnotatorState().isSlotArmed();
    }

    private void actionSpan(DiamContext aContext, AjaxRequestTarget aTarget,
            IRequestParameters aRequestParameters)
        throws IOException, AnnotationException
    {
        // This is the span the user has marked in the browser in order to create a new slot-filler
        // annotation OR the span of an existing annotation which the user has selected.
        var cas = aContext.getEditorCas();
        var range = getRangeFromRequest(aContext, aRequestParameters, cas);

        // When filling a slot, the current selection is *NOT* changed. The Span annotation which
        // owns the slot that is being filled remains selected!
        aContext.getActionHandler().actionFillSlot(aTarget, range.getBegin(), range.getEnd());
    }

    /**
     * Extract offset information from the current request. These are either offsets of an existing
     * selected annotations or offsets contained in the request for the creation of a new
     * annotation.
     */
    private CompactRange getRangeFromRequest(DiamContext aContext, IRequestParameters request,
            CAS aCas)
        throws IOException
    {
        // Create new span annotation - in this case we get the offset information from the
        // request
        var offsets = request.getParameterValue(PARAM_OFFSETS).toString();

        var offsetLists = JSONUtil.getObjectMapper().readValue(offsets, CompactRangeList.class);

        var state = aContext.getAnnotatorState();
        int annotationBegin = state.getWindowBeginOffset() + offsetLists.get(0).getBegin();
        int annotationEnd = state.getWindowBeginOffset()
                + offsetLists.get(offsetLists.size() - 1).getEnd();
        return new CompactRange(annotationBegin, annotationEnd);
    }
}
