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
package de.tudarmstadt.ukp.inception.recommendation.actionbar;

import java.lang.invoke.MethodHandles;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.panel.Panel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxLink;

public class RecommenderActionBarPanel
    extends Panel
{
    private static final long serialVersionUID = -2999081548651637508L;

    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    public static final String STATE_PREDICTIONS_AVAILABLE = "state-predictions-available";

    private final LambdaAjaxLink refreshDocumentButton;

    private final DiamContext editorContext;

    public RecommenderActionBarPanel(String aId, DiamContext aEditorContext)
    {
        super(aId);

        editorContext = aEditorContext;

        refreshDocumentButton = new LambdaAjaxLink("refreshDocument", this::actionRefreshDocument);
        add(refreshDocumentButton);
    }

    private void actionRefreshDocument(AjaxRequestTarget aTarget)
    {
        editorContext.actionRefreshDocument(aTarget);
    }
}
