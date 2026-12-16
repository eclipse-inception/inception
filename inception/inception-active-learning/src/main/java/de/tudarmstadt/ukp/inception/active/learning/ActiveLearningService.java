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
package de.tudarmstadt.ukp.inception.active.learning;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationLayer;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.active.learning.ActiveLearningServiceImpl.ActiveLearningUserState;
import de.tudarmstadt.ukp.inception.recommendation.api.model.LearningRecordUserAction;
import de.tudarmstadt.ukp.inception.recommendation.api.model.Predictions;
import de.tudarmstadt.ukp.inception.recommendation.api.model.SpanSuggestion;
import de.tudarmstadt.ukp.inception.recommendation.api.model.SuggestionGroup;
import de.tudarmstadt.ukp.inception.recommendation.api.model.SuggestionGroup.Delta;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;

public interface ActiveLearningService
{
    /**
     * @param aSessionOwner
     *            annotator user to get suggestions for
     * @param aLayer
     *            layer to get suggestions for
     * @return all suggestions for the given layer and user as a flat list (i.e. not grouped by
     *         documents, but grouped by alternatives).
     */
    List<SuggestionGroup<SpanSuggestion>> getSuggestions(User aSessionOwner,
            AnnotationLayer aLayer);

    /**
     * @param aLayer
     *            layer to check suggestions for
     * @return if the are any records of type {@link LearningRecordUserAction#SKIPPED} in the
     *         history of the given layer for the given user.
     */
    boolean hasSkippedSuggestions(User aDataOwner, AnnotationLayer aLayer);

    void hideRejectedOrSkippedAnnotations(String aSessionOwner, User aDataOwner,
            AnnotationLayer aLayer, boolean aFilterSkippedRecommendation,
            List<SuggestionGroup<SpanSuggestion>> aSuggestionGroups);

    Optional<Delta<SpanSuggestion>> generateNextSuggestion(User aSessionOwner, User aDataOwner,
            ActiveLearningUserState aAlState, Long aCurrentDocumentId);

    void acceptSpanSuggestion(SourceDocument aDocument, User aDataOwner, Predictions aPredictions,
            SpanSuggestion aSuggestion, Object aValue)
        throws IOException, AnnotationException;

    void rejectSpanSuggestion(String aSessionOwner, User aDataOwner, AnnotationLayer aLayer,
            SpanSuggestion aSuggestion)
        throws AnnotationException;

    void skipSpanSuggestion(String aSessionOwner, User aDataOwner, AnnotationLayer aLayer,
            SpanSuggestion aSuggestion)
        throws AnnotationException;
}
