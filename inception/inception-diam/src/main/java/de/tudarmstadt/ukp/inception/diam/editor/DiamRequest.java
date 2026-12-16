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
package de.tudarmstadt.ukp.inception.diam.editor;

import org.apache.wicket.request.IRequestParameters;
import org.apache.wicket.request.Request;

import de.tudarmstadt.ukp.inception.editor.ContextMenuLookup;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;

/**
 * The dispatch context for a DIAM AJAX request: the {@link Request} together with the
 * {@link DiamContext} and the {@link ContextMenuLookup} of the editor that received it.
 */
public class DiamRequest
{
    private final DiamContext context;
    private final ContextMenuLookup contextMenuLookup;
    private final Request request;

    public DiamRequest(DiamContext aContext, ContextMenuLookup aContextMenuLookup, Request aRequest)
    {
        context = aContext;
        contextMenuLookup = aContextMenuLookup;
        request = aRequest;
    }

    public DiamContext getContext()
    {
        return context;
    }

    public ContextMenuLookup getContextMenuLookup()
    {
        return contextMenuLookup;
    }

    public Request getRequest()
    {
        return request;
    }

    public IRequestParameters getRequestParameters()
    {
        return request.getRequestParameters();
    }
}
