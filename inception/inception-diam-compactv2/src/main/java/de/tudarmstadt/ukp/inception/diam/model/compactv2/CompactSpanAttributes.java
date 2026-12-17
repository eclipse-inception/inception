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
package de.tudarmstadt.ukp.inception.diam.model.compactv2;

import static org.apache.commons.lang3.StringUtils.removeEnd;
import static org.apache.commons.lang3.StringUtils.removeStart;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

@JsonInclude(Include.NON_DEFAULT)
@JsonPropertyOrder({ "l", "c", "cm", "s" })
public class CompactSpanAttributes
    extends CompactAnnotationAttributes
{
    public static final String VALUE_CLIPPED_AT_START = "s";
    public static final String VALUE_CLIPPED_AT_END = "e";

    public static final String ATTR_CLIPPED = "cl";

    private @JsonProperty(ATTR_CLIPPED) String clipped;

    public void setClippedAtStart(boolean aFlag)
    {
        if (clipped == null) {
            if (!aFlag) {
                return;
            }

            clipped = VALUE_CLIPPED_AT_START;
            return;
        }

        if (aFlag) {
            if (clipped.startsWith(VALUE_CLIPPED_AT_START)) {
                return;
            }

            clipped = VALUE_CLIPPED_AT_START + clipped;
        }
        else {
            if (!clipped.startsWith(VALUE_CLIPPED_AT_START)) {
                return;
            }

            clipped = removeStart(clipped, VALUE_CLIPPED_AT_START);
        }
    }

    public void setClippedAtEnd(boolean aFlag)
    {
        if (clipped == null) {
            if (!aFlag) {
                return;
            }

            clipped = VALUE_CLIPPED_AT_END;
            return;
        }

        if (aFlag) {
            if (clipped.endsWith(VALUE_CLIPPED_AT_END)) {
                return;
            }

            clipped = clipped + VALUE_CLIPPED_AT_END;
        }
        else {
            if (!clipped.endsWith(VALUE_CLIPPED_AT_END)) {
                return;
            }

            clipped = removeEnd(clipped, VALUE_CLIPPED_AT_END);
        }
    }

    public String getClipped()
    {
        return clipped;
    }

    public void setClipped(String aClipped)
    {
        clipped = aClipped;
    }
}
