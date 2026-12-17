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
package de.tudarmstadt.ukp.inception.annotation.layer.relation.api;

import static de.tudarmstadt.ukp.inception.annotation.layer.relation.api.RelationRenderMode.ALWAYS;
import static de.tudarmstadt.ukp.inception.annotation.layer.relation.api.RelationRenderMode.NEVER;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.coloring.ColoringRulesTrait;
import de.tudarmstadt.ukp.inception.rendering.coloring.ColoringRules;

@JsonIgnoreProperties(ignoreUnknown = true)
public class RelationLayerTraits
    implements Serializable, ColoringRulesTrait
{
    private static final long serialVersionUID = 3461537626173105320L;

    private ColoringRules coloringRules = new ColoringRules();
    private boolean renderArcs = true;
    private RelationRenderMode renderMode;

    public RelationLayerTraits()
    {
        // Nothing to do
    }

    @Override
    public ColoringRules getColoringRules()
    {
        return coloringRules;
    }

    @Override
    public void setColoringRules(ColoringRules aColoringRules)
    {
        coloringRules = aColoringRules;
    }

    @Deprecated
    public boolean isRenderArcs()
    {
        return renderArcs;
    }

    @Deprecated
    public void setRenderArcs(boolean aRenderArcs)
    {
        renderArcs = aRenderArcs;
    }

    public RelationRenderMode getRenderMode()
    {
        if (renderMode == null) {
            return renderArcs ? ALWAYS : NEVER;
        }

        return renderMode;
    }

    public void setRenderMode(RelationRenderMode aRenderMode)
    {
        renderMode = aRenderMode;
    }
}
