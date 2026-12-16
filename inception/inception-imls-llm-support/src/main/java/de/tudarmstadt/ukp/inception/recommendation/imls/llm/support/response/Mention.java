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
package de.tudarmstadt.ukp.inception.recommendation.imls.llm.support.response;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

class Mention
{
    public static final String PROP_COVERED_TEXT = "coveredText";
    public static final String PROP_LABEL = "label";
    public static final String PROP_JUSTIFICATION = "justification";

    private final @JsonProperty(value = PROP_COVERED_TEXT, required = true) String coveredText;
    private final @JsonProperty(value = PROP_LABEL, required = true) String label;
    private final @JsonProperty(value = PROP_JUSTIFICATION, required = true) String justification;

    @JsonCreator
    public Mention( //
            @JsonProperty(PROP_COVERED_TEXT) String aCoveredText, //
            @JsonProperty(PROP_LABEL) String aLabel, //
            @JsonProperty(PROP_JUSTIFICATION) String aJustification)
    {
        coveredText = aCoveredText;
        label = aLabel;
        justification = aJustification;
    }

    public String getCoveredText()
    {
        return coveredText;
    }

    public String getLabel()
    {
        return label;
    }

    public String getJustification()
    {
        return justification;
    }
}
