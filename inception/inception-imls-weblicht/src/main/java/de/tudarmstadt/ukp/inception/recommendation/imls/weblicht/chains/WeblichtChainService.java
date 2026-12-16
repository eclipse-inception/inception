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
package de.tudarmstadt.ukp.inception.recommendation.imls.weblicht.chains;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

import de.tudarmstadt.ukp.inception.recommendation.api.model.Recommender;
import de.tudarmstadt.ukp.inception.recommendation.imls.weblicht.model.WeblichtChain;

public interface WeblichtChainService
{
    /**
     * @return the chain for the given.
     */
    @SuppressWarnings("javadoc")
    Optional<WeblichtChain> getChain(Recommender aRecommender);

    /**
     * Delete the chain for the given recommender.
     */
    @SuppressWarnings("javadoc")
    void deleteChain(WeblichtChain aChain) throws IOException;

    /**
     * Import the chain file for the given chain.
     */
    @SuppressWarnings("javadoc")
    void importChainFile(WeblichtChain aChain, InputStream aStream) throws IOException;

    /**
     * @return the chain file for the given chain. If no file has been imported yet for the given
     *         chain, the file returned by this method does not exist.
     */
    @SuppressWarnings("javadoc")
    File getChainFile(WeblichtChain aSet) throws IOException;

    /**
     * Write the given chain to the database.
     */
    @SuppressWarnings("javadoc")
    void createOrUpdateChain(WeblichtChain aChain);

    boolean existsChain(Recommender aRecommender);
}
