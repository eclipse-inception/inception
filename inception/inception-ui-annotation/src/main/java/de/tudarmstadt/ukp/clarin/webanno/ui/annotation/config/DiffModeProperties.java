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
package de.tudarmstadt.ukp.clarin.webanno.ui.annotation.config;

/**
 * Configuration of how the diff mode of the split view aligns two documents.
 */
public interface DiffModeProperties
{
    /**
     * @return the name of the measure deciding which blocks are edits of each other.
     */
    String getSimilarityMeasure();

    /**
     * @return the score from which two blocks count as one changed block.
     */
    double getSimilarityThreshold();

    /**
     * @return whether section keys shared by the documents split them before the diff.
     */
    boolean isAnchorsEnabled();

    /**
     * @return the score from which two sections sharing a key count as the same section.
     */
    double getAnchorThreshold();
}
