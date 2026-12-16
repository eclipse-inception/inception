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

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;

import de.tudarmstadt.ukp.inception.diam.editor.DiamRequest;
import de.tudarmstadt.ukp.inception.diam.editor.config.DiamAutoConfig;
import de.tudarmstadt.ukp.inception.support.extensionpoint.ExtensionPoint_ImplBase;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link DiamAutoConfig#editorAjaxRequestHandlerExtensionPoint}.
 * </p>
 */
public class EditorAjaxRequestHandlerExtensionPointImpl
    extends ExtensionPoint_ImplBase<DiamRequest, EditorAjaxRequestHandler>
    implements EditorAjaxRequestHandlerExtensionPoint
{
    public EditorAjaxRequestHandlerExtensionPointImpl(
            @Lazy @Autowired(required = false) List<EditorAjaxRequestHandler> aExtensions)
    {
        super(aExtensions);
    }

    @Override
    public Optional<EditorAjaxRequestHandler> getHandler(DiamRequest aRequest)
    {
        return getExtensions().stream() //
                .filter(handler -> handler.accepts(aRequest)) //
                .findFirst();
    }

    @Override
    protected boolean enforceUniqueIds()
    {
        // Multiple handlers intentionally share a command id (e.g. SelectAnnotationHandler and
        // FillSlotWithExistingAnnotationHandler both register as "selectAnnotation"); accepts()
        // + @Order discriminate between them at dispatch time.
        return false;
    }

    @Override
    public List<EditorAjaxRequestHandler> getExtensions(DiamRequest aContext)
    {
        // EditorAjaxRequestHandler::accept may have side-effects! In particular the
        // ImplicitUnarmSlotHandler. You do not want this side effect to unarm a slot while
        // filtering the list of potentially matching extensions.
        // log.warn("EditorAjaxRequestHandler::accept may have side-effects! Do not use this
        // method.");
        // return super.getExtensions(aContext);
        throw new UnsupportedOperationException("Use getExtensions() instead!");
    }
}
