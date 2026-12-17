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
package org.eclipse.inception.log.adapter;

import static de.tudarmstadt.ukp.clarin.webanno.model.AnchoringMode.TOKENS;
import static de.tudarmstadt.ukp.clarin.webanno.model.OverlapMode.STACKING_ONLY;
import static org.apache.uima.cas.CAS.TYPE_NAME_ANNOTATION;
import static org.apache.uima.cas.CAS.TYPE_NAME_STRING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.inception.support.json.JSONUtil.toPrettyJsonString;

import java.time.Instant;

import org.apache.uima.fit.factory.CasFactory;
import org.apache.uima.resource.metadata.impl.TypeSystemDescription_impl;
import org.eclipse.inception.log.adapter.FeatureValueUpdatedEventAdapter;
import org.eclipse.inception.log.exporter.ExportedLoggedEvent;
import org.eclipse.inception.log.model.LoggedEventEntity;
import org.eclipse.inception.support.WebAnnoConst;
import org.junit.jupiter.api.Test;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationLayer;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.annotation.events.FeatureValueUpdatedEvent;

public class FeatureValueUpdatedEventAdapterTest
{
    @Test
    public void thatJsonRepresentationIsComplete() throws Exception
    {
        var tsd = new TypeSystemDescription_impl();
        var typeDesc = tsd.addType("customType", "desc", TYPE_NAME_ANNOTATION);
        var featDesc = typeDesc.addFeature("value", "desc", TYPE_NAME_STRING);

        var project = new Project("test-project");
        project.setId(1l);
        var doc = new SourceDocument("document name", project, "format");
        doc.setId(2l);
        var layer = new AnnotationLayer(typeDesc.getName(), typeDesc.getDescription(),
                WebAnnoConst.SPAN_TYPE, project, false, TOKENS, STACKING_ONLY);
        var feat = new AnnotationFeature(project, layer, featDesc.getName(),
                featDesc.getDescription(), TYPE_NAME_STRING);

        var cas = CasFactory.createCas(tsd);
        var fs = cas.createAnnotation(cas.getTypeSystem().getType(typeDesc.getName()), 0, 10);
        cas.addFsToIndexes(fs);

        var event = new FeatureValueUpdatedEvent(getClass(), doc, "user", layer, fs, feat,
                "new-value", "old-value");

        var sut = new FeatureValueUpdatedEventAdapter();

        var loggedEvent = (LoggedEventEntity) sut.toLoggedEvent(event);
        loggedEvent.setId(1l);
        loggedEvent.setCreated(Instant.ofEpochMilli(1234567l));

        var exportedEvent = ExportedLoggedEvent.fromLoggedEvent(doc.getName(), loggedEvent);

        // @formatter:off
        assertThat(toPrettyJsonString(exportedEvent)).isEqualToNormalizingNewlines("""
            {
              "annotator" : "user",
              "created" : 1234567,
              "details" : {"feature":"value","value":"new-value","previousValue":"old-value","annotation":{"addr":2,"begin":0,"end":10,"type":"customType"}},
              "document_name" : "document name",
              "event" : "FeatureValueUpdatedEvent",
              "id" : 1,
              "user" : "<SYSTEM>"
            }""");
        // @formatter:on
    }
}
