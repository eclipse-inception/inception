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
package de.tudarmstadt.ukp.inception.recommendation.api.recommender;

import static de.tudarmstadt.ukp.inception.scheduling.BlindMonitor.blindMonitor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.inception.recommendation.api.recommender.RecommenderContext.Key;
import de.tudarmstadt.ukp.inception.scheduling.Monitor;
import de.tudarmstadt.ukp.inception.support.logging.LogMessage;

public class PredictionContext
{
    private final RecommenderContext modelContext;
    private final Monitor monitor;

    private List<LogMessage> messages;
    private boolean closed = false;

    public PredictionContext(RecommenderContext aCtx)
    {
        this(aCtx, blindMonitor());
    }

    public PredictionContext(RecommenderContext aCtx, Monitor aMonitor)
    {
        modelContext = aCtx;
        messages = new ArrayList<>();
        monitor = aMonitor;
    }

    synchronized public <T> Optional<T> get(Key<T> aKey)
    {
        return modelContext.get(aKey);
    }

    synchronized public void log(LogMessage aMessage)
    {
        if (closed) {
            throw new IllegalStateException("Adding data to a closed context is not permitted.");
        }

        messages.add(aMessage);
    }

    public List<LogMessage> getMessages()
    {
        return messages;
    }

    public Monitor getMonitor()
    {
        return monitor;
    }

    public Optional<Project> getProject()
    {
        return modelContext.getProject();
    }

    /**
     * Close the context. Further modifications to the context are not permitted.
     */
    synchronized public void close()
    {
        if (!closed) {
            closed = true;
            messages = Collections.unmodifiableList(messages);
        }
    }

    /**
     * @return whether the context is closed.
     */
    synchronized public boolean isClosed()
    {
        return closed;
    }
}
