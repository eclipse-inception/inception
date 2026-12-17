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
package de.tudarmstadt.ukp.inception.recommendation.imls.llm.ollama.client;

import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class OllamaFunctionCall
{
    private int index;
    private String name;
    private final Map<String, Object> arguments = new LinkedHashMap<>();

    public void setIndex(int aIndex)
    {
        index = aIndex;
    }

    public int getIndex()
    {
        return index;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String aName)
    {
        name = aName;
    }

    public void setArguments(Map<String, Object> aArguments)
    {
        arguments.clear();
        if (aArguments != null) {
            arguments.putAll(aArguments);
        }
    }

    public Map<String, Object> getArguments()
    {
        return arguments;
    }

    @Override
    public String toString()
    {
        var builder = new StringBuilder();
        builder.append(name).append("(");
        var first = true;
        for (var e : arguments.entrySet()) {
            if (!first) {
                builder.append(", ");
            }
            builder.append(e.getKey());
            builder.append(": ");
            builder.append(e.getValue());
            first = false;
        }
        builder.append(")");
        return builder.toString();
    }
}
