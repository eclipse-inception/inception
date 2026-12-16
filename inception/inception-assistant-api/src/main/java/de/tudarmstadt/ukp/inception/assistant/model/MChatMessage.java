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
package de.tudarmstadt.ukp.inception.assistant.model;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnore;

public sealed interface MChatMessage
    extends MMessage
    permits MTextMessage, MCallResponse, MErrorMessage
{
    UUID id();

    /**
     * @return the role of the message author
     */
    String role();

    /**
     * @return the role of the message actor
     */
    String actor();

    /**
     * @return if the message is part of the inner monolog, RAG or similarly not normally exposed to
     *         the user. Internal messages are recorded but only sent to the user in debug mode.
     */
    boolean internal();

    /**
     * @return if the message should disappear at once (i.e. it is not recorded)
     */
    @JsonIgnore
    boolean ephemeral();

    MPerformanceMetrics performance();

    UUID context();

    List<MReference> references();

    String textRepresentation();

    default List<MToolCall> toolCalls()
    {
        return null;
    }

    default String thinking()
    {
        return null;
    }

    default boolean done()
    {
        return true;
    }
}
