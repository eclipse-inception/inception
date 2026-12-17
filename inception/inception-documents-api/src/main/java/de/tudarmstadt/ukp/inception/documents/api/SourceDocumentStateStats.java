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
package de.tudarmstadt.ukp.inception.documents.api;

import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.ANNOTATION_FINISHED;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.ANNOTATION_IN_PROGRESS;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.CURATION_FINISHED;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.CURATION_IN_PROGRESS;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.NEW;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

import de.tudarmstadt.ukp.clarin.webanno.model.ProjectState;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState;

public final class SourceDocumentStateStats
    implements Serializable
{
    private static final long serialVersionUID = -8098769134446827697L;

    private final long total;
    private final long annotationsNew;
    private final long annotationsInProgress;
    private final long annotationsFinished;
    private final long curationsInProgress;
    private final long curationsFinished;

    public SourceDocumentStateStats(Long aTotal, Long aAn, Long aAip, Long aAf, Long aCip, Long aCf)
    {
        total = aTotal != null ? aTotal : 0l;
        annotationsNew = aAn != null ? aAn : 0l;
        annotationsInProgress = aAip != null ? aAip : 0l;
        annotationsFinished = aAf != null ? aAf : 0l;
        curationsInProgress = aCip != null ? aCip : 0l;
        curationsFinished = aCf != null ? aCf : 0l;
    }

    public long getTotal()
    {
        return total;
    }

    public long getNewAnnotations()
    {
        return annotationsNew;
    }

    public long getAnnotationsInProgress()
    {
        return annotationsInProgress;
    }

    public long getFinishedAnnotations()
    {
        return annotationsFinished;
    }

    public long getCurationsInProgress()
    {
        return curationsInProgress;
    }

    public long getCurationsFinished()
    {
        return curationsFinished;
    }

    public double getNewAnnotationsPerc()
    {
        return total > 0 ? (double) annotationsNew / total * 100 : 0;
    }

    public double getAnnotationsInProgressPerc()
    {
        return total > 0 ? (double) annotationsInProgress / total * 100 : 0;
    }

    public double getFinishedAnnotationsPerc()
    {
        return total > 0 ? (double) annotationsFinished / total * 100 : 0;
    }

    public double getCurationsInProgressPerc()
    {
        return total > 0 ? (double) curationsInProgress / total * 100 : 0;
    }

    public double getCurationsFinishedPerc()
    {
        return total > 0 ? (double) curationsFinished / total * 100 : 0;
    }

    public Map<SourceDocumentState, Long> toMap()
    {
        var map = new HashMap<SourceDocumentState, Long>();
        map.put(NEW, annotationsNew);
        map.put(ANNOTATION_IN_PROGRESS, annotationsInProgress);
        map.put(ANNOTATION_FINISHED, annotationsFinished);
        map.put(CURATION_IN_PROGRESS, curationsInProgress);
        map.put(CURATION_FINISHED, curationsFinished);
        return map;
    }

    public ProjectState getProjectState()
    {
        if (total == 0) {
            return ProjectState.NEW;
        }

        if (total == curationsFinished) {
            return ProjectState.CURATION_FINISHED;
        }

        if (total == annotationsFinished) {
            return ProjectState.ANNOTATION_FINISHED;
        }

        if (total == annotationsNew) {
            return ProjectState.NEW;
        }

        if (annotationsInProgress > 0 || annotationsNew > 0) {
            return ProjectState.ANNOTATION_IN_PROGRESS;
        }

        if (annotationsFinished > 0 || curationsInProgress > 0) {
            return ProjectState.CURATION_IN_PROGRESS;
        }

        // This should actually never happen...
        throw new IllegalStateException("Unable to determine project state from " + toString());
    }

    @Override
    public String toString()
    {
        var builder = new StringBuilder();
        builder.append("SourceDocumentStateStats [total=");
        builder.append(total);
        builder.append(", an=");
        builder.append(annotationsNew);
        builder.append(", aip=");
        builder.append(annotationsInProgress);
        builder.append(", af=");
        builder.append(annotationsFinished);
        builder.append(", cip=");
        builder.append(curationsInProgress);
        builder.append(", cf=");
        builder.append(curationsFinished);
        builder.append("]");
        return builder.toString();
    }
}
