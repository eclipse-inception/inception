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
import static org.apache.uima.fit.factory.JCasFactory.createText;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;

import org.apache.uima.UIMAFramework;
import org.apache.uima.cas.CAS;
import org.apache.uima.jcas.JCas;
import org.apache.uima.jcas.tcas.Annotation;
import org.apache.uima.util.CasCreationUtils;
import org.eclipse.inception.diag.checks.AllAnnotationsWithinDocumentTextCheck;
import org.eclipse.inception.model.SourceDocument;
import org.eclipse.inception.support.logging.LogMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AllAnnotationsWithinDocumentTextCheckTest
{
    AllAnnotationsWithinDocumentTextCheck sut;
    SourceDocument document;
    String dataOwner;
    JCas jCas;

    @BeforeEach
    void setup() throws Exception
    {
        sut = new AllAnnotationsWithinDocumentTextCheck();
        document = SourceDocument.builder().build();
        // Document text of length 15
        jCas = createText("This is a test.", "en");
    }

    @Test
    void thatAnnotationsWithinTheDocumentTextAreAccepted()
    {
        var annotations = asList( //
                new Annotation(jCas, 0, 4), //
                new Annotation(jCas, 10, 15), // ends exactly at the end of the text
                new Annotation(jCas, 15, 15)); // empty span at the end of the text
        annotations.forEach(Annotation::addToIndexes);

        var messages = new ArrayList<LogMessage>();

        var result = sut.check(document, dataOwner, jCas.getCas(), messages);

        assertThat(result).isTrue();
        assertThat(messages).isEmpty();
    }

    @Test
    void thatUnindexedButReachableAnnotationsBeyondTheDocumentTextAreReported() throws Exception
    {
        // RemoveBomRepair walks reachable feature structures, so out-of-bounds annotations can be
        // left behind that are reachable through an indexed annotation but not indexed themselves.
        // Those break rendering just the same and must be reported.
        var tsd = UIMAFramework.getResourceSpecifierFactory().createTypeSystemDescription();
        var refTypeDesc = tsd.addType("RefType", null, CAS.TYPE_NAME_ANNOTATION);
        refTypeDesc.addFeature("ref", null, CAS.TYPE_NAME_ANNOTATION);

        var cas = CasCreationUtils.createCas(tsd, null, null);
        cas.setDocumentText("This is a test.");
        var refType = cas.getTypeSystem().getType("RefType");

        var unindexed = cas.createAnnotation(cas.getAnnotationType(), 10, 16);
        var holder = cas.createAnnotation(refType, 0, 1);
        holder.setFeatureValue(refType.getFeatureByBaseName("ref"), unindexed);
        cas.addFsToIndexes(holder);

        var messages = new ArrayList<LogMessage>();

        var result = sut.check(document, dataOwner, cas, messages);

        assertThat(result).isFalse();
        assertThat(messages).hasSize(1);
    }

    @Test
    void thatAnnotationsWithNegativeOffsetsAreReported()
    {
        // A negative begin breaks getCoveredText() exactly like an end beyond the text does, and
        // NegativeSizeAnnotationsCheck does not catch it - that one only looks for begin > end.
        var ann = new Annotation(jCas, -1, 5);
        ann.addToIndexes();

        var messages = new ArrayList<LogMessage>();

        var result = sut.check(document, dataOwner, jCas.getCas(), messages);

        assertThat(result).isFalse();
        assertThat(messages).hasSize(1);
        assertThat(messages.get(0).getMessage()) //
                .contains("[uima.tcas.Annotation] at [-1-5] has a negative offset");
    }

    @Test
    void thatAnnotationsBeyondTheDocumentTextAreReported()
    {
        // This is the #6246 situation - the annotation ends one character beyond the text
        var annotations = asList( //
                new Annotation(jCas, 0, 4), //
                new Annotation(jCas, 10, 16));
        annotations.forEach(Annotation::addToIndexes);

        var messages = new ArrayList<LogMessage>();

        var result = sut.check(document, dataOwner, jCas.getCas(), messages);

        assertThat(result).isFalse();
        assertThat(messages).hasSize(1);
        assertThat(messages.get(0).getMessage()) //
                .contains("[uima.tcas.Annotation] at [10-16] extends beyond the end of the "
                        + "document text [15]");
    }
}
