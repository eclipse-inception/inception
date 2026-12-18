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

import java.util.ArrayList;

import org.apache.uima.fit.factory.JCasFactory;
import org.apache.uima.jcas.JCas;
import org.apache.uima.jcas.tcas.Annotation;
import org.eclipse.inception.diag.checks.TokensAndSententencedDoNotOverlapCheck;
import org.eclipse.inception.model.SourceDocument;
import org.eclipse.inception.support.logging.LogMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import de.tudarmstadt.ukp.dkpro.core.api.segmentation.type.Sentence;
import de.tudarmstadt.ukp.dkpro.core.api.segmentation.type.Token;

class TokensAndSententencedDoNotOverlapCheckTest
{
    TokensAndSententencedDoNotOverlapCheck sut;
    SourceDocument document;
    String dataOwner;
    JCas jCas;

    @BeforeEach
    void setup() throws Exception
    {
        sut = new TokensAndSententencedDoNotOverlapCheck();
        document = SourceDocument.builder().build();
        jCas = JCasFactory.createJCas();
    }

    @Test
    void thatOverlappingSentencesFailCheck()
    {
        jCas.setDocumentText("123");

        var annotations = asList( //
                new Sentence(jCas, 0, 1), //
                new Sentence(jCas, 1, 2), //
                new Sentence(jCas, 1, 3));
        annotations.forEach(Annotation::addToIndexes);

        var messages = new ArrayList<LogMessage>();

        var result = sut.check(document, dataOwner, jCas.getCas(), messages);

        assertThat(result).isFalse();
        assertThat(messages).hasSize(1);
        assertThat(messages.get(0).getMessage()) //
                .contains("Sentence [2]@[1-2] overlaps with previous sentence at [23]@[1-3]");
    }

    @Test
    void thatOverlappingTokensFailCheck()
    {
        jCas.setDocumentText("123");

        var annotations = asList( //
                new Token(jCas, 0, 1), //
                new Token(jCas, 1, 2), //
                new Token(jCas, 1, 3));
        annotations.forEach(Annotation::addToIndexes);

        var messages = new ArrayList<LogMessage>();

        var result = sut.check(document, dataOwner, jCas.getCas(), messages);

        assertThat(result).isFalse();
        assertThat(messages).hasSize(1);
        assertThat(messages.get(0).getMessage()) //
                .contains("Token [2]@[1-2] overlaps with previous token [23]@[1-3]");
    }
}
