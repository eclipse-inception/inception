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
package de.tudarmstadt.ukp.inception.assistant.model;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonTypeName;

import de.tudarmstadt.ukp.inception.recommendation.imls.llm.ToolUtils;
import de.tudarmstadt.ukp.inception.support.json.JSONUtil;

@JsonTypeName(MCallResponse.TYPE_CALL_RESPONSE)
public record MCallResponse<T>(UUID id, String role, String actor, boolean internal,
        boolean ephemeral, MPerformanceMetrics performance, List<MReference> references,
        String toolCallId, String toolName, UUID context, Map<String, Object> arguments, T payload)
    implements MChatMessage
{

    static final String TYPE_CALL_RESPONSE = "callResponse";

    private MCallResponse(Builder<T> aBuilder)
    {
        this(aBuilder.id, aBuilder.role, aBuilder.actor, aBuilder.internal, aBuilder.ephemeral,
                aBuilder.performance, aBuilder.references.values().stream().toList(),
                aBuilder.toolCallId, aBuilder.toolName, aBuilder.context, aBuilder.arguments,
                aBuilder.payload);
    }

    @JsonProperty(MMessage.TYPE_FIELD)
    public String getType()
    {
        return TYPE_CALL_RESPONSE;
    }

    public static <T> Builder<T> builder(Class<T> aType)
    {
        return new Builder<>();
    }

    public static <T> Builder<T> builder()
    {
        return new Builder<>();
    }

    @Override
    public String textRepresentation()
    {
        try {
            return JSONUtil.toJsonString(payload);
        }
        catch (IOException e) {
            return "ERROR";
        }
    }

    public static final class Builder<T>
    {
        private UUID id;
        private String actor;
        private String role;
        private boolean internal = false;
        private boolean ephemeral = false;
        private MPerformanceMetrics performance;
        private final Map<String, MReference> references = new LinkedHashMap<>();
        private final Map<String, Object> arguments = new LinkedHashMap<>();
        private String toolCallId;
        private String toolName;
        private String toolActor;
        private T payload;
        private UUID context;

        private Builder()
        {
        }

        public Builder<T> withId(UUID aId)
        {
            id = aId;
            return this;
        }

        public Builder<T> internal()
        {
            internal = true;
            return this;
        }

        public Builder<T> ephemeral()
        {
            ephemeral = true;
            return this;
        }

        public Builder<T> withRole(String aRole)
        {
            role = aRole;
            return this;
        }

        public Builder<T> withActor(String aActor)
        {
            actor = aActor;
            return this;
        }

        public Builder<T> withPayload(T aPayload)
        {
            payload = aPayload;
            return this;
        }

        public Builder<T> withPerformance(MPerformanceMetrics aPerformance)
        {
            performance = aPerformance;
            return this;
        }

        public Builder<T> withContext(UUID aContext)
        {
            context = aContext;
            return this;
        }

        public Builder<T> withReferences(MReference... aReferences)
        {
            if (aReferences != null) {
                for (var ref : aReferences) {
                    references.put(ref.id(), ref);
                }
            }
            return this;
        }

        public Builder<T> withReferences(Iterable<MReference> aReferences)
        {
            if (aReferences != null) {
                for (var ref : aReferences) {
                    references.put(ref.id(), ref);
                }
            }
            return this;
        }

        public Builder<T> withToolCall(MToolCall aToolCall)
        {
            arguments.clear();

            if (aToolCall == null) {
                toolCallId = null;
                toolName = null;
                toolActor = null;
                return this;
            }

            toolCallId = aToolCall.id();
            toolName = ToolUtils.getFunctionName(aToolCall.method());
            toolActor = aToolCall.actor();
            for (var arg : aToolCall.arguments().entrySet()) {
                arguments.put(arg.getKey(),
                        arg.getValue() != null ? arg.getValue().toString() : null);
            }

            return this;
        }

        public MCallResponse<T> build()
        {
            var effectiveId = id != null ? id : UUID.randomUUID();
            var effectiveActor = actor != null ? actor : (toolActor != null ? toolActor : "Tool");

            return new MCallResponse<>(effectiveId, role, effectiveActor, internal, ephemeral,
                    performance, references.values().stream().toList(), toolCallId, toolName,
                    context, arguments, payload);
        }
    }
}
