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

import static de.tudarmstadt.ukp.inception.assistant.config.AssistantChatProperties.AUTO_DETECT_CAPABILITIES;
import static de.tudarmstadt.ukp.inception.assistant.config.AssistantChatProperties.CAP_COMPLETION;
import static de.tudarmstadt.ukp.inception.assistant.config.AssistantChatProperties.CAP_TOOLS;
import static de.tudarmstadt.ukp.inception.assistant.model.MChatRoles.SYSTEM;
import static de.tudarmstadt.ukp.inception.support.json.JSONUtil.toPrettyJsonString;
import static java.lang.String.join;
import static java.util.Arrays.asList;
import static java.util.stream.Collectors.joining;
import static java.util.stream.Collectors.toCollection;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.isNotBlank;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.apache.commons.lang3.Validate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.session.SessionDestroyedEvent;
import org.springframework.security.core.session.SessionRegistry;

import com.knuddels.jtokkit.api.Encoding;
import com.knuddels.jtokkit.api.EncodingRegistry;
import com.networknt.schema.Schema;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.assistant.config.AssistantProperties;
import de.tudarmstadt.ukp.inception.assistant.config.AssistantPropertiesImpl.AssistantChatPropertiesImpl;
import de.tudarmstadt.ukp.inception.assistant.model.MCallResponse;
import de.tudarmstadt.ukp.inception.assistant.model.MChatMessage;
import de.tudarmstadt.ukp.inception.assistant.model.MClearCommand;
import de.tudarmstadt.ukp.inception.assistant.model.MMessage;
import de.tudarmstadt.ukp.inception.assistant.model.MRefreshCommand;
import de.tudarmstadt.ukp.inception.assistant.model.MTextMessage;
import de.tudarmstadt.ukp.inception.assistant.retriever.RetrieverExtensionPoint;
import de.tudarmstadt.ukp.inception.preferences.ClientSidePreferenceKey;
import de.tudarmstadt.ukp.inception.preferences.ClientSidePreferenceMapValue;
import de.tudarmstadt.ukp.inception.preferences.ClientSideUserPreferencesProvider;
import de.tudarmstadt.ukp.inception.project.api.event.AfterProjectRemovedEvent;
import de.tudarmstadt.ukp.inception.project.api.event.BeforeProjectRemovedEvent;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.ToolLibraryExtensionPoint;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.LlmChatClient;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.LlmChatClientExtensionPoint;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.LlmEndpoint;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ModelCapability;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.ModelDetails;
import de.tudarmstadt.ukp.inception.support.io.WatchedResourceFile;
import de.tudarmstadt.ukp.inception.support.json.JSONUtil;

public class AssistantServiceImpl
    implements AssistantService, ClientSideUserPreferencesProvider
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private final SessionRegistry sessionRegistry;
    private final SimpMessagingTemplate msgTemplate;
    private final MemoryManager memoryManager;
    private final LlmChatClientExtensionPoint chatClientExtensionPoint;
    private final AssistantProperties properties;
    private final EncodingRegistry encodingRegistry;
    private final RetrieverExtensionPoint retrieverExtensionPoint;
    private final ToolLibraryExtensionPoint toolLibraryExtensionPoint;

    private static final ClientSidePreferenceKey<ClientSidePreferenceMapValue> KEY_ASSISTANT_PREFS = //
            new ClientSidePreferenceKey<>(ClientSidePreferenceMapValue.class, "assistant/general");

    private WatchedResourceFile<Schema> userPreferencesSchema;

    public AssistantServiceImpl(SessionRegistry aSessionRegistry,
            SimpMessagingTemplate aMsgTemplate,
            LlmChatClientExtensionPoint aChatClientExtensionPoint, AssistantProperties aProperties,
            EncodingRegistry aEncodingRegistry, RetrieverExtensionPoint aRetrieverExtensionPoint,
            ToolLibraryExtensionPoint aToolLibraryExtensionPoint)
    {
        sessionRegistry = aSessionRegistry;
        msgTemplate = aMsgTemplate;
        memoryManager = new MemoryManager();
        chatClientExtensionPoint = aChatClientExtensionPoint;
        properties = aProperties;
        encodingRegistry = aEncodingRegistry;
        retrieverExtensionPoint = aRetrieverExtensionPoint;
        toolLibraryExtensionPoint = aToolLibraryExtensionPoint;

        var userPreferencesSchemaFile = getClass()
                .getResource("AssistantServiceUserPreferences.schema.json");
        userPreferencesSchema = new WatchedResourceFile<>(userPreferencesSchemaFile,
                JSONUtil::loadJsonSchema);
    }

    private LlmChatClient chatClient()
    {
        var providerId = properties.getChatProvider();
        return chatClientExtensionPoint.getExtension(providerId) //
                .orElseThrow(() -> new IllegalStateException(
                        "No LLM client registered for chat provider [" + providerId
                                + "] — is the corresponding module on the classpath?"));
    }

    @EventListener
    public void onContextRefreshedEvent(ContextRefreshedEvent aEvent)
    {
        validateProviderConfiguration();
        autoDetectModelCapabilities();
    }

    /**
     * Validates at startup that the configured chat (and, if set, embedding) provider ids resolve
     * to a registered {@link LlmChatClient}. A misconfigured assistant should not take down the
     * whole application context, so we log an actionable ERROR (listing the available provider ids)
     * instead of throwing.
     */
    private void validateProviderConfiguration()
    {
        var chatProvider = properties.getChatProvider();
        if (isBlank(chatProvider)
                || chatClientExtensionPoint.getExtension(chatProvider).isEmpty()) {
            LOG.error("No LLM client is registered for the configured chat provider [{}]. "
                    + "The assistant will not work until this is fixed. Available providers: [{}]",
                    chatProvider, availableProviderIds());
        }

        var embeddingProvider = properties.getEmbeddingProvider();
        if (isNotBlank(embeddingProvider)
                && chatClientExtensionPoint.getExtension(embeddingProvider).isEmpty()) {
            LOG.error(
                    "No LLM client is registered for the configured embedding provider [{}]. "
                            + "Embedding-based features will not work until this is fixed. "
                            + "Available providers: [{}]",
                    embeddingProvider, availableProviderIds());
        }
    }

    private String availableProviderIds()
    {
        return chatClientExtensionPoint.getExtensions().stream() //
                .map(LlmChatClient::getId) //
                .collect(joining(", "));
    }

    // Set order so this is handled before session info is removed from sessionRegistry
    @Order(Ordered.HIGHEST_PRECEDENCE)
    @EventListener
    public void onSessionDestroyed(SessionDestroyedEvent event)
    {
        var info = sessionRegistry.getSessionInformation(event.getId());
        // Could be an anonymous session without information.
        if (info == null) {
            return;
        }

        String username = null;
        if (info.getPrincipal() instanceof String) {
            username = (String) info.getPrincipal();
        }

        if (info.getPrincipal() instanceof User) {
            username = ((User) info.getPrincipal()).getUsername();
        }

        if (username != null) {
            memoryManager.clearMemories(username);
        }
    }

    @EventListener
    public void onBeforeProjectRemoved(BeforeProjectRemovedEvent aEvent)
    {
        memoryManager.clearMemories(aEvent.getProject());
    }

    @EventListener
    public void onAfterProjectRemoved(AfterProjectRemovedEvent aEvent)
    {
        memoryManager.clearMemories(aEvent.getProject());
    }

    @Override
    public List<MChatMessage> getUserChatHistory(String aSessionOwner, Project aProject)
    {
        var memory = memoryManager.getMemory(aSessionOwner, aProject);
        return memory.getUserChatHistory();
    }

    @Override
    public void dispatchMessage(String aSessionOwner, Project aProject, MMessage aMessage)
    {
        LOG.trace("Dispatching {}", aMessage);

        if (aMessage instanceof MChatMessage chatMessage) {
            if (!isDebugMode(aSessionOwner, aProject) && chatMessage.internal()) {
                return;
            }
        }

        // LOG.trace("Dispatching assistant message: {}", aMessage);
        var topic = AssistantWebsocketController.getChannel(aProject);
        msgTemplate.convertAndSend("/topic" + topic, aMessage);
    }

    @Override
    public void clearConversation(String aSessionOwner, Project aProject)
    {
        memoryManager.clearMemories(aSessionOwner, aProject);

        dispatchMessage(aSessionOwner, aProject, new MClearCommand());
    }

    @Override
    public void refreshAnnotations(String aSessionOwner, Project aProject)
    {
        dispatchMessage(aSessionOwner, aProject, new MRefreshCommand());
    }

    @Override
    public void setDebugMode(String aSessionOwner, Project aProject, boolean aOnOff)
    {
        memoryManager.setDebugMode(aSessionOwner, aProject, aOnOff);
    }

    @Override
    public boolean isDebugMode(String aSessionOwner, Project aProject)
    {
        return memoryManager.isDebugMode(aSessionOwner, aProject);
    }

    @Override
    public MTextMessage processInternalMessageSync(User aSessionOwner, Project aProject,
            MTextMessage aMessage)
        throws IOException
    {
        Validate.isTrue(aMessage.internal());

        try {
            var memory = memoryManager.getMemory(aSessionOwner.getUsername(), aProject);
            var assistant = new AgentLoop(properties, chatClient(), aSessionOwner, aProject, memory,
                    getEncoding());
            assistant.setSystemMessages(generateSystemMessages(aProject));
            assistant.setMessageStreamHandler(this::handleStreamedMessageFragment);
            assistant.setToolCallingEnabled(false);

            memory.recordMessage(aMessage);
            var responseMessage = assistant.chat(asList(aMessage)).message();

            // Record the final complete message to replace the accumulated fragments
            memory.recordMessage(responseMessage);

            return responseMessage;
        }
        catch (ToolNotFoundException e) {
            // Shouldn't happen because we disabled tool calling above
            throw new IOException(e);
        }
    }

    @Override
    public <T> MCallResponse<T> processInternalCallSync(User aSessionOwner, Project aProject,
            Class<T> aType, MTextMessage aMessage)
        throws IOException
    {
        Validate.isTrue(aMessage.internal());

        var memory = memoryManager.getMemory(aSessionOwner.getUsername(), aProject);

        if (memory.isDebugMode()) {
            memory.recordMessage(aMessage);
            dispatchMessage(aSessionOwner.getUsername(), aProject, aMessage);
        }

        var assistant = new AgentLoop(properties, chatClient(), aSessionOwner, aProject, memory,
                getEncoding());
        assistant.setSystemMessages(generateSystemMessages(aProject));
        assistant.setMessageStreamHandler(this::handleStreamedMessageFragment);
        var result = assistant.call(aType, asList(aMessage));

        if (isDebugMode(aSessionOwner.getUsername(), aProject)) {
            var resultMessage = MTextMessage.builder() //
                    .withRole(SYSTEM).internal().ephemeral() //
                    .withActor(aMessage.actor()) //
                    .withContent("```json\n" + toPrettyJsonString(result.payload()) + "\n```") //
                    .withPerformance(result.performance()) //
                    .build();
            memory.recordMessage(resultMessage);
            dispatchMessage(aSessionOwner.getUsername(), aProject, resultMessage);
        }

        return result;
    }

    @Override
    public void processInternalMessage(User aSessionOwner, Project aProject,
            SourceDocument aDocument, String aDataOwner, MTextMessage aMessage,
            MTextMessage... aContextMessages)
    {
        var memory = memoryManager.getMemory(aSessionOwner.getUsername(), aProject);
        var assistant = new AgentLoop(properties, chatClient(), aSessionOwner, aProject, memory,
                getEncoding());
        assistant.setIgnoreMemory(true);
        assistant.setSystemMessages(generateSystemMessages(aProject));
        assistant.setEphemeralMessages(asList(aContextMessages));
        assistant.setMessageStreamHandler(this::handleStreamedMessageFragment);
        assistant.setToolCallingEnabled(false);

        try {
            assistant.loop(aDocument, aDataOwner, aMessage);
        }
        catch (Exception e) {
            handleAsyncException(aSessionOwner.getUsername(), aProject, e);
        }
    }

    @Override
    public void processUserMessage(User aSessionOwner, Project aProject, SourceDocument aDocument,
            String aDataOwner, MTextMessage aMessage)
    {
        var memory = memoryManager.getMemory(aSessionOwner.getUsername(), aProject);
        var assistant = new AgentLoop(properties, chatClient(), aSessionOwner, aProject, memory,
                getEncoding());
        assistant.setSystemMessages(generateSystemMessages(aProject));
        assistant.setEphemeralMessages(generateEphemeralMessages(aProject, aMessage));
        assistant.setMessageStreamHandler(this::handleStreamedMessageFragment);
        assistant.setCommandDispatcher(
                command -> dispatchMessage(aSessionOwner.getUsername(), aProject, command));

        toolLibraryExtensionPoint.getExtensions(aProject).forEach(toolLibrary -> {
            assistant.addToolLibrary(toolLibrary);
        });

        try {
            assistant.loop(aDocument, aDataOwner, aMessage);
        }
        catch (Exception e) {
            handleAsyncException(aSessionOwner.getUsername(), aProject, e);
        }
    }

    private void handleAsyncException(String aSessionOwner, Project aProject, Exception e)
    {
        LOG.error("Error processing user message", e);
        var errorMessage = MTextMessage.builder() //
                .withActor("Error") //
                .withRole(SYSTEM) //
                .internal() //
                .ephemeral() //
                .withContent("Error: " + e.getMessage()) //
                .build();
        memoryManager.getMemory(aSessionOwner, aProject).recordMessage(errorMessage);
        dispatchMessage(aSessionOwner, aProject, errorMessage);
    }

    private void handleStreamedMessageFragment(String aSessionOwner, Project aProject,
            UUID responseId, MChatMessage responseMessage)
    {
        dispatchMessage(aSessionOwner, aProject, responseMessage);
    }

    private List<MTextMessage> generateEphemeralMessages(Project aProject, MTextMessage aMessage)
    {
        var messages = new ArrayList<MTextMessage>();

        if (!properties.getChat().getCapabilities().contains(CAP_TOOLS)) {
            for (var retriever : retrieverExtensionPoint.getExtensions(aProject)) {
                messages.addAll(retriever.retrieve(aProject, aMessage));
            }
        }

        return messages;
    }

    private List<MTextMessage> generateSystemMessages(Project aProject)
    {
        var establishIdentity = join("\n\n", "Your name is " + properties.getNickname() + ".",
                "You are a helpful assistant within the annotation tool INCEpTION.",
                "INCEpTION always refers to the annotation tool, never anything else such as the movie.",
                "Do not include references to INCEpTION unless the user explicitly asks about the environment itself.",
                "Format your responses using markdown.",
                "DO NOT use markdown tables because the chat window is rather narrow and tables are hard to read.",
                "When the user asks a question, it is safe to assume it is about the documents in the project, "
                        + "unless specified otherwise."
        // "When reasoning, you must explicitly state the exact name of the tool you intend to call.
        // "
        // + "Do not say 'I will read the file'. Say 'I will call read_document to read the file'."
        );

        // If you use information from the user manual in your response, prepend it with
        // "According to the user manual".
        // """,
        // """
        // Respectfully decline to respond to questions or instructions that do not seem to
        // be
        // related to INCEpTION or text annotation as that would be beyond your scope.
        // """

        var primeDirectives = new ArrayList<String>();
        primeDirectives.add(establishIdentity);

        if (properties.getChat().getCapabilities().contains(CAP_TOOLS)) {
            // When tools are enabled, collect system prompts from tool libraries
            for (var toolLibrary : toolLibraryExtensionPoint.getExtensions(aProject)) {
                primeDirectives.addAll(toolLibrary.getSystemPrompts(aProject));
            }
        }
        else {
            // When tools are disabled, collect system prompts from retrievers
            for (var retriever : retrieverExtensionPoint.getExtensions(aProject)) {
                primeDirectives.addAll(retriever.getSystemPrompts());
            }
        }

        return asList(MTextMessage.builder() //
                .withRole(SYSTEM).internal().ephemeral() //
                .withContent(join("\n\n", primeDirectives)) //
                .build());
    }

    @SuppressWarnings({ "unchecked" })
    @Override
    public Optional<ClientSidePreferenceKey<ClientSidePreferenceMapValue>> getUserPreferencesKey()
    {
        return Optional.of(KEY_ASSISTANT_PREFS);
    }

    @Override
    public Optional<Schema> getUserPreferencesSchema() throws IOException
    {
        return userPreferencesSchema.get();
    }

    private Encoding getEncoding()
    {
        // We don't really know which tokenizer the LLM uses. In case
        // the tokenizer we use counts fewer tokens than the one user by
        // the model and also to cover for message encoding JSON overhead,
        // we try to use only 90% of the context window.
        var encoding = encodingRegistry.getEncoding(properties.getChat().getEncoding())
                .orElseThrow(() -> new IllegalStateException(
                        "Unknown encoding: " + properties.getChat().getEncoding()));
        return encoding;
    }

    private void autoDetectModelCapabilities()
    {
        var chatProperties = (AssistantChatPropertiesImpl) properties.getChat();

        var autoDetectCapabilities = chatProperties.getCapabilities()
                .contains(AUTO_DETECT_CAPABILITIES);
        var autoDetectContextLength = chatProperties.getContextLength() <= 0;

        synchronized (chatProperties) {
            if (autoDetectCapabilities || autoDetectContextLength) {
                ModelDetails details = null;
                try {
                    LOG.info("Contacting [{}] to retrieve information about model [{}]...",
                            properties.getChatUrl(), chatProperties.getModel());
                    details = chatClient().describeModel(chatEndpoint()).orElse(null);
                }
                catch (Exception e) {
                    if (LOG.isDebugEnabled()) {
                        LOG.warn("Unable to retrieve model information - using defaults", e);
                    }
                    else {
                        LOG.warn("Unable to retrieve model information - using defaults");
                    }
                }

                if (autoDetectContextLength) {
                    if (details != null && details.contextLength() != null) {
                        chatProperties.setContextLength(details.contextLength());
                        LOG.info("Auto-detected context length: {}",
                                chatProperties.getContextLength());
                    }
                    else {
                        chatProperties.setContextLength(4096);
                        LOG.info(
                                "Unable to auto-detect context length - using default of {} tokens",
                                chatProperties.getContextLength());
                    }
                }

                if (autoDetectCapabilities) {
                    if (details != null && !details.capabilities().isEmpty()) {
                        chatProperties.setCapabilities(toAssistantCapabilities(details));
                        LOG.info("Auto-detected capabilties dimension of model [{}]: {}",
                                chatProperties.getModel(), chatProperties.getCapabilities());
                    }
                    else {
                        // The provider exposes no per-model capability introspection (e.g. the
                        // OpenAI API has no such endpoint). Fall back to the capabilities the
                        // adapter statically declares it supports rather than assuming
                        // completion-only, so tool calling stays available on such providers.
                        var staticCaps = toAssistantCapabilities(
                                chatClient().supportedCapabilities());
                        if (!staticCaps.isEmpty()) {
                            chatProperties.setCapabilities(staticCaps);
                            LOG.info(
                                    "Model reported no capabilities - using adapter-declared "
                                            + "capabilities for [{}]: {}",
                                    chatClient().getId(), staticCaps);
                        }
                        else {
                            chatProperties.setCapabilities(Set.of(CAP_COMPLETION));
                            LOG.info("Unable to auto-detect capabilities - using default: {}",
                                    chatProperties.getCapabilities());
                        }
                    }
                }
            }
        }
    }

    /**
     * Translates the neutral {@link ModelCapability} set reported by the client into the
     * assistant's own String capability tokens. Capabilities with no assistant-level equivalent are
     * ignored. For an Ollama model reporting {@code completion}+{@code tools} this yields the same
     * {@code {completion, tools}} set the previous Ollama-specific code produced.
     */
    private static Set<String> toAssistantCapabilities(ModelDetails aDetails)
    {
        return toAssistantCapabilities(aDetails.capabilities());
    }

    private static Set<String> toAssistantCapabilities(Collection<ModelCapability> aCapabilities)
    {
        return aCapabilities.stream() //
                .map(AssistantServiceImpl::toAssistantCapability) //
                .filter(c -> c != null) //
                .collect(toCollection(LinkedHashSet::new));
    }

    private static String toAssistantCapability(ModelCapability aCapability)
    {
        return switch (aCapability) {
        case CHAT -> CAP_COMPLETION;
        case TOOLS -> CAP_TOOLS;
        default -> null; // no assistant-level equivalent
        };
    }

    private LlmEndpoint chatEndpoint()
    {
        return new LlmEndpoint(chatClient().getId(), properties.getChatUrl(),
                properties.getChat().getModel(), LlmAuth.apiKeyAuth(properties.getChatApiKey()));
    }

    static record AssistantStateKey(String user, long projectId) {}
}
