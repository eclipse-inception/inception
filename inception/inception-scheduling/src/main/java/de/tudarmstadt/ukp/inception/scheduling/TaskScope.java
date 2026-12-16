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
package de.tudarmstadt.ukp.inception.scheduling;

/**
 * Defines how long a task is kept by the scheduler. The rules that refer to the sessions of the
 * user only apply to tasks that have a session owner. System tasks (see
 * {@link Task#isSystemTask()}) are never cleared because a session has ended.
 */
public enum TaskScope
{
    /**
     * Task can be cleared as soon as it has ended. If the task has a session owner, it is also
     * cleared when a session of that user ends.
     */
    EPHEMERAL,

    /**
     * Task can be cleared when the last session of the session owner is cleared or when the system
     * is restarted. A system task with this scope is only cleared when the system is restarted.
     */
    LAST_USER_SESSION,

    /**
     * Task can be cleared when the project is deleted or when the system is restarted.
     */
    PROJECT;

    boolean isDestroyOnEnd()
    {
        return this == EPHEMERAL;
    }

    boolean isRemoveWhenUserSessionEnds()
    {
        return this == EPHEMERAL;
    }

    boolean isRemoveWhenLastUserSessionEnds()
    {
        return this == LAST_USER_SESSION || this == EPHEMERAL;
    }
}
