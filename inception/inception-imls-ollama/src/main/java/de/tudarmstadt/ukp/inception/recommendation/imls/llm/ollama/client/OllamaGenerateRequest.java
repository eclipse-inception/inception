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

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_DEFAULT;
import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_EMPTY;
import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;
import static java.util.Collections.unmodifiableMap;

import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

import de.tudarmstadt.ukp.inception.recommendation.imls.llm.support.traits.Option;
import tools.jackson.databind.JsonNode;

public class OllamaGenerateRequest
{
    private @JsonIgnore String apiKey;
    private String model;
    private String prompt;
    private boolean stream;
    private @JsonInclude(NON_NULL) JsonNode format;
    private @JsonInclude(NON_DEFAULT) boolean raw;
    private final @JsonInclude(NON_EMPTY) Map<String, Object> options;

    private OllamaGenerateRequest(Builder builder)
    {
        apiKey = builder.apiKey;
        model = builder.model;
        prompt = builder.prompt;
        format = builder.format;
        stream = builder.stream;
        raw = builder.raw;
        var opts = new HashMap<String, Object>();
        opts.putAll(builder.options);
        options = unmodifiableMap(opts);
    }

    public JsonNode getFormat()
    {
        return format;
    }

    public String getApiKey()
    {
        return apiKey;
    }

    public String getModel()
    {
        return model;
    }

    public String getPrompt()
    {
        return prompt;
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

    public static Builder builder()
    {
        return new Builder();
    }

    public static final class Builder
    {
        private String apiKey;
        private String model;
        private String prompt;
        private JsonNode format;
        private boolean raw;
        private boolean stream;
        private final Map<String, Object> options = new HashMap<>();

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

        public Builder withPrompt(String aPrompt)
        {
            prompt = aPrompt;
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
                options.put(aOption.getName(), aValue);
            }
            else {
                options.remove(aOption.getName());
            }
            return this;
        }

        public <T> Builder withOptions(Map<String, Object> aOptions)
        {
            options.clear();
            if (aOptions != null) {
                options.putAll(aOptions);
            }
            return this;
        }

        public OllamaGenerateRequest build()
        {
            return new OllamaGenerateRequest(this);
        }
    }
}
