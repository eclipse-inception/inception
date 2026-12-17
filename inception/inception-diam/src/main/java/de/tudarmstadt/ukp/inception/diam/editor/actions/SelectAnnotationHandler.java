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

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.inception.diam.editor.DiamRequest;
import de.tudarmstadt.ukp.inception.diam.editor.config.DiamAutoConfig;
import de.tudarmstadt.ukp.inception.diam.model.ajax.DefaultAjaxResponse;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;

/**
 * <p>
 * This class is exposed as a Spring Component via {@link DiamAutoConfig#selectAnnotationHandler}.
 * </p>
 */
@Order(EditorAjaxRequestHandler.PRIO_ANNOTATION_HANDLER)
public class SelectAnnotationHandler
    extends EditorAjaxRequestHandlerBase
{
    public static final String COMMAND = "selectAnnotation";

    private final AnnotationSchemaService schemaService;

    public SelectAnnotationHandler(AnnotationSchemaService aSchemaService)
    {
        schemaService = aSchemaService;
    }

    @Override
    public String getCommand()
    {
        return COMMAND;
    }

    @Override
    public boolean accepts(DiamRequest aRequest)
    {
        return super.accepts(aRequest) && !aRequest.getContext().getAnnotatorState().isSlotArmed();
    }

    @Override
    public DefaultAjaxResponse handle(DiamRequest aRequest, AjaxRequestTarget aTarget)
    {
        try {
            var context = aRequest.getContext();

            var requestParameters = aRequest.getRequestParameters();

            var vid = VID.parseOptional(
                    requestParameters.getParameterValue(PARAM_ID).toOptionalString());

            if (vid.isNotSet() || vid.isSynthetic()) {
                return new DefaultAjaxResponse(getAction(aRequest));
            }

            var cas = context.getEditorCas();
            var state = context.getAnnotatorState();

            var fs = selectAnnotationByAddr(cas, vid.getId());

            var adapter = schemaService.findAdapter(state.getProject(), fs);
            state.setSelection(adapter.select(vid, fs));

            context.activate(aTarget);

            if (requestParameters.getParameterValue(PARAM_SCROLL_TO).toBoolean(false)) {
                context.getActionHandler().actionSelectAndJump(aTarget,
                        state.getSelection().getAnnotation());
            }
            else {
                context.getActionHandler().actionLoadSelectedAnnotationDetails(aTarget);
            }

            return new DefaultAjaxResponse(getAction(aRequest));
        }
        catch (Exception e) {
            return handleError("Unable to select annotation", e);
        }
    }
}
