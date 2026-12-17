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
package de.tudarmstadt.ukp.clarin.webanno.webapp.remoteapi.webhooks;

import static de.tudarmstadt.ukp.clarin.webanno.webapp.remoteapi.webhooks.WebhookDriver.X_AERO_NOTIFICATION;
import static de.tudarmstadt.ukp.clarin.webanno.webapp.remoteapi.webhooks.WebhookService.ANNOTATION_STATE;
import static de.tudarmstadt.ukp.clarin.webanno.webapp.remoteapi.webhooks.WebhookService.DOCUMENT_STATE;
import static de.tudarmstadt.ukp.clarin.webanno.webapp.remoteapi.webhooks.WebhookService.PROJECT_STATE;
import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

import java.lang.invoke.MethodHandles;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.tuple.Pair;
import org.eclipse.inception.security.config.SecurityAutoConfiguration;
import org.eclipse.inception.support.spring.ApplicationContextProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.restclient.autoconfigure.RestTemplateAutoConfiguration;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.tomcat.autoconfigure.servlet.TomcatServletWebServerAutoConfiguration;
import org.springframework.boot.webmvc.autoconfigure.DispatcherServletAutoConfiguration;
import org.springframework.boot.webmvc.autoconfigure.WebMvcAutoConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.ProjectState;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.webapp.remoteapi.config.RemoteApiAutoConfiguration;
import de.tudarmstadt.ukp.clarin.webanno.webapp.remoteapi.webhooks.WebhookServiceTest.TestService;
import de.tudarmstadt.ukp.clarin.webanno.webapp.remoteapi.webhooks.json.AnnotationStateChangeMessage;
import de.tudarmstadt.ukp.clarin.webanno.webapp.remoteapi.webhooks.json.DocumentStateChangeMessage;
import de.tudarmstadt.ukp.clarin.webanno.webapp.remoteapi.webhooks.json.ProjectStateChangeMessage;
import de.tudarmstadt.ukp.inception.documents.event.AnnotationStateChangeEvent;
import de.tudarmstadt.ukp.inception.documents.event.DocumentStateChangedEvent;
import de.tudarmstadt.ukp.inception.project.api.event.ProjectStateChangedEvent;

@SpringBootTest( //
        webEnvironment = RANDOM_PORT, //
        properties = { //
                // Not really used atm but if manage to set up a testing badssl via testcontainers,
                // it might come in useful.
                // "jdk.net.hosts.file=src/test/resources/hosts", //
                "server.address=127.0.0.1", //
                "spring.main.banner-mode=off" })
@ImportAutoConfiguration( //
        exclude = { //
                SecurityAutoConfiguration.class }, //
        classes = { //
                TomcatServletWebServerAutoConfiguration.class, //
                RestTemplateAutoConfiguration.class, //
                DispatcherServletAutoConfiguration.class, //
                WebMvcAutoConfiguration.class, //
                RemoteApiAutoConfiguration.class, //
                TestService.class })
@EntityScan({ //
        "org.eclipse.inception", //
        "de.tudarmstadt.ukp.inception", //
        "de.tudarmstadt.ukp.clarin.webanno" })
@AutoConfigureTestRestTemplate
public class WebhookServiceTest
{
    static @TempDir Path tempFolder;

    @DynamicPropertySource
    static void registerDynamicProperties(DynamicPropertyRegistry registry)
    {
        registry.add("repository.path", () -> tempFolder.toAbsolutePath().toString());
    }

    private final static Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private @LocalServerPort int port;
    private @Autowired ApplicationEventPublisher applicationEventPublisher;
    private @Autowired WebhooksConfiguration webhooksConfiguration;
    private @Autowired TestService testService;

    private Project project;
    private SourceDocument doc;
    private AnnotationDocument ann;

    private Webhook hook;

    @BeforeEach
    void setup()
    {
        testService.reset();

        hook = new Webhook();
        hook.setUrl("http://localhost:" + port + "/test/subscribe");
        hook.setEnabled(true);

        webhooksConfiguration.setGlobalHooks(asList(hook));

        project = Project.builder() //
                .withName("test") //
                .withSlug("test") //
                .withState(ProjectState.NEW) //
                .withId(1l) //
                .build();

        doc = SourceDocument.builder() //
                .withProject(project) //
                .withName("testDoc") //
                .withId(2l) //
                .withState(SourceDocumentState.ANNOTATION_IN_PROGRESS) //
                .build();

        ann = AnnotationDocument.builder() //
                .withName("testDoc") //
                .withProject(project) //
                .withUser("user") //
                .withId(3l) //
                .withDocument(doc) //
                .withState(AnnotationDocumentState.FINISHED) //
                .withAnnotatorState(AnnotationDocumentState.IN_PROGRESS) //
                .withAnnotatorComment("Test comment") //
                .build();
    }

    @Test
    public void thatProjectStateHookIsTriggered()
    {
        hook.setTopics(asList(PROJECT_STATE));

        var event = new ProjectStateChangedEvent(this, project, ProjectState.CURATION_FINISHED);
        applicationEventPublisher.publishEvent(event);

        assertThat(testService.projectStateChangeMsgs) //
                .extracting(Pair::getLeft) //
                .usingRecursiveFieldByFieldElementComparator() //
                .containsExactly(new ProjectStateChangeMessage(event));
    }

    @Test
    public void thatAnnotationStateHookIsTriggered()
    {
        hook.setTopics(asList(ANNOTATION_STATE));

        var event = new AnnotationStateChangeEvent(this, ann, AnnotationDocumentState.IN_PROGRESS);
        applicationEventPublisher.publishEvent(event);

        assertThat(testService.annStateChangeMsgs) //
                .extracting(Pair::getLeft) //
                .usingRecursiveFieldByFieldElementComparator() //
                .containsExactly(new AnnotationStateChangeMessage(event));
    }

    @Test
    public void thatDocumentStateHookIsTriggered()
    {
        hook.setTopics(asList(DOCUMENT_STATE));

        var event = new DocumentStateChangedEvent(this, doc, SourceDocumentState.NEW);
        applicationEventPublisher.publishEvent(event);

        assertThat(testService.docStateChangeMsgs) //
                .extracting(Pair::getLeft) //
                .usingRecursiveFieldByFieldElementComparator() //
                .containsExactly(new DocumentStateChangeMessage(event));
    }

    @Test
    public void thatTopicMappingWorks()
    {
        hook.setTopics(asList(DOCUMENT_STATE));
        hook.setRoutes(Map.of(DOCUMENT_STATE, "Alt" + DOCUMENT_STATE));

        var event = new DocumentStateChangedEvent(this, doc, SourceDocumentState.NEW);
        applicationEventPublisher.publishEvent(event);

        assertThat(testService.altDocStateChangeMsgs) //
                .extracting(Pair::getLeft) //
                .usingRecursiveFieldByFieldElementComparator() //
                .containsExactly(new DocumentStateChangeMessage(event));
    }

    @Test
    public void thatAuthHeaderIsSent()
    {
        var header = "Bearer";
        var headerValue = "MY-SECRET-TOKEN";

        hook.setTopics(asList(DOCUMENT_STATE));
        hook.setAuthHeader(header);
        hook.setAuthHeaderValue(headerValue);

        applicationEventPublisher
                .publishEvent(new DocumentStateChangedEvent(this, doc, SourceDocumentState.NEW));

        assertThat(testService.docStateChangeMsgs) //
                .extracting(Pair::getRight) //
                .extracting(httpHeaders -> httpHeaders.getOrEmpty(header)) //
                .containsExactly(asList(headerValue));
    }

    @Test
    public void thatDeliveryIsRetried()
    {
        webhooksConfiguration.setRetryCount(3);
        webhooksConfiguration.setRetryDelay(50);
        hook.setUrl("http://localhost:" + port + "/test/failFirstTime");
        hook.setTopics(asList(ANNOTATION_STATE));

        var event = new AnnotationStateChangeEvent(this, ann, AnnotationDocumentState.IN_PROGRESS);
        applicationEventPublisher.publishEvent(event);

        assertThat(testService.callCount).isEqualTo(2);

        assertThat(testService.annStateChangeMsgs) //
                .extracting(Pair::getLeft) //
                .usingRecursiveFieldByFieldElementComparator() //
                .containsExactly(new AnnotationStateChangeMessage(event));
    }

    @RequestMapping("/test")
    @Controller
    public static class TestService
    {
        private List<Pair<ProjectStateChangeMessage, HttpHeaders>> projectStateChangeMsgs = new ArrayList<>();
        private List<Pair<DocumentStateChangeMessage, HttpHeaders>> docStateChangeMsgs = new ArrayList<>();
        private List<Pair<AnnotationStateChangeMessage, HttpHeaders>> annStateChangeMsgs = new ArrayList<>();
        private List<Pair<DocumentStateChangeMessage, HttpHeaders>> altDocStateChangeMsgs = new ArrayList<>();
        private int callCount;

        public void reset()
        {
            projectStateChangeMsgs.clear();
            docStateChangeMsgs.clear();
            annStateChangeMsgs.clear();
            callCount = 0;
        }

        @PostMapping( //
                value = "/subscribe", //
                headers = X_AERO_NOTIFICATION + "=" + PROJECT_STATE, //
                consumes = APPLICATION_JSON_VALUE)
        public ResponseEntity<Void> onProjectStateEvent( //
                @RequestHeader HttpHeaders aHeaders, //
                @RequestBody ProjectStateChangeMessage aMsg)
            throws Exception
        {
            LOG.info("Received: {}", aMsg);
            projectStateChangeMsgs.add(Pair.of(aMsg, aHeaders));
            return ResponseEntity.ok().build();
        }

        @PostMapping( //
                value = "/subscribe", //
                headers = X_AERO_NOTIFICATION + "=" + DOCUMENT_STATE, //
                consumes = APPLICATION_JSON_VALUE)
        public ResponseEntity<Void> onDocumentStateEvent( //
                @RequestHeader HttpHeaders aHeaders, //
                @RequestBody DocumentStateChangeMessage aMsg)
            throws Exception
        {
            LOG.info("Received: {}", aMsg);
            docStateChangeMsgs.add(Pair.of(aMsg, aHeaders));
            return ResponseEntity.ok().build();
        }

        @PostMapping( //
                value = "/subscribe", //
                headers = X_AERO_NOTIFICATION + "=" + ANNOTATION_STATE, //
                consumes = APPLICATION_JSON_VALUE)
        public ResponseEntity<Void> onAnnotationStateEvent( //
                @RequestHeader HttpHeaders aHeaders, //
                @RequestBody AnnotationStateChangeMessage aMsg)
            throws Exception
        {
            LOG.info("Received: {}", aMsg);
            annStateChangeMsgs.add(Pair.of(aMsg, aHeaders));
            return ResponseEntity.ok().build();
        }

        @PostMapping( //
                value = "/subscribe", //
                headers = X_AERO_NOTIFICATION + "=Alt" + DOCUMENT_STATE, //
                consumes = APPLICATION_JSON_VALUE)
        public ResponseEntity<Void> onRawEvent( //
                @RequestHeader HttpHeaders aHeaders, //
                @RequestBody DocumentStateChangeMessage aMsg)
            throws Exception
        {
            LOG.info("Received: {}", aMsg);
            altDocStateChangeMsgs.add(Pair.of(aMsg, aHeaders));
            return ResponseEntity.ok().build();
        }

        @PostMapping( //
                value = "/failFirstTime", //
                headers = X_AERO_NOTIFICATION + "=" + ANNOTATION_STATE, //
                consumes = APPLICATION_JSON_VALUE)
        public ResponseEntity<Void> failFirstTime( //
                @RequestHeader HttpHeaders aHeaders, //
                @RequestBody AnnotationStateChangeMessage aMsg)
            throws Exception
        {
            callCount++;

            if (callCount == 1) {
                return ResponseEntity.internalServerError().build();
            }

            annStateChangeMsgs.add(Pair.of(aMsg, aHeaders));
            return ResponseEntity.ok().build();
        }
    }

    @Configuration
    public static class TestContext
    {
        @Bean
        public ApplicationContextProvider contextProvider()
        {
            return new ApplicationContextProvider();
        }
    }
}
