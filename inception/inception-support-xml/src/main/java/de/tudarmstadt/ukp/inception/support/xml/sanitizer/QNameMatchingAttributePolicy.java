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
package de.tudarmstadt.ukp.inception.support.xml.sanitizer;

import static java.util.Arrays.asList;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import javax.xml.namespace.QName;

public class QNameMatchingAttributePolicy
    extends AttributePolicy
{
    private final List<Pattern> qnamePattern;
    private final Pattern valuePattern;

    public QNameMatchingAttributePolicy(Pattern[] aQNamePattern, AttributeAction aAction,
            Pattern aValuePattern)
    {
        super(aAction);
        qnamePattern = asList(aQNamePattern);
        valuePattern = aValuePattern;
    }

    public boolean matches(QName aElement, QName aAttribute, String aAttributeType)
    {
        return qnamePattern.stream() //
                .anyMatch(pattern -> pattern.matcher(aAttribute.toString()).matches());
    }

    @Override
    public Optional<AttributeAction> apply(String aValue)
    {
        if (valuePattern == null || valuePattern.matcher(aValue).matches()) {
            return super.apply(aValue);
        }

        return Optional.empty();
    }

    @Override
    public String toString()
    {
        var sb = new StringBuilder();
        sb.append("[");
        sb.append(qnamePattern);
        sb.append(", ");
        sb.append(valuePattern);
        sb.append("] -> ");
        sb.append(getAction());
        return sb.toString();
    }
}
