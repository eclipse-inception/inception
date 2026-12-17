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
package de.tudarmstadt.ukp.inception.conceptlinking.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link EntityLinkingServiceAutoConfiguration#entityLinkingProperties}.
 * </p>
 */
@ConfigurationProperties("knowledge-base.entity-linking")
public class EntityLinkingPropertiesImpl
    implements EntityLinkingProperties
{
    /**
     * Size of the candidate cache, which stores a set of candidates for a mention. Increasing the
     * cache size will reduce the number of queries that have to be made against the KB and
     * therefore increase average retrieval time.
     */
    private int cacheSize = 1024;

    /**
     * Size {@code k} of the mention context, where the context is defined as the words included in
     * a window with {@code k} words to both left and right.
     */
    private int mentionContextSize = 5;

    /**
     * Candidate retrieval limit. Defines how many concepts should be retrieved for the candidate
     * retrieval step. Increasing this parameter will lead to a longer time to retrieve candidates
     * from the KB.
     */
    private int candidateQueryLimit = 2500;

    /**
     * Candidate display limit. Regulates how many candidates will be displayed for a mention in the
     * concept selector UI.
     */
    private int candidateDisplayLimit = 100;

    /**
     * Semantic signature query limit. Defines how many concepts should be retrieved for the
     * semantic signature of a candidate. Increasing this parameter will lead to a longer time to
     * retrieve concepts for constructing the semantic signature.
     */
    private int signatureQueryLimit = Integer.MAX_VALUE;

    @Override
    public int getCacheSize()
    {
        return cacheSize;
    }

    public void setCacheSize(int cacheSize)
    {
        this.cacheSize = cacheSize;
    }

    @Override
    public int getMentionContextSize()
    {
        return mentionContextSize;
    }

    public void setMentionContextSize(int mentionContextSize)
    {
        this.mentionContextSize = mentionContextSize;
    }

    @Override
    public int getCandidateQueryLimit()
    {
        return candidateQueryLimit;
    }

    public void setCandidateQueryLimit(int candidateQueryLimit)
    {
        this.candidateQueryLimit = candidateQueryLimit;
    }

    @Override
    public int getCandidateDisplayLimit()
    {
        return candidateDisplayLimit;
    }

    public void setCandidateDisplayLimit(int candidateDisplayLimit)
    {
        this.candidateDisplayLimit = candidateDisplayLimit;
    }

    @Override
    public int getSignatureQueryLimit()
    {
        return signatureQueryLimit;
    }

    public void setSignatureQueryLimit(int signatureQueryLimit)
    {
        this.signatureQueryLimit = signatureQueryLimit;
    }
}
