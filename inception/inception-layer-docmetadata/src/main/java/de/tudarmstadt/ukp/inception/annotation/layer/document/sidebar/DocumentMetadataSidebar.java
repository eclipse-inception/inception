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
package de.tudarmstadt.ukp.inception.annotation.layer.document.sidebar;

import java.util.Map;

import org.apache.wicket.model.Model;
import org.wicketstuff.event.annotation.OnEvent;

import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.AnnotationSidebar_ImplBase;
import de.tudarmstadt.ukp.inception.diam.editor.DiamAjaxBehavior;
import de.tudarmstadt.ukp.inception.recommendation.api.event.PredictionsSwitchedEvent;
import de.tudarmstadt.ukp.inception.support.svelte.SvelteBehavior;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.SidebarContext;
import de.tudarmstadt.ukp.inception.rendering.selection.ActiveEditorChangedEvent;

public class DocumentMetadataSidebar
    extends AnnotationSidebar_ImplBase
{
    private static final long serialVersionUID = 2085197932148384096L;

    private DiamAjaxBehavior diamBehavior;

    public DocumentMetadataSidebar(String aId, SidebarContext aContext)
    {
        super(aId, aContext);

        add(new DocumentMetadataAnnotationSelectionPanel("annotations", getDocumentEditorManager(),
                aContext::getProject));
    }

    @Override
    protected void onInitialize()
    {
        super.onInitialize();

        add(diamBehavior = new DiamAjaxBehavior(() -> getActiveEditor().orElse(null)));
        add(new SvelteBehavior());
    }

    @Override
    protected void onConfigure()
    {
        super.onConfigure();

        setDefaultModel(
                Model.ofMap(Map.of("ajaxEndpointUrl", diamBehavior.getCallbackUrl().toString())));
    }

    @OnEvent
    public void onPredictionsSwitched(PredictionsSwitchedEvent aEvent)
    {
        aEvent.getRequestTarget().ifPresent(target -> target.add(this));
    }

    @OnEvent
    public void onActiveEditorChanged(ActiveEditorChangedEvent aEvent)
    {
        if (aEvent.getRequestHandler() != null) {
            aEvent.getRequestHandler().add(this);
        }
    }
}
