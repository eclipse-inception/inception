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
package de.tudarmstadt.ukp.inception.recommendation.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import de.tudarmstadt.ukp.inception.recommendation.api.config.InteractiveRecommenderProperties;

/**
 * <p>
 * This class is exposed as a Spring Component via {@link RecommenderServiceAutoConfiguration}.
 * </p>
 */
@ConfigurationProperties("recommender.interactive")
public class InteractiveRecommenderPropertiesImpl
    implements InteractiveRecommenderProperties
{
    /**
     * If enabled, LLM-based recommenders expose the "interactive" trait, allowing them to be
     * configured to run on demand from the annotation page rather than only through the regular
     * recommendation cycle.
     */
    private boolean enabled;

    @Override
    public boolean isEnabled()
    {
        return enabled;
    }

    public void setEnabled(boolean aEnabled)
    {
        enabled = aEnabled;
    }
}
