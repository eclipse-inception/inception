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
package de.tudarmstadt.ukp.inception.recommendation.imls.stringmatch.span.gazetteer.model;

import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;

public class GazetteerEntry
{
    public final String text;
    public final String label;

    public GazetteerEntry(String aText, String aLabel)
    {
        text = aText;
        label = aLabel;
    }

    @Override
    public boolean equals(final Object other)
    {
        if (!(other instanceof GazetteerEntry)) {
            return false;
        }
        GazetteerEntry castOther = (GazetteerEntry) other;
        return new EqualsBuilder() //
                .append(text, castOther.text) //
                .append(label, castOther.label) //
                .isEquals();
    }

    @Override
    public int hashCode()
    {
        return new HashCodeBuilder() //
                .append(text) //
                .append(label) //
                .toHashCode();
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this) //
                .append("text", text) //
                .append("label", label) //
                .toString();
    }
}
