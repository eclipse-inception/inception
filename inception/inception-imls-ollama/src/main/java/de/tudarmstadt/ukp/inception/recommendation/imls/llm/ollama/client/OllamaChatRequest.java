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

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_EMPTY;
import static java.util.Arrays.asList;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import de.tudarmstadt.ukp.inception.recommendation.imls.llm.support.traits.Option;
import tools.jackson.databind.JsonNode;

@JsonIgnoreProperties(ignoreUnknown = true)
public class OllamaChatRequest
{
    private @JsonIgnore String apiKey;
    private String model;
    private List<OllamaChatMessage> messages;
    private boolean stream;
    // Ollama accepts a boolean (true/false) or a level string ("low"/"medium"/"high"/"max"),
    // depending on the model; hence Object. null omits the field (model default).
    private @JsonInclude(Include.NON_NULL) Object think;
    private @JsonInclude(Include.NON_NULL) JsonNode format;
    private @JsonInclude(Include.NON_DEFAULT) boolean raw;
    private @JsonInclude(Include.NON_EMPTY) Map<String, Object> options = new HashMap<>();
    private final @JsonInclude(NON_EMPTY) List<OllamaTool> tools = new ArrayList<>();

    private OllamaChatRequest(Builder builder)
    {
        apiKey = builder.apiKey;
        model = builder.model;
        messages = builder.messages;
        format = builder.format;
        think = builder.think;
        stream = builder.stream;
        raw = builder.raw;
        for (var opt : builder.options.entrySet()) {
            options.put(opt.getKey().getName(), opt.getValue());
        }
        tools.addAll(builder.tools);
    }

    public String getApiKey()
    {
        return apiKey;
    }

    public JsonNode getFormat()
    {
        return format;
    }

    public String getModel()
    {
        return model;
    }

    public List<OllamaChatMessage> getMessages()
    {
        return messages;
    }

    public boolean isRaw()
    {
        return raw;
    }

    public boolean isStream()
    {
        return stream;
    }

    public Map<String, Object> getOptions()
    {
        return options;
    }

    public List<OllamaTool> getTools()
    {
        return tools;
    }

    public Optional<OllamaTool> getTool(OllamaToolCall aCall)
    {
        return getTools().stream() //
                .filter(t -> t.getFunction().getName().equals(aCall.getFunction().getName())) //
                .findFirst();
    }

    public static Builder builder()
    {
        return new Builder();
    }

    public static final class Builder
    {
        private String apiKey;
        private String model;
        private List<OllamaChatMessage> messages = new ArrayList<>();
        private final List<OllamaTool> tools = new ArrayList<>();
        // null = omit the wire field so Ollama applies the model default (thinking models think,
        // others don't). A Boolean forces on/off; a level string ("low".."max") tunes depth.
        private Object think = null;

        private JsonNode format;
        private boolean raw;
        private boolean stream;
        private Map<Option<?>, Object> options = new HashMap<>();

        private Builder()
        {
        }

        public Builder withApiKey(String aApiKey)
        {
            apiKey = aApiKey;
            return this;
        }

        public Builder withModel(String aModel)
        {
            model = aModel;
            return this;
        }

        public Builder withMessages(OllamaChatMessage... aMessages)
        {
            if (aMessages != null) {
                messages.addAll(asList(aMessages));
            }
            return this;
        }

        public Builder withMessages(Collection<OllamaChatMessage> aMessages)
        {
            if (aMessages != null) {
                messages.addAll(aMessages);
            }
            return this;
        }

        public Builder withFormat(JsonNode aFormat)
        {
            format = aFormat;
            return this;
        }

        public Builder withStream(boolean aStream)
        {
            stream = aStream;
            return this;
        }

        public Builder withRaw(boolean aRaw)
        {
            raw = aRaw;
            return this;
        }

        public <T> Builder withOption(Option<T> aOption, T aValue)
        {
            if (aValue != null) {
                options.put(aOption, aValue);
            }
            else {
                options.remove(aOption);
            }
            return this;
        }

        public <T> Builder withExtraOptions(Map<String, Object> aOptions)
        {
            if (aOptions != null) {
                for (var setting : aOptions.entrySet()) {
                    var opt = OllamaOptions.getAllOptions().stream()
                            .filter(o -> o.getName().equals(setting.getKey())).findFirst();
                    if (opt.isPresent()) {
                        withOption((Option) opt.get(), setting.getValue());
                    }
                }
            }

            return this;
        }

        public <T> Builder withTools(OllamaTool... aTools)
        {
            tools.clear();
            if (aTools != null) {
                tools.addAll(asList(aTools));
            }
            return this;
        }

        public <T> Builder withTools(Collection<OllamaTool> aTools)
        {
            tools.clear();
            if (aTools != null) {
                tools.addAll(aTools);
            }
            return this;
        }

        /**
         * @param aThink
         *            {@code null} to omit the field (model default), {@link Boolean} to force
         *            thinking on/off, or a level string ({@code "low"}/{@code "medium"}/
         *            {@code "high"}/{@code "max"}) to tune reasoning depth. gpt-oss-style models
         *            accept only the level strings.
         */
        public Builder withThink(Object aThink)
        {
            think = aThink;
            return this;
        }

        public OllamaChatRequest build()
        {
            return new OllamaChatRequest(this);
        }
    }
}
