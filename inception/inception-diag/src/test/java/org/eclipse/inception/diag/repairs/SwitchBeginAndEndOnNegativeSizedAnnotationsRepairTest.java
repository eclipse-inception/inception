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
package org.eclipse.inception.diag.repairs;

import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.ArrayList;

import org.apache.uima.fit.factory.JCasFactory;
import org.apache.uima.jcas.JCas;
import org.apache.uima.jcas.tcas.Annotation;
import org.eclipse.inception.diag.repairs.SwitchBeginAndEndOnNegativeSizedAnnotationsRepair;
import org.eclipse.inception.support.logging.LogMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import de.tudarmstadt.ukp.dkpro.core.api.segmentation.type.Token;

class SwitchBeginAndEndOnNegativeSizedAnnotationsRepairTest
{
    SwitchBeginAndEndOnNegativeSizedAnnotationsRepair sut;
    JCas jCas;

    @BeforeEach
    void setup() throws Exception
    {
        sut = new SwitchBeginAndEndOnNegativeSizedAnnotationsRepair();
        jCas = JCasFactory.createJCas();
    }

    @Test
    void test()
    {
        var annotations = asList( //
                new Token(jCas, 10, 9), //
                new Token(jCas, 10, 10), //
                new Token(jCas, 10, 11));
        annotations.forEach(Annotation::addToIndexes);

        var messages = new ArrayList<LogMessage>();

        sut.repair(null, null, jCas.getCas(), messages);

        assertThat(jCas.select(Token.class).asList()) //
                .extracting(Annotation::getBegin, Annotation::getEnd)
                .containsExactly(tuple(9, 10), tuple(10, 11), tuple(10, 10));
    }
}
