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
import de.tudarmstadt.ukp.inception.editor.AnnotationEditorExtensionRegistry;

/**
 * <p>
 * This class is exposed as a Spring Component via {@link DiamAutoConfig#extensionActionHandler}.
 * </p>
 */
@Order(EditorAjaxRequestHandler.PRIO_EXTENSION_HANDLER)
public class ExtensionActionHandler
    extends EditorAjaxRequestHandlerBase
{
    public static final String COMMAND = "doAction";

    private final AnnotationEditorExtensionRegistry extensionRegistry;

    public ExtensionActionHandler(AnnotationEditorExtensionRegistry aExtensionRegistry)
    {
        extensionRegistry = aExtensionRegistry;
    }

    @Override
    public String getCommand()
    {
        return COMMAND;
    }

    @Override
    public boolean accepts(DiamRequest aRequest)
    {
        return getVid(aRequest.getRequest()).isSynthetic();
    }

    @Override
    public DefaultAjaxResponse handle(DiamRequest aRequest, AjaxRequestTarget aTarget)
    {
        try {
            var context = aRequest.getContext();
            context.getActionHandler().ensureIsEditable();
            context.activate(aTarget);

            var action = getAction(aRequest);
            var paramId = getVid(aRequest);

            extensionRegistry.fireAction(context, aTarget, paramId, action);

            return new DefaultAjaxResponse(action);
        }
        catch (Exception e) {
            return handleError("Unable to perform action", e);
        }
    }
}
