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
package de.tudarmstadt.ukp.inception.recommendation.imls.external.v1.config;

import static java.time.temporal.ChronoUnit.SECONDS;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * <p>
 * This class is exposed as a Spring Component via {@link ExternalRecommenderAutoConfiguration}.
 * </p>
 */
@ConfigurationProperties("recommender.external")
public class ExternalRecommenderPropertiesImpl
    implements ExternalRecommenderProperties
{
    /** Duration of connect timeout. */
    // Default (30s) is declared in META-INF/additional-spring-configuration-metadata.json
    // because the metadata processor cannot read method-call initializers.
    private Duration connectTimeout = Duration.of(30, SECONDS);

    /** Duration of read timeout. */
    // Default (30s) is declared in META-INF/additional-spring-configuration-metadata.json
    // because the metadata processor cannot read method-call initializers.
    private Duration readTimeout = Duration.of(30, SECONDS);

    @Override
    public Duration getConnectTimeout()
    {
        return connectTimeout;
    }

    public void setConnectTimeout(Duration aConnectTimeout)
    {
        connectTimeout = aConnectTimeout;
    }

    @Override
    public Duration getReadTimeout()
    {
        return readTimeout;
    }

    public void setReadTimeout(Duration aReadTimeout)
    {
        readTimeout = aReadTimeout;
    }

}
