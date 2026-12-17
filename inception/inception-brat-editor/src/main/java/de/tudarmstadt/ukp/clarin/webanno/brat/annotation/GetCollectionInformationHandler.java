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
package de.tudarmstadt.ukp.clarin.webanno.brat.annotation;

import java.io.Serializable;

import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;

import de.tudarmstadt.ukp.clarin.webanno.brat.message.GetCollectionInformationResponse;
import de.tudarmstadt.ukp.clarin.webanno.brat.message.VisualOptions;
import de.tudarmstadt.ukp.clarin.webanno.brat.schema.BratSchemaGenerator;
import de.tudarmstadt.ukp.inception.diam.editor.DiamRequest;
import de.tudarmstadt.ukp.inception.diam.editor.actions.EditorAjaxRequestHandlerBase;
import de.tudarmstadt.ukp.inception.diam.model.ajax.AjaxResponse;
import de.tudarmstadt.ukp.inception.diam.model.ajax.DefaultAjaxResponse;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;

class GetCollectionInformationHandler
    extends EditorAjaxRequestHandlerBase
    implements Serializable
{
    private static final long serialVersionUID = 6922527877385787431L;

    private final Component vis;
    private final BratSchemaGenerator bratSchemaGenerator;

    public GetCollectionInformationHandler(Component aVis, BratSchemaGenerator aBratSchemaGenerator)
    {
        vis = aVis;
        bratSchemaGenerator = aBratSchemaGenerator;
    }

    @Override
    public String getCommand()
    {
        return GetCollectionInformationResponse.COMMAND;
    }

    @Override
    public AjaxResponse handle(DiamRequest aRequest, AjaxRequestTarget aTarget)
    {
        try {
            var result = getCollectionInformation(aRequest.getContext().getAnnotatorState());
            BratRequestUtils.attachResponse(aTarget, vis, result);
            return new DefaultAjaxResponse(getAction(aRequest));
        }
        catch (Exception e) {
            return handleError("Unable to load annotations", e);
        }
    }

    public GetCollectionInformationResponse getCollectionInformation(AnnotatorState aState)
    {
        var info = new GetCollectionInformationResponse();
        if (aState.getProject() != null) {
            info.setEntityTypes(bratSchemaGenerator.buildEntityTypes(aState.getProject(),
                    aState.getAnnotationLayers()));
            info.getVisualOptions().setArcBundle(
                    aState.getPreferences().isCollapseArcs() ? VisualOptions.ARC_BUNDLE_ALL
                            : VisualOptions.ARC_BUNDLE_NONE);
        }
        return info;
    }
}
