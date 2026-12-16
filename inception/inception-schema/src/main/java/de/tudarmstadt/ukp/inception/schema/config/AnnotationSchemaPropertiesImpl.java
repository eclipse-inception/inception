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
package de.tudarmstadt.ukp.inception.schema.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.jmx.export.annotation.ManagedAttribute;
import org.springframework.jmx.export.annotation.ManagedResource;

import de.tudarmstadt.ukp.inception.schema.api.config.AnnotationSchemaProperties;

/**
 * <p>
 * This class is exposed as a Spring Component via {@link AnnotationSchemaServiceAutoConfiguration}.
 * </p>
 */
@ConfigurationProperties("ui")
@ManagedResource
public class AnnotationSchemaPropertiesImpl
    implements AnnotationSchemaProperties
{
    private boolean tokenLayerEditable;

    /**
     * Enable/disable editing sentences.
     * <p>
     * Highly experimental. Expect strange things to happen if you start adding/removing/changing
     * segmentation annotations (i.e. sentences or tokens).
     */
    private boolean sentenceLayerEditable;

    /**
     * Enable/disable cross-layer relations.
     * <p>
     * Experimental feature. While this feature introduces a new level of flexibility, it can also
     * interact with existing features in unexpected and untested ways.
     */
    private boolean crossLayerRelationsEnabled;

    @ManagedAttribute
    @Override
    public boolean isTokenLayerEditable()
    {
        return tokenLayerEditable;
    }

    @ManagedAttribute
    public void setTokenLayerEditable(boolean aTokenLayerEditable)
    {
        tokenLayerEditable = aTokenLayerEditable;
    }

    @ManagedAttribute
    @Override
    public boolean isSentenceLayerEditable()
    {
        return sentenceLayerEditable;
    }

    @ManagedAttribute
    public void setSentenceLayerEditable(boolean aSentenceLayerEditable)
    {
        sentenceLayerEditable = aSentenceLayerEditable;
    }

    @ManagedAttribute
    @Override
    public boolean isCrossLayerRelationsEnabled()
    {
        return crossLayerRelationsEnabled;
    }

    @ManagedAttribute
    public void setCrossLayerRelationsEnabled(boolean aCrossLayerRelationEnabled)
    {
        crossLayerRelationsEnabled = aCrossLayerRelationEnabled;
    }
}
