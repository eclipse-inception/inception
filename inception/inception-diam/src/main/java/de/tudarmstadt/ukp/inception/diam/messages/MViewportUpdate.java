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
package de.tudarmstadt.ukp.inception.diam.messages;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import tools.jackson.databind.JsonNode;

public record MViewportUpdate(@JsonProperty("begin") int begin, @JsonProperty("end") int end,
        @JsonProperty("diff") JsonNode diff)
{
    /**
     * @param begin
     *            begin offset of the updates contained in the diff. Like the end offset, this
     *            information is mainly informative and currently used only during testing. It might
     *            also not be accurate.
     * @param end
     *            end offset of the updates contained in the diff.
     * @param diff
     *            the diff.
     */
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public MViewportUpdate(@JsonProperty("begin") int begin, @JsonProperty("end") int end,
            @JsonProperty("diff") JsonNode diff)
    {
        this.begin = begin;
        this.end = end;
        this.diff = diff;
    }
}
