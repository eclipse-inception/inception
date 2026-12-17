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
package de.tudarmstadt.ukp.inception.assistant;

import static com.github.victools.jsonschema.generator.Option.FORBIDDEN_ADDITIONAL_PROPERTIES_BY_DEFAULT;
import static com.github.victools.jsonschema.generator.OptionPreset.PLAIN_JSON;
import static com.github.victools.jsonschema.generator.SchemaVersion.DRAFT_2020_12;
import static com.github.victools.jsonschema.module.jackson.JacksonOption.RESPECT_JSONPROPERTY_REQUIRED;
import static de.tudarmstadt.ukp.inception.assistant.LlmAuth.apiKeyAuth;
import static de.tudarmstadt.ukp.inception.assistant.config.AssistantChatProperties.CAP_TOOLS;
import static de.tudarmstadt.ukp.inception.assistant.model.MChatRoles.ASSISTANT;
import static de.tudarmstadt.ukp.inception.assistant.model.MChatRoles.SYSTEM;
import static de.tudarmstadt.ukp.inception.assistant.model.MChatRoles.TOOL;
import static de.tudarmstadt.ukp.inception.assistant.model.MChatRoles.USER;
import static de.tudarmstadt.ukp.inception.recommendation.imls.llm.ToolUtils.getFunctionActor;
import static de.tudarmstadt.ukp.inception.recommendation.imls.llm.ToolUtils.getFunctionName;
import static de.tudarmstadt.ukp.inception.recommendation.imls.llm.ToolUtils.getStop;
import static de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ModelCapability.STREAMING;
import static de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ModelCapability.TOOLS;
import static java.lang.Math.floorDiv;
import static java.lang.System.currentTimeMillis;
import static java.util.Arrays.asList;
import static java.util.Collections.emptyList;
import static java.util.Collections.emptyMap;
import static org.apache.commons.collections4.CollectionUtils.isNotEmpty;
import static org.apache.commons.lang3.StringUtils.defaultIfBlank;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.isEmpty;
import static org.apache.commons.lang3.StringUtils.isNotBlank;
import static org.apache.commons.lang3.reflect.MethodUtils.getMethodsListWithAnnotation;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import org.apache.commons.lang3.Validate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.github.victools.jsonschema.generator.SchemaGenerator;
import com.github.victools.jsonschema.generator.SchemaGeneratorConfigBuilder;
import com.github.victools.jsonschema.module.jackson.JacksonModule;
import com.knuddels.jtokkit.api.Encoding;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.assistant.config.AssistantChatProperties;
import de.tudarmstadt.ukp.inception.assistant.config.AssistantProperties;
import de.tudarmstadt.ukp.inception.assistant.model.MCallResponse;
import de.tudarmstadt.ukp.inception.assistant.model.MChatMessage;
import de.tudarmstadt.ukp.inception.assistant.model.MChatResponse;
import de.tudarmstadt.ukp.inception.assistant.model.MErrorMessage;
import de.tudarmstadt.ukp.inception.assistant.model.MMessage;
import de.tudarmstadt.ukp.inception.assistant.model.MPerformanceMetrics;
import de.tudarmstadt.ukp.inception.assistant.model.MReference;
import de.tudarmstadt.ukp.inception.assistant.model.MTextMessage;
import de.tudarmstadt.ukp.inception.assistant.model.MTextMessage.Builder;
import de.tudarmstadt.ukp.inception.assistant.model.MToolCall;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.ChatMessage;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.Tool;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.ToolLibrary;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ChatChunk;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ChatOptions;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ChatResult;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.LlmChatClient;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.LlmEndpoint;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ToolCall;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ToolDescriptor;
import de.tudarmstadt.ukp.inception.support.json.JSONUtil;
import tools.jackson.databind.JsonNode;

/**
 * The {@code AgentLoop} class manages the main interaction loop for an AI agent within the
 * assistant framework. It coordinates the flow of messages between the user, the agent, and
 * external tools, handling the life-cycle of agent interactions.
 */
public class AgentLoop
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    /**
     * The maximum number of iterations the agent loop will perform before stopping. This limit is
     * set to 10 to prevent infinite loops and excessive resource usage. When this limit is reached,
     * the agent loop will stop and return control to the user.
     */
    private static final int MAX_REPEAT = 20;

    /**
     * How much of the available context window to use (in percent) before cutting messages.
     */
    private static final int CONTEXT_LENGTH_SAFETY_PERCENTAGE = 90;

    private final AssistantProperties properties;
    private final LlmChatClient chatClient;
    private final User sessionOwner;
    private final Project project;
    private final List<ToolLibrary> tools = new ArrayList<>();
    private final Memory memory;
    private final Encoding encoding;

    private boolean ignoreMemory = false;
    private boolean toolCallingEnabled = true;
    private SchemaGenerator generator;
    private MessageStreamHandler messageStreamHandler;
    private CommandDispatcher commandDispatcher;

    private List<MTextMessage> systemMessages = new ArrayList<>();
    private List<? extends MChatMessage> ephemeralMessages = new ArrayList<>();

    public interface MessageRecordedCallback
    {
        void callback(String aSessionOwner, Project aProject, MMessage aMessage);
    }

    public interface MessageStreamHandler
    {
        void handleMessage(String aSessionOwner, Project aProject, UUID responseId,
                MChatMessage responseMessage);
    }

    public AgentLoop(AssistantProperties aProperties, LlmChatClient aChatClient, User aSessionOwner,
            Project aProject, Memory aMemory, Encoding aEncoding)
    {
        properties = aProperties;
        chatClient = aChatClient;
        sessionOwner = aSessionOwner;
        project = aProject;
        memory = aMemory;
        encoding = aEncoding;
        generator = new SchemaGenerator(new SchemaGeneratorConfigBuilder(DRAFT_2020_12, PLAIN_JSON) //
                .with(FORBIDDEN_ADDITIONAL_PROPERTIES_BY_DEFAULT) //
                .with(new JacksonModule(RESPECT_JSONPROPERTY_REQUIRED)) //
                .build());
    }

    public void setEphemeralMessages(List<? extends MChatMessage> aEphemeralMessages)
    {
        ephemeralMessages = aEphemeralMessages;
    }

    public List<? extends MChatMessage> getEphemeralMessages()
    {
        return ephemeralMessages;
    }

    public void setSystemMessages(List<MTextMessage> aSystemMessages)
    {
        systemMessages = aSystemMessages;
    }

    public void setMessageStreamHandler(MessageStreamHandler aHandler)
    {
        messageStreamHandler = aHandler;
    }

    public void setCommandDispatcher(CommandDispatcher aCommandDispatcher)
    {
        commandDispatcher = aCommandDispatcher;
    }

    public List<MTextMessage> getSystemMessages()
    {
        return systemMessages;
    }

    public void recordAndSendMessage(MChatMessage aMessage)
    {
        Validate.isTrue(aMessage.done(), "Message must be done");

        memory.recordMessage(aMessage);

        if (messageStreamHandler != null) {
            messageStreamHandler.handleMessage(sessionOwner.getUsername(), project,
                    UUID.randomUUID(), aMessage);
        }
    }

    public void setToolCallingEnabled(boolean aToolCallingEnabled)
    {
        toolCallingEnabled = aToolCallingEnabled;
    }

    public boolean isToolCallingEnabled()
    {
        return toolCallingEnabled;
    }

    public void addToolLibrary(ToolLibrary aTool)
    {
        tools.add(aTool);
    }

    public List<ToolLibrary> getTools()
    {
        return tools;
    }

    public Project getProject()
    {
        return project;
    }

    public User getSessionOwner()
    {
        return sessionOwner;
    }

    public MChatResponse chat(List<? extends MChatMessage> aMessages)
        throws IOException, ToolNotFoundException
    {
        return turn(aMessages, null);
    }

    MChatResponse turn(List<? extends MChatMessage> aMessages, UUID aResponseId)
        throws IOException, ToolNotFoundException
    {
        var responseId = aResponseId != null ? aResponseId : UUID.randomUUID();
        var chatProperties = properties.getChat();

        var adapterCapabilities = chatClient.supportedCapabilities();

        var toolBindings = new LinkedHashMap<String, ToolBinding>();
        var toolDescriptors = new ArrayList<ToolDescriptor>();
        if (isToolCallingEnabled() && chatProperties.getCapabilities().contains(CAP_TOOLS)
                && adapterCapabilities.contains(TOOLS) && !tools.isEmpty()) {
            try {
                collectTools(toolDescriptors, toolBindings);
            }
            catch (Exception e) {
                LOG.error("Unable to map tools", e);
                toolDescriptors.clear();
                toolBindings.clear();
            }
        }

        var options = buildOptions(chatProperties, null, toolDescriptors);

        var references = new LinkedHashMap<String, MReference>();
        aMessages.stream() //
                .flatMap(msg -> msg.references().stream()) //
                .forEach(r -> references.put(r.id(), r));

        // Send initial message with the assistant nickname and the references
        recordAndStreamMessage(responseId, newMessage(responseId) //
                .withReferences(references.values()) //
                .notDone() //
                .build());

        // Generate the actual response. Prefer streaming, but fall back to a plain (non-streaming)
        // exchange when the adapter does not declare STREAMING support.
        var startTime = currentTimeMillis();
        var firstTokenTime = new AtomicLong(0l);
        ChatResult response;
        if (adapterCapabilities.contains(STREAMING)) {
            response = chatClient.chatStream(endpoint(), toChatMessages(aMessages), options,
                    chunk -> {
                        firstTokenTime.compareAndSet(0l, currentTimeMillis());
                        recordAndStreamChunk(responseId, chunk);
                    });
        }
        else {
            // For a non-streaming exchange the entire response arrives at once, so there is no
            // meaningful time-to-first-token. Treat the delay as zero and attribute the full
            // wall-clock time to the duration below.
            firstTokenTime.compareAndSet(0l, currentTimeMillis());
            response = chatClient.chat(endpoint(), toChatMessages(aMessages), options);
        }
        var tokens = completionTokens(response);
        var endTime = currentTimeMillis();

        var toolCalls = new ArrayList<MToolCall>();
        if (isNotEmpty(response.toolCalls()) && !toolBindings.isEmpty()) {
            for (var call : response.toolCalls()) {
                var binding = toolBindings.get(call.name());
                if (binding == null) {
                    throw new ToolNotFoundException(call.name());
                }

                toolCalls.add(MToolCall.builder() //
                        .withId(call.id()) //
                        .withActor(binding.actor()) //
                        .withInstance(binding.service()) //
                        .withName(call.name()) //
                        .withMethod(binding.method()) //
                        .withArguments(toArgumentMap(call.arguments())) //
                        .withStop(binding.stop()) //
                        .build());
            }
        }

        // Send a final and complete message also including final metrics
        var responseMessageBuilder = newMessage(responseId) //
                .withContent(response.message().content()) //
                .withThinking(response.message().thinking()) //
                .withPerformance(MPerformanceMetrics.builder() //
                        .withDelay(firstTokenTime.get() - startTime) //
                        .withDuration(endTime - firstTokenTime.get()) //
                        .withTokens(tokens) //
                        .build()) //
                // Include all references in the final message again just to be sure
                .withReferences(references.values()) //
                .withToolCalls(toolCalls);

        return MChatResponse.builder() //
                .withMessage(responseMessageBuilder.build()) //
                .build();
    }

    private String summarizeThinking(MChatMessage aMessage)
    {
        var prompt = """
                Role: You are a technical labeler. Your job is to summarize a block of AI reasoning into a single, punchy "Action Header."

                Input: A raw text block of an AI's internal thought process.
                Output: A single phrase (2-4 words) summarizing the primary cognitive action taken in that block.

                Constraints:
                1. Format: [Past Tense Verb] + [Noun/Object]
                2. Length: Maximum 5 words.
                3. Tone: Professional, clinical, and precise.
                4. Output specific text ONLY. No explanations, no quotes.

                Examples:
                - "I need to look at the user's history to see if they mentioned Python before..." -> Label: Checked user context
                - "The search results are contradictory. Source A says X, but Source B says Y..." -> Label: Evaluated conflicting data
                - "Okay, the user wants a poem. I should focus on AABB rhyme scheme..." -> Label: Planned creative approach
                - "Wait, I made a mistake in the calculation. 5*5 is 25, not 20." -> Label: Corrected calculation error

                Task:
                Label the following thought block:
                """;

        try {
            var message = MTextMessage.builder() //
                    .withRole(USER) //
                    .withContent(prompt + "\"\"\"\n" + aMessage.thinking() + "\n\"\"\"\n") //
                    .build();
            var options = buildOptions(properties.getChat(), null, emptyList());
            var summaryResponse = chatClient.chat(endpoint(), toChatMessages(asList(message)),
                    options);

            return summaryResponse.message().content();
        }
        catch (IOException e) {
            LOG.error("Unable to summarize thinking", e);
        }

        return "";
    }

    private List<ChatMessage> toChatMessages(List<? extends MChatMessage> aMessages)
    {
        return aMessages.stream() //
                .map(this::toChatMessage) //
                .toList();
    }

    private ChatMessage toChatMessage(MChatMessage aMsg)
    {
        // OpenAI/Azure require the provider-assigned tool-call id to be echoed back on both the
        // assistant message (ToolCall.id()) and the TOOL-role result message
        // (ChatMessage.toolCallId) so the model can correlate a result to its originating call.
        // Ollama ignores the id and matches positionally, so passing it through is harmless there.
        List<ToolCall> toolCalls = emptyList();
        if (isNotEmpty(aMsg.toolCalls())) {
            toolCalls = aMsg.toolCalls().stream() //
                    .map(tc -> new ToolCall(tc.id(), tc.name(),
                            JSONUtil.getObjectMapper().valueToTree(tc.arguments()))) //
                    .toList();
        }

        // For a TOOL-role result message, echo back the id of the call it answers.
        var toolCallId = aMsg instanceof MCallResponse<?> callResponse ? callResponse.toolCallId()
                : null;

        return new ChatMessage(roleOf(aMsg.role()), aMsg.textRepresentation(), aMsg.thinking(),
                toolCallId, toolCalls);
    }

    private static ChatMessage.Role roleOf(String aRole)
    {
        return switch (aRole) {
        case SYSTEM -> ChatMessage.Role.SYSTEM;
        case USER -> ChatMessage.Role.USER;
        case TOOL -> ChatMessage.Role.TOOL;
        default -> ChatMessage.Role.ASSISTANT;
        };
    }

    private LlmEndpoint endpoint()
    {
        return new LlmEndpoint(chatClient.getId(), properties.getChatUrl(),
                properties.getChat().getModel(), apiKeyAuth(properties.getChatApiKey()));
    }

    private ChatOptions buildOptions(AssistantChatProperties chatProperties, JsonNode aJsonSchema,
            List<ToolDescriptor> aTools)
    {
        var options = new LinkedHashMap<String, Object>();

        // Provider-specific escape hatch: explicit options override the typed settings.
        if (chatProperties.getOptions() != null) {
            options.putAll(chatProperties.getOptions());
        }

        return ChatOptions.builder() //
                .withJsonSchema(aJsonSchema) //
                .withTools(aTools) //
                .withOptions(options) //
                .withTemperature(chatProperties.getTemperature()) //
                .withTopP(chatProperties.getTopP()) //
                .withContextLength(chatProperties.getContextLength()) //
                .withTopK(chatProperties.getTopK()) //
                .withRepeatPenalty(chatProperties.getRepeatPenalty()) //
                .build();
    }

    /**
     * Derives the provider-neutral {@link ToolDescriptor}s sent to the model together with a
     * name-keyed map of {@link ToolBinding}s used to reconstruct the {@link MToolCall} (actor,
     * target instance/method, stop flag) once the model picks a tool — the neutral {@link ToolCall}
     * only carries name and arguments.
     */
    private void collectTools(List<ToolDescriptor> aDescriptors, Map<String, ToolBinding> aBindings)
    {
        for (var library : tools) {
            for (var method : getMethodsListWithAnnotation(library.getClass(), Tool.class, true,
                    true)) {
                method.setAccessible(true);
                aDescriptors.add(ToolDescriptor.fromMethod(method));
                aBindings.put(getFunctionName(method), new ToolBinding(
                        getFunctionActor(method).orElse(null), library, method, getStop(method)));
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> toArgumentMap(JsonNode aArguments)
    {
        if (aArguments == null || aArguments.isNull()) {
            return emptyMap();
        }

        return JSONUtil.getObjectMapper().convertValue(aArguments, Map.class);
    }

    private static int completionTokens(ChatResult aResult)
    {
        var usage = aResult.usage();
        if (usage != null && usage.completionTokens() != null) {
            return usage.completionTokens();
        }
        return 0;
    }

    private record ToolBinding(String actor, Object service, Method method, boolean stop) {}

    public <T> MCallResponse<T> call(Class<T> aResult, List<MTextMessage> aMessages)
        throws IOException
    {
        var schema = generator.generateSchema(aResult);

        var responseId = UUID.randomUUID();
        var chatProperties = properties.getChat();

        var options = buildOptions(chatProperties, schema, emptyList());

        var references = new LinkedHashMap<String, MReference>();
        aMessages.stream() //
                .flatMap(msg -> msg.references().stream()) //
                .forEach(r -> references.put(r.id(), r));

        // Generate the actual response
        var startTime = currentTimeMillis();
        var response = chatClient.chat(endpoint(), toChatMessages(aMessages), options);
        var tokens = completionTokens(response);
        var endTime = currentTimeMillis();

        var payload = JSONUtil.fromJsonString(aResult, response.message().content());

        // Send a final and complete message also including final metrics
        return MCallResponse.builder(aResult) //
                .withId(responseId) //
                .withActor(properties.getNickname()) //
                .withRole(ASSISTANT) //
                .withPayload(payload) //
                .withPerformance(MPerformanceMetrics.builder() //
                        .withDuration(endTime - startTime) //
                        .withTokens(tokens) //
                        .build()) //
                // Include all references in the final message again just to be sure
                .withReferences(references.values()) //
                .build();
    }

    private void recordAndStreamMessage(UUID aResponseId, MChatMessage aMessage)
    {
        var message = aMessage;
        if (properties.isSummarizeThoughts() && message instanceof MTextMessage textMessage
                && textMessage.done() && isNotBlank(textMessage.thinking())) {
            message = textMessage.withThinkingSummary(summarizeThinking(aMessage));
        }

        memory.recordMessage(message);

        if (messageStreamHandler != null) {
            // When the message is done, we send it without content because the content
            // should already have been streamed before. So we only send the final "done" signal.
            if (message instanceof MTextMessage textMessage && textMessage.done()) {
                message = textMessage.withoutContent();
            }
            messageStreamHandler.handleMessage(sessionOwner.getUsername(), project, aResponseId,
                    message);
        }
    }

    private void recordAndStreamChunk(UUID aResponseId, ChatChunk aChunk)
    {
        if (isEmpty(aChunk.contentDelta()) && isEmpty(aChunk.thinkingDelta())) {
            return;
        }

        var message = newMessage(aResponseId) //
                .withContent(aChunk.contentDelta()) //
                .withThinking(aChunk.thinkingDelta()) //
                .notDone() //
                .build();

        recordAndStreamMessage(aResponseId, message);
    }

    private Builder newMessage(UUID responseId)
    {
        return MTextMessage.builder() //
                .withId(responseId) //
                .withActor(properties.getNickname()) //
                .withRole(ASSISTANT);
    }

    MChatMessage callTool(User aSessionOwner, Project aProject, SourceDocument aDocument,
            String aDataOwner, MChatMessage aContext, MToolCall call)
    {
        try {
            var result = call.invoke(aSessionOwner, aProject, aDocument, aDataOwner,
                    commandDispatcher);

            if (result instanceof MCallResponse.Builder responseBuilder) {
                responseBuilder //
                        .withRole(TOOL) //
                        .withToolCall(call);
                return responseBuilder.build();
            }

            return MCallResponse.builder(Object.class) //
                    .withActor(defaultIfBlank(call.actor(), "Tool")) //
                    .withRole(TOOL) //
                    .withToolCall(call) //
                    .withPayload(result) //
                    .build();
        }
        catch (Exception e) {
            LOG.error("Error calling tool", e);
            return MTextMessage.builder() //
                    .withActor("Error").withRole(SYSTEM) //
                    .withContent("Error: " + e.getMessage()) //
                    .build();
        }
    }

    /**
     * Runs the agent loop, processing the given message and managing conversation state.
     * <p>
     * The loop may repeat multiple times if the agent determines that further tool calls are
     * required to fulfill the user's request. Each iteration may result in tool calls, and the loop
     * will continue until no further tool calls are needed or the repeat limit is reached.
     * <p>
     * Tool calls are handled by invoking the appropriate tool and recording the result in the
     * conversation history. The repeat limit prevents infinite loops by capping the number of
     * consecutive tool call iterations.
     *
     * @param aDocument
     *            the source document associated with the conversation
     * @param aDataOwner
     *            the owner of the annotations
     * @param aMessage
     *            the (user) message triggering the loop
     * @throws IOException
     *             if an I/O error occurs during processing
     */
    public void loop(SourceDocument aDocument, String aDataOwner, MTextMessage aMessage)
        throws IOException
    {
        var conversationMessages = memory.getInternalChatHistory();

        // Recording the message only here so it does not yet appear in the initial conversation
        // messages
        recordAndSendMessage(aMessage);
        getEphemeralMessages().forEach(this::recordAndSendMessage);

        var headMessage = aMessage;

        UUID responseId = null;
        var repeat = false;
        var repeatCount = 0;
        var repeatMax = MAX_REPEAT;
        var accumulatedReferences = new ArrayList<MReference>();
        LOG.debug("Start of turn");
        do {
            repeat = false;

            var recentConversation = limitConversationToContextLength(encoding, getSystemMessages(),
                    getEphemeralMessages(), conversationMessages, headMessage,
                    properties.getChat().getContextLength());

            MChatResponse response = null;
            try {
                response = turn(recentConversation, responseId);
            }
            catch (ToolNotFoundException e) {
                repeat = true;
                recordAndStreamMessage(responseId, MErrorMessage.builder() //
                        .withId(responseId) // reuse pending message UUID
                        .withContent("Error: " + e.getMessage()) //
                        .build());
                responseId = null;
            }

            if (response != null) {
                // If the message we started rendering has no content yet, we re-use the message ID
                // for the next message.
                if (isBlank(response.message().content())
                        && response.message().toolCalls().isEmpty()) {
                    responseId = response.message().id();
                }
                else {
                    // If we have any accumulated references from the tool calls, we need
                    // to inject them here so they get stored/dispatched
                    var msg = response.message();
                    msg = msg.appendReferences(accumulatedReferences);

                    // Recording final message without content because the content has already
                    // been streamed before. This is really only to mark the message as done.
                    recordAndStreamMessage(responseId, msg);
                    accumulatedReferences.clear();
                }

                if (!response.message().toolCalls().isEmpty()) {
                    for (var call : response.message().toolCalls()) {
                        var msg = callTool(sessionOwner, project, aDocument, aDataOwner,
                                response.message(), call);
                        if (msg.references() != null) {
                            accumulatedReferences.addAll(msg.references());
                        }

                        recordAndStreamMessage(responseId, msg);
                        repeat |= !call.stop();
                    }
                }
            }

            // Consume the user message so it does not stay at conversation head
            headMessage = null;
            conversationMessages = memory.getInternalChatHistory();

            if (repeat) {
                LOG.debug("Continuing turn");
                repeatCount++;
            }

            if (repeatCount >= repeatMax) {
                // TODO Have some mechanism to allow the user to continue the churn
                LOG.debug("Emergency break");
                repeat = false;
                recordAndSendMessage(MTextMessage.builder() //
                        .withId(responseId) // if null builder sets ID
                        .withRole(ASSISTANT) //
                        .withContent("I have worked on this for a while. Should I continue?") //
                        .build());
            }
        }
        while (repeat);

        LOG.debug("End of turn");
    }

    private List<MChatMessage> limitConversationToContextLength(Encoding aEncoding,
            List<MTextMessage> aSystemMessages, List<? extends MChatMessage> aEphemeralMessages,
            List<? extends MChatMessage> aRecentMessages, MTextMessage aLatestUserMessage,
            int aContextLength)
        throws IOException
    {
        var limit = floorDiv(aContextLength * CONTEXT_LENGTH_SAFETY_PERCENTAGE, 100);

        var headMessages = new ArrayList<MChatMessage>();
        var tailMessages = new LinkedList<MChatMessage>();

        var totalMessages = aSystemMessages.size() + aEphemeralMessages.size()
                + aRecentMessages.size() + 1;
        var allTokens = 0;
        var systemTokens = 0;
        var recentTokens = 0;
        var ephemeralTokens = 0;

        // System prompts from the start as context limit allows
        var systemMsgIterator = aSystemMessages.iterator();

        while (systemMsgIterator.hasNext() && allTokens < limit) {
            var msg = systemMsgIterator.next();
            if (SYSTEM.equals(msg.role())) {
                var msgTokens = aEncoding.countTokensOrdinary(msg.content());
                if (allTokens + msgTokens > limit) {
                    LOG.trace("System message exceeds remaining token limit ({}): [{}]", msgTokens,
                            msg.content());
                    continue;
                }

                allTokens += msgTokens;
                systemTokens += msgTokens;
                headMessages.add(msg);
            }
        }

        // Unconditionally the latest user message
        if (aLatestUserMessage != null) {
            var latestUserMsgTokens = aEncoding.countTokensOrdinary(aLatestUserMessage.content());
            recentTokens += latestUserMsgTokens;
            allTokens += latestUserMsgTokens;
            tailMessages.addLast(aLatestUserMessage);
        }

        // Add ephemeral messages as context limit allows
        var ephemeralMsgIterator = aEphemeralMessages.listIterator(aEphemeralMessages.size());
        while (ephemeralMsgIterator.hasPrevious() && allTokens < limit) {
            var msg = ephemeralMsgIterator.previous();
            var textRepresentation = msg.textRepresentation();
            var msgTokens = aEncoding.countTokensOrdinary(textRepresentation);
            if (allTokens + msgTokens > limit) {
                LOG.trace("Ephemeral message exceeds remaining token limit ({}): [{}]", msgTokens,
                        textRepresentation);
                continue;
            }

            allTokens += msgTokens;
            ephemeralTokens += msgTokens;
            tailMessages.addFirst(msg);
        }

        // Add most recent user/assistant conversation as context limit allows
        var recentMsgIterator = aRecentMessages.listIterator(aRecentMessages.size());
        while (recentMsgIterator.hasPrevious() && allTokens < limit) {
            var msg = recentMsgIterator.previous();
            var textRepresentation = msg.textRepresentation();
            var msgTokens = aEncoding.countTokensOrdinary(textRepresentation);
            if (allTokens + msgTokens > limit) {
                break;
            }

            allTokens += msgTokens;
            recentTokens += msgTokens;
            tailMessages.addFirst(msg);
        }

        var allMessages = new ArrayList<>(headMessages);
        allMessages.addAll(tailMessages);

        LOG.debug(
                "Reduced from {} to {} messages with a total of {} / {} tokens (system: {}, ephemeral: {}, recent: {} )",
                totalMessages, headMessages.size() + tailMessages.size(), allTokens, limit,
                systemTokens, ephemeralTokens, recentTokens);

        return allMessages;
    }

    public void setIgnoreMemory(boolean aIgnoreMemory)
    {
        ignoreMemory = aIgnoreMemory;
    }

    public boolean isIgnoreMemory()
    {
        return ignoreMemory;
    }
}
