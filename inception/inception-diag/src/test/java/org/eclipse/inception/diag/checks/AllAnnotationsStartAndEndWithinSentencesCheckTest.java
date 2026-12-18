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
package org.eclipse.inception.diag.checks;

import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.apache.uima.fit.factory.JCasFactory;
import org.apache.uima.jcas.JCas;
import org.apache.uima.jcas.tcas.Annotation;
import org.eclipse.inception.diag.checks.AllAnnotationsStartAndEndWithinSentencesCheck;
import org.eclipse.inception.model.AnnotationLayer;
import org.eclipse.inception.model.Project;
import org.eclipse.inception.model.SourceDocument;
import org.eclipse.inception.schema.api.AnnotationSchemaService;
import org.eclipse.inception.support.logging.LogMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import de.tudarmstadt.ukp.dkpro.core.api.ner.type.NamedEntity;
import de.tudarmstadt.ukp.dkpro.core.api.segmentation.type.Sentence;

@ExtendWith(SpringExtension.class)
class AllAnnotationsStartAndEndWithinSentencesCheckTest
{
    @Configuration
    @Import({ AnnotationSchemaService.class, AllAnnotationsStartAndEndWithinSentencesCheck.class })
    static class Config
    {
    }

    @MockitoBean
    AnnotationSchemaService annotationService;

    @Autowired
    AllAnnotationsStartAndEndWithinSentencesCheck sut;

    Project project;
    SourceDocument document;
    String dataOwner;
    JCas jCas;
    List<AnnotationLayer> layers;

    @BeforeEach
    void setup() throws Exception
    {
        project = Project.builder().build();
        document = SourceDocument.builder() //
                .withProject(project) //
                .build();
        jCas = JCasFactory.createJCas();

        var namedEntityLayer = new AnnotationLayer();
        namedEntityLayer.setName(NamedEntity._TypeName);
        layers = asList(namedEntityLayer);
    }

    @Test
    void test()
    {
        when(annotationService.listAnnotationLayer(project)).thenReturn(layers);

        jCas.setDocumentText("BlingBlangBlong");

        var annotations = asList( //
                new Sentence(jCas, 0, 10), //
                new NamedEntity(jCas, 5, 10), //
                new NamedEntity(jCas, 10, 15));
        annotations.forEach(Annotation::addToIndexes);

        var messages = new ArrayList<LogMessage>();

        var result = sut.check(document, dataOwner, jCas.getCas(), messages);

        assertThat(result).isFalse();
        assertThat(messages).hasSize(1);
        assertThat(messages.get(0).getMessage()).contains(
                "[de.tudarmstadt.ukp.dkpro.core.api.ner.type.NamedEntity] [Blong]@[10-15] ends outside any sentence");

    }

    @Test
    void thatAnnotationsOutsideTheDocumentTextAreNotReportedHere()
    {
        // Annotations reaching outside the document text are
        // AllAnnotationsWithinDocumentTextCheck's
        // business. Reporting them here as well would add a second, misleading message ("ends
        // outside any sentence") for what is really an out-of-bounds defect. See #6246.
        when(annotationService.listAnnotationLayer(project)).thenReturn(layers);

        jCas.setDocumentText("BlingBlangBlong");

        var annotations = asList( //
                new Sentence(jCas, 0, 15), //
                new NamedEntity(jCas, 10, 16), // reaches beyond the end of the text
                new NamedEntity(jCas, -1, 5)); // starts before the beginning of the text
        annotations.forEach(Annotation::addToIndexes);

        var messages = new ArrayList<LogMessage>();

        var result = sut.check(document, dataOwner, jCas.getCas(), messages);

        assertThat(result).isTrue();
        assertThat(messages).isEmpty();
    }
}
