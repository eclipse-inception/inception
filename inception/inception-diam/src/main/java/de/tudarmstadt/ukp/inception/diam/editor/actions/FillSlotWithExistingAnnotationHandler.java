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

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.inception.diam.editor.DiamRequest;
import de.tudarmstadt.ukp.inception.diam.editor.config.DiamAutoConfig;
import de.tudarmstadt.ukp.inception.diam.model.ajax.DefaultAjaxResponse;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link DiamAutoConfig#fillSlotWithExistingAnnotationHandler}.
 * </p>
 */
@Order(EditorAjaxRequestHandler.PRIO_SLOT_FILLER_HANDLER)
public class FillSlotWithExistingAnnotationHandler
    extends EditorAjaxRequestHandlerBase
{
    public static final String COMMAND = SelectAnnotationHandler.COMMAND;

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

            var slotFillerId = getVid(aRequest);
            // When filling a slot, the current selection is *NOT* changed. The Span annotation
            // which owns the slot that is being filled remains selected!
            context.getActionHandler().actionFillSlot(aTarget, slotFillerId);

            return new DefaultAjaxResponse(getAction(aRequest));
        }
        catch (Exception e) {
            return handleError("Unable to fill slot with existing annotation", e);
        }
    }

    @Override
    public boolean accepts(DiamRequest aRequest)
    {
        return super.accepts(aRequest) && aRequest.getContext().getAnnotatorState().isSlotArmed()
                && getVid(aRequest.getRequest()).isSet();
    }
}
