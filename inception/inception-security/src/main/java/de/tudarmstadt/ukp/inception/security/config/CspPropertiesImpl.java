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
package de.tudarmstadt.ukp.inception.security.config;

import static java.util.Collections.emptyList;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("security.csp")
public class CspPropertiesImpl
    implements CspProperties
{
    /** URLs from which images can be loaded. */
    private List<String> allowedImageSources;

    /** URLs from which media (audio/video) can be loaded. */
    private List<String> allowedMediaSources;

    /** URLs which can embed the application in IFrames. */
    private List<String> allowedFrameAncestors;

    @Override
    public List<String> getAllowedImageSources()
    {
        if (allowedImageSources == null) {
            return emptyList();
        }

        return allowedImageSources;
    }

    public void setAllowedImageSources(List<String> aAllowedSources)
    {
        allowedImageSources = aAllowedSources;
    }

    @Override
    public List<String> getAllowedMediaSources()
    {
        if (allowedMediaSources == null) {
            return emptyList();
        }

        return allowedMediaSources;
    }

    public void setAllowedMediaSources(List<String> aAllowedSources)
    {
        allowedMediaSources = aAllowedSources;
    }

    @Override
    public List<String> getAllowedFrameAncestors()
    {
        if (allowedFrameAncestors == null) {
            return emptyList();
        }

        return allowedFrameAncestors;
    }

    public void setAllowedFrameAncestors(List<String> aAllowedFrameAncestors)
    {
        allowedFrameAncestors = aAllowedFrameAncestors;
    }
}
