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
package de.tudarmstadt.ukp.inception.recommendation.imls.llm;

import static java.util.Collections.emptyList;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ToolCall;

/**
 * A single chat message exchanged with the LLM.
 *
 * @param role
 *            who is speaking
 * @param content
 *            the message text; may be empty for assistant messages that only carry tool calls
 * @param thinking
 *            reasoning / chain-of-thought emitted by the model alongside {@code content}, when the
 *            model exposes it; {@code null} otherwise
 * @param toolCallId
 *            for {@link Role#TOOL} messages, the id of the call this is the result of (set by the
 *            provider in the preceding assistant turn); {@code null} for all other roles
 * @param toolCalls
 *            for {@link Role#ASSISTANT} messages, the tool invocations the model requested on this
 *            turn; carried back into the conversation history on subsequent turns so the model can
 *            see its own prior calls. Never {@code null} — empty when the message carries no calls.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ChatMessage(Role role, String content, String thinking, String toolCallId,
        List<ToolCall> toolCalls)
{
    public ChatMessage
    {
        toolCalls = toolCalls != null ? toolCalls : emptyList();
    }

    public ChatMessage(Role aRole, String aContent)
    {
        this(aRole, aContent, null, null, emptyList());
    }

    public ChatMessage(Role aRole, String aContent, String aThinking, String aToolCallId)
    {
        this(aRole, aContent, aThinking, aToolCallId, emptyList());
    }

    public static enum Role
    {
        SYSTEM("system"), //
        ASSISTANT("assistant"), //
        USER("user"), //
        TOOL("tool");

        private final String name;

        private Role(String aName)
        {
            name = aName;
        }

        public String getName()
        {
            return name;
        }
    }
}
