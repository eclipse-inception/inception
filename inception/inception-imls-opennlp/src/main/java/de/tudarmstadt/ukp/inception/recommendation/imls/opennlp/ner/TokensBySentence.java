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
package de.tudarmstadt.ukp.inception.recommendation.imls.opennlp.ner;

import java.util.Iterator;
import java.util.List;

import org.apache.uima.cas.CAS;

import de.tudarmstadt.ukp.dkpro.core.api.segmentation.type.Sentence;
import de.tudarmstadt.ukp.dkpro.core.api.segmentation.type.Token;

class TokensBySentence
    implements Iterable<List<Token>>
{
    private final CAS cas;

    public TokensBySentence(CAS aCas)
    {
        cas = aCas;
    }

    @Override
    public Iterator<List<Token>> iterator()
    {
        return cas.select(Sentence.class) //
                .map(s -> cas.select(Token.class).coveredBy(s).asList()) //
                .iterator();
    }
}
