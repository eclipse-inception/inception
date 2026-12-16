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
package de.tudarmstadt.ukp.inception.annotation.layer.document.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("documentmetadata")
public class DocumentMetadataLayerSupportPropertiesImpl
    implements DocumentMetadataLayerSupportProperties
{
    /**
     * Enable/disable document metadata layer support.
     * <p>
     * Disabling document metadata support prevents new document metadata layers from being created,
     * but it does not prevent the use of existing document metadata layers in order not to break
     * existing projects.
     */
    private boolean enabled = true;

    @Override
    public boolean isEnabled()
    {
        return enabled;
    }

    @Override
    public void setEnabled(boolean aEnabled)
    {
        enabled = aEnabled;
    }
}
