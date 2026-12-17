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
package de.tudarmstadt.ukp.inception.log.api;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.function.FailableConsumer;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState;
import de.tudarmstadt.ukp.inception.log.api.model.LoggedEvent;
import de.tudarmstadt.ukp.inception.log.api.model.SummarizedLoggedEvent;
import de.tudarmstadt.ukp.inception.log.api.model.UserSessionStats;

public interface EventRepository
{
    static final String SERVICE_NAME = "eventRepository";

    <E extends Throwable> void forEachLoggedEvent(Project aProject,
            FailableConsumer<LoggedEvent, E> aConsumer);

    <E extends Throwable> void forEachLoggedEventUpdatable(Project aProject,
            FailableConsumer<LoggedEvent, E> aConsumer);

    List<LoggedEvent> listRecentActivity(Project aProject, String aDataOwner,
            Collection<String> aEventTypes, int aMaxSize);

    /**
     * @return recently logged events.
     * 
     * @param aDataOwner
     *            the user to list events for.
     * @param aMaxSize
     *            return this number of recent events or less
     */
    List<LoggedEvent> listRecentActivity(String aDataOwner, int aMaxSize);

    List<SummarizedLoggedEvent> summarizeEventsBySessionOwner(String aSessionOwner,
            Project aProject, Instant aNow, Instant aMinus);

    List<SummarizedLoggedEvent> summarizeEventsByDataOwner(String aDataOwner, Project aProject,
            Instant aFrom, Instant aTo);

    UserSessionStats getAggregateSessionDuration(String aSessionOwner);

    /**
     * Calculates historical document state counts backwards from current state to the specified
     * time using backwards replay of events. Returns one data point per day where counts changed.
     *
     * @param aProject
     *            the project
     * @param aCurrentStats
     *            current document state counts (starting point for backwards calculation)
     * @param aFrom
     *            earliest time to calculate backwards to
     * @return list of historical state snapshots, ordered oldest-first
     */
    default List<DocumentStateSnapshot> calculateHistoricalDocumentStates(Project aProject,
            Map<SourceDocumentState, Long> aCurrentStats, Instant aFrom)
    {
        return calculateHistoricalDocumentStates(aProject, aCurrentStats, null, aFrom);
    }

    /**
     * Weighted variant: each document contributes the weight given by {@code aWeightByDocId}
     * (missing entries treated as zero) instead of {@code 1} when buckets are adjusted. Used to
     * scale the chart by token counts (or any other per-document weight) rather than document
     * counts. With {@code aWeightByDocId == null}, behavior matches the unweighted overload.
     *
     * @param aProject
     *            the project
     * @param aCurrentStats
     *            current document state counts/weights (starting point for backwards calculation)
     * @param aWeightByDocId
     *            map from source document id to weight; {@code null} means unit weights (1 per doc)
     * @param aFrom
     *            earliest time to calculate backwards to
     * @return list of historical state snapshots, ordered oldest-first
     */
    List<DocumentStateSnapshot> calculateHistoricalDocumentStates(Project aProject,
            Map<SourceDocumentState, Long> aCurrentStats, Map<Long, Long> aWeightByDocId,
            Instant aFrom);

    /**
     * Represents document state counts at a specific point in time.
     */
    record DocumentStateSnapshot(Instant day, Map<SourceDocumentState, Long> counts) {}
}
