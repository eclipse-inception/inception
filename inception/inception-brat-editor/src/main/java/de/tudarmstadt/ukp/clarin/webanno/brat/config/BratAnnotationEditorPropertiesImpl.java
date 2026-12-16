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
package de.tudarmstadt.ukp.clarin.webanno.brat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.jmx.export.annotation.ManagedAttribute;
import org.springframework.jmx.export.annotation.ManagedResource;

@ConfigurationProperties("ui.brat")
@ManagedResource
public class BratAnnotationEditorPropertiesImpl
    implements BratAnnotationEditorProperties
{
    /** Whether to select annotations with a single click. */
    private boolean singleClickSelection = true;
    private boolean clientSideProfiling = false;
    private String whiteSpaceReplacementCharacter = REPLACEMENT_CHARACTER;

    @ManagedAttribute
    @Override
    public boolean isSingleClickSelection()
    {
        return singleClickSelection;
    }

    @ManagedAttribute
    public void setSingleClickSelection(boolean aSingleClickSelection)
    {
        singleClickSelection = aSingleClickSelection;
    }

    @ManagedAttribute
    @Override
    public boolean isClientSideProfiling()
    {
        return clientSideProfiling;
    }

    @ManagedAttribute
    public void setClientSideProfiling(boolean aClientSideProfiling)
    {
        clientSideProfiling = aClientSideProfiling;
    }

    @Override
    public String getWhiteSpaceReplacementCharacter()
    {
        return whiteSpaceReplacementCharacter;
    }

    public void setWhiteSpaceReplacementCharacter(String aWhiteSpaceReplacementCharacter)
    {
        whiteSpaceReplacementCharacter = aWhiteSpaceReplacementCharacter;
    }
}
