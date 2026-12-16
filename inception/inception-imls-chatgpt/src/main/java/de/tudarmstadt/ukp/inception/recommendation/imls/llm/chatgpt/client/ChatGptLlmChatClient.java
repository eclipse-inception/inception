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
package de.tudarmstadt.ukp.inception.recommendation.imls.llm.chatgpt.client;

import static de.tudarmstadt.ukp.inception.recommendation.imls.llm.chatgpt.client.ChatGptResponseFormatType.JSON_OBJECT;
import static de.tudarmstadt.ukp.inception.recommendation.imls.llm.chatgpt.client.ChatGptResponseFormatType.JSON_SCHEMA;
import static de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ChatOptionsTranslator.applyIfPresent;
import static java.util.Collections.emptyList;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;

import de.tudarmstadt.ukp.inception.recommendation.imls.llm.ChatMessage;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ChatChunk;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ChatOptions;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ChatResult;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.FinishReason;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.JsonResponseSanitizer;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.LlmChatClient;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.LlmEndpoint;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ModelCapability;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ModelInfo;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ReasoningEffort;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ToolCall;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.UsageInfo;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.support.response.ResponseFormat;
import de.tudarmstadt.ukp.inception.security.client.auth.apikey.ApiKeyAuthenticationTraits;
import de.tudarmstadt.ukp.inception.support.json.JSONUtil;
import tools.jackson.databind.JsonNode;

/**
 * {@link LlmChatClient} adapter for the OpenAI chat-completions API (and OpenAI-compatible
 * endpoints such as Groq, Cerebras, or local Ollama in OpenAI mode). Delegates to the existing
 * {@link ChatGptClient}; behaviour is a faithful translation, with no recommender-specific defaults
 * applied here.
 */
public class ChatGptLlmChatClient
    implements LlmChatClient
{
    public static final String ID = "openai";

    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private final ChatGptClient client;

    public ChatGptLlmChatClient(ChatGptClient aClient)
    {
        client = aClient;
    }

    @Override
    public String getId()
    {
        return ID;
    }

    @Override
    public Set<ModelCapability> supportedCapabilities()
    {
        return EnumSet.of( //
                ModelCapability.CHAT, //
                ModelCapability.JSON_SCHEMA, //
                ModelCapability.STREAMING, //
                ModelCapability.TOOLS);
    }

    @Override
    public ChatResult chat(LlmEndpoint aEndpoint, List<ChatMessage> aMessages, ChatOptions aOptions)
        throws IOException
    {
        var request = buildChatRequest(aEndpoint, aMessages, aOptions, false);
        var response = client.chat(aEndpoint.url(), request);
        // Trim surrounding whitespace as the pre-refactor path did. Only on the non-streaming path:
        // the streaming path forwards raw deltas to the caller, so trimming the final content there
        // would make it disagree with what was already streamed.
        return trimContent(toChatResult(response, aOptions.isJsonRequested()));
    }

    @Override
    public ChatResult chatStream(LlmEndpoint aEndpoint, List<ChatMessage> aMessages,
            ChatOptions aOptions, Consumer<ChatChunk> aOnChunk)
        throws IOException
    {
        var request = buildChatRequest(aEndpoint, aMessages, aOptions, true);
        // OpenAI standard chat has no separate thinking channel, so only the content delta is
        // surfaced; thinking stays null.
        Consumer<String> contentCallback = delta -> aOnChunk.accept(new ChatChunk(delta, null));
        var response = client.chat(aEndpoint.url(), request, contentCallback);
        return toChatResult(response, aOptions.isJsonRequested());
    }

    private ChatCompletionRequest buildChatRequest(LlmEndpoint aEndpoint,
            List<ChatMessage> aMessages, ChatOptions aOptions, boolean aStream)
    {
        var messages = aMessages.stream() //
                .map(ChatGptLlmChatClient::toChatCompletionMessage) //
                .toList();

        var builder = ChatCompletionRequest.builder() //
                .withApiKey(apiKey(aEndpoint)) //
                .withModel(aEndpoint.model()) //
                .withMessages(messages) //
                .withResponseFormat(toResponseFormat(aOptions)) //
                .withStream(aStream);

        // Translate the provider-neutral fields to OpenAI's parameters; explicit options below
        // override them.
        applyIfPresent(aOptions.temperature(),
                v -> builder.withOption(ChatCompletionRequest.TEMPERATURE, v));
        applyIfPresent(aOptions.topP(), v -> builder.withOption(ChatCompletionRequest.TOP_P, v));
        // OpenAI reasoning_effort only accepts low/medium/high; the neutral effort is clamped and
        // MODEL_DEFAULT/NONE map to null (field omitted) by toOpenAiReasoningEffort.
        applyIfPresent(toOpenAiReasoningEffort(aOptions.reasoningEffort()),
                builder::withReasoningEffort);

        if (aOptions.options() != null) {
            builder.withExtraOptions(aOptions.options());
        }

        if (aOptions.tools() != null && !aOptions.tools().isEmpty()) {
            builder.withTools(aOptions.tools());
        }

        return builder.build();
    }

    private static ChatCompletionMessage toChatCompletionMessage(ChatMessage aMessage)
    {
        List<ChatCompletionToolCall> toolCalls = null;
        if (aMessage.toolCalls() != null && !aMessage.toolCalls().isEmpty()) {
            toolCalls = new ArrayList<>();
            for (var call : aMessage.toolCalls()) {
                toolCalls.add(toWireToolCall(call));
            }
        }

        // OpenAI requires tool_call_id on tool-result (role=tool) messages so the model can match
        // the result to its preceding call (unlike Ollama's positional matching).
        return new ChatCompletionMessage(aMessage.role().getName(), aMessage.content(), toolCalls,
                aMessage.toolCallId());
    }

    private static ChatCompletionToolCall toWireToolCall(ToolCall aCall)
    {
        var function = new ChatCompletionToolCall.Function();
        function.setName(aCall.name());
        // OpenAI carries the arguments as a JSON string, not an object.
        function.setArguments(aCall.arguments() != null && !aCall.arguments().isNull() //
                ? aCall.arguments().toString() //
                : "{}");

        var toolCall = new ChatCompletionToolCall();
        toolCall.setId(aCall.id());
        toolCall.setType("function");
        toolCall.setFunction(function);
        return toolCall;
    }

    private static ChatResult toChatResult(ChatCompletionResponse aResponse, boolean aJsonRequested)
    {
        if (aResponse.getChoices() == null || aResponse.getChoices().isEmpty()) {
            return new ChatResult(new ChatMessage(ChatMessage.Role.ASSISTANT, ""), emptyList(),
                    null, toUsageInfo(aResponse.getUsage()));
        }

        var choice = aResponse.getChoices().get(0);
        var message = choice.getMessage();

        var content = message != null && message.getContent() != null ? message.getContent() : "";
        content = JsonResponseSanitizer.stripCodeFenceIf(aJsonRequested, content);

        var toolCalls = toToolCalls(message);

        var finishReason = toFinishReason(choice.getFinishReason());

        var usage = toUsageInfo(aResponse.getUsage());

        return new ChatResult(new ChatMessage(ChatMessage.Role.ASSISTANT, content, null, null),
                toolCalls, finishReason, usage);
    }

    private static ChatResult trimContent(ChatResult aResult)
    {
        var message = aResult.message();
        if (message == null || message.content() == null) {
            return aResult;
        }

        var trimmed = new ChatMessage(message.role(), message.content().trim(), message.thinking(),
                message.toolCallId(), message.toolCalls());
        return new ChatResult(trimmed, aResult.toolCalls(), aResult.finishReason(),
                aResult.usage());
    }

    private static List<ToolCall> toToolCalls(ChatCompletionMessage aMessage)
    {
        if (aMessage == null || aMessage.getToolCalls() == null
                || aMessage.getToolCalls().isEmpty()) {
            return emptyList();
        }

        var result = new ArrayList<ToolCall>();
        for (var wireCall : aMessage.getToolCalls()) {
            var name = wireCall.getFunction() != null ? wireCall.getFunction().getName() : null;
            var arguments = wireCall.getFunction() != null ? wireCall.getFunction().getArguments()
                    : null;
            result.add(new ToolCall(wireCall.getId(), name, parseArguments(arguments)));
        }
        return result;
    }

    /**
     * Parses the OpenAI tool-call {@code arguments} JSON <em>string</em> into a {@link JsonNode}. A
     * malformed or non-object payload must not abort the whole turn, so on any parse failure - or
     * if the payload does not represent a JSON object - an empty object node is returned instead.
     */
    private static JsonNode parseArguments(String aArguments)
    {
        if (aArguments == null || aArguments.isBlank()) {
            return JSONUtil.getObjectMapper().createObjectNode();
        }

        try {
            var node = JSONUtil.getObjectMapper().readTree(aArguments);
            if (node == null || !node.isObject()) {
                LOG.warn("Ignoring non-object tool-call arguments: [{}]", aArguments);
                return JSONUtil.getObjectMapper().createObjectNode();
            }
            return node;
        }
        catch (Exception e) {
            LOG.warn("Ignoring malformed tool-call arguments: [{}]", aArguments, e);
            return JSONUtil.getObjectMapper().createObjectNode();
        }
    }

    private static FinishReason toFinishReason(String aFinishReason)
    {
        if (aFinishReason == null) {
            return null;
        }

        return switch (aFinishReason) {
        case "stop" -> FinishReason.STOP;
        case "length" -> FinishReason.LENGTH;
        case "tool_calls" -> FinishReason.TOOL_CALLS;
        case "content_filter" -> FinishReason.CONTENT_FILTER;
        default -> FinishReason.OTHER;
        };
    }

    private static UsageInfo toUsageInfo(ChatCompletionUsage aUsage)
    {
        if (aUsage == null) {
            return null;
        }

        return new UsageInfo( //
                aUsage.getPromptTokens() != 0 ? (int) aUsage.getPromptTokens() : null, //
                aUsage.getCompletionTokens() != 0 ? (int) aUsage.getCompletionTokens() : null, //
                aUsage.getTotalTokens() != 0 ? (int) aUsage.getTotalTokens() : null);
    }

    @Override
    public List<ModelInfo> listModels(LlmEndpoint aEndpoint) throws IOException
    {
        var request = ListModelsRequest.builder() //
                .withApiKey(apiKey(aEndpoint)) //
                .build();

        return client.listModels(aEndpoint.url(), request).stream() //
                .map(m -> new ModelInfo(m.getId())) //
                .toList();
    }

    private static String apiKey(LlmEndpoint aEndpoint)
    {
        var auth = aEndpoint.auth();
        if (auth instanceof ApiKeyAuthenticationTraits apiKeyAuth) {
            return apiKeyAuth.getApiKey();
        }
        if (auth == null) {
            return null;
        }
        throw new IllegalArgumentException(
                "ChatGPT client requires " + ApiKeyAuthenticationTraits.class.getSimpleName()
                        + " but got [" + auth.getClass().getName() + "]");
    }

    private static ChatGptResponseFormat toResponseFormat(ChatOptions aOptions)
    {
        if (aOptions.jsonSchema() != null) {
            return ChatGptResponseFormat.builder() //
                    .withType(JSON_SCHEMA) //
                    .withSchema("response", aOptions.jsonSchema()) //
                    .build();
        }

        if (aOptions.responseFormat() == ResponseFormat.JSON) {
            return ChatGptResponseFormat.builder() //
                    .withType(JSON_OBJECT) //
                    .build();
        }

        return null;
    }

    /**
     * Maps the neutral {@link ReasoningEffort} to the OpenAI {@code reasoning_effort} wire value,
     * which only accepts {@code low}/{@code medium}/{@code high}.
     * {@link ReasoningEffort#MODEL_DEFAULT} returns {@code null} so the field is omitted.
     * {@link ReasoningEffort#NONE} also returns {@code null} and thereby <em>degrades</em> to the
     * model default: OpenAI has no "off" switch, so unlike Ollama we cannot suppress reasoning —
     * omitting the field lets a reasoning model reason at its default and a non-reasoning model
     * ignore it. {@link ReasoningEffort#MAX} clamps to {@code high} (there is no higher wire
     * level).
     *
     * @param aEffort
     *            the neutral effort, possibly {@code null}
     * @return the wire value, or {@code null} to omit the field
     */
    private static String toOpenAiReasoningEffort(ReasoningEffort aEffort)
    {
        if (aEffort == null) {
            return null;
        }
        return switch (aEffort) {
        case MODEL_DEFAULT, NONE -> null;
        case LOW -> "low";
        case MEDIUM -> "medium";
        case HIGH, MAX -> "high";
        };
    }
}
