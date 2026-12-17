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
package de.tudarmstadt.ukp.inception.scheduling.controller.model;

import java.util.List;

import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import de.tudarmstadt.ukp.inception.scheduling.TaskMonitor;
import de.tudarmstadt.ukp.inception.scheduling.TaskState;
import de.tudarmstadt.ukp.inception.support.logging.LogMessage;

public class MTaskStateUpdate
{
    /**
     * {@link #getProjectId()} value used when an update is not associated with a project. A real
     * project id can be 0 (HSQLDB starts IDENTITY at 0), so this must be negative.
     */
    public static final long NO_PROJECT = -1;

    private final int id;
    private final String title;
    private final long timestamp;
    private final String type;

    private final String username;
    private final long projectId;
    private final String projectName;

    private final TaskState state;

    private final int progress;
    private final int maxProgress;
    private final List<MProgress> progresses;

    @JsonInclude(Include.NON_DEFAULT)
    private final boolean cancellable;

    @JsonInclude(Include.NON_DEFAULT)
    private final boolean removed;

    private final int messageCount;

    @JsonInclude(Include.NON_EMPTY)
    private final LogMessage statusMessage;

    public MTaskStateUpdate(TaskMonitor aMonitor)
    {
        this(aMonitor, false);
    }

    public MTaskStateUpdate(TaskMonitor aMonitor, boolean aRemoved)
    {
        id = aMonitor.getHandle().getId();
        title = aMonitor.getTitle();
        timestamp = System.currentTimeMillis();
        type = aMonitor.getType();

        username = aMonitor.getUser();

        projectId = aMonitor.getProject() != null ? aMonitor.getProject().getId() : NO_PROJECT;
        projectName = aMonitor.getProject() != null ? aMonitor.getProject().getName() : null;

        state = aMonitor.getState();

        progress = aMonitor.getProgress();
        maxProgress = aMonitor.getMaxProgress();
        progresses = aMonitor.getProgressList().stream() //
                .map(p -> new MProgress(p.unit(), p.progress(), p.maxProgress())) //
                .toList();
        cancellable = aMonitor.isCancellable();

        messageCount = aMonitor.getMessages().size();
        statusMessage = aMonitor.getStatusMessage();

        removed = aRemoved;
    }

    public String getUsername()
    {
        return username;
    }

    public long getProjectId()
    {
        return projectId;
    }

    public String getProjectName()
    {
        return projectName;
    }

    public String getTitle()
    {
        return title;
    }

    public int getId()
    {
        return id;
    }

    public int getProgress()
    {
        return progress;
    }

    public int getMaxProgress()
    {
        return maxProgress;
    }

    public List<MProgress> getProgresses()
    {
        return progresses;
    }

    public TaskState getState()
    {
        return state;
    }

    public String getType()
    {
        return type;
    }

    public LogMessage getStatusMessage()
    {
        return statusMessage;
    }

    public int getMessageCount()
    {
        return messageCount;
    }

    public boolean isRemoved()
    {
        return removed;
    }

    public boolean isCancellable()
    {
        return cancellable;
    }

    @Override
    public boolean equals(final Object other)
    {
        if (!(other instanceof MTaskStateUpdate)) {
            return false;
        }

        MTaskStateUpdate castOther = (MTaskStateUpdate) other;
        return new EqualsBuilder() //
                .append(timestamp / 1000, castOther.timestamp / 1000) //
                .append(progress, castOther.progress) //
                .append(maxProgress, castOther.maxProgress) //
                .append(state, castOther.state) //
                .append(statusMessage, castOther.statusMessage) //
                .append(progresses, castOther.progresses) //
                .isEquals();
    }

    @Override
    public int hashCode()
    {
        return new HashCodeBuilder() //
                .append(timestamp / 1000) //
                .append(progress) //
                .append(maxProgress) //
                .append(state) //
                .append(statusMessage) //
                .append(progresses) //
                .toHashCode();
    }
}
