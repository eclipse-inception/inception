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

import static com.fasterxml.jackson.annotation.JsonTypeInfo.As.EXISTING_PROPERTY;
import static com.fasterxml.jackson.annotation.JsonTypeInfo.Id.NAME;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import tools.jackson.databind.annotation.JsonSerialize;

@JsonSerialize
@JsonTypeInfo(use = NAME, include = EXISTING_PROPERTY, property = MMessage.TYPE_FIELD)
@JsonSubTypes({ //
        @JsonSubTypes.Type(value = MTextMessage.class), //
        @JsonSubTypes.Type(value = MCallResponse.class), //
        @JsonSubTypes.Type(value = MRefreshCommand.class), //
        @JsonSubTypes.Type(value = MClearCommand.class) //
})
public sealed interface MMessage
    permits MChatMessage, MCommandMessage
{
    String TYPE_FIELD = "@type";
}
