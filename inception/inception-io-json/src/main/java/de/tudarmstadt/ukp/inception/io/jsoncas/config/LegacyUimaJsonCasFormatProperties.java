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
package de.tudarmstadt.ukp.inception.io.jsoncas.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("format.json-cas-legacy")
public class LegacyUimaJsonCasFormatProperties
{
    /**
     * Whether to omit default values (e.g. {@code 0} for numbers or {@code false} for booleans)
     * from the JSON output. By default, all values are written even when they equal the default.
     */
    private boolean omitDefaultValues = false;

    public void setOmitDefaultValues(boolean aOmitDefaultValues)
    {
        omitDefaultValues = aOmitDefaultValues;
    }

    public boolean isOmitDefaultValues()
    {
        return omitDefaultValues;
    }
}
