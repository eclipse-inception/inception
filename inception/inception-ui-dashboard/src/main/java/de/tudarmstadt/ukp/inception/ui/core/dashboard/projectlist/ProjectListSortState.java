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
package de.tudarmstadt.ukp.inception.ui.core.dashboard.projectlist;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import de.tudarmstadt.ukp.inception.preferences.PreferenceValue;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ProjectListSortState
    implements PreferenceValue
{
    private static final long serialVersionUID = -847204448379428601L;

    public final ProjectListSortStrategy strategy;

    public ProjectListSortState()
    {
        // Used for default constructing this preference
        strategy = ProjectListSortStrategy.RECENTLY_UPDATED;
    }

    @JsonCreator
    public ProjectListSortState(@JsonProperty("strategy") ProjectListSortStrategy aStrategy)
    {
        strategy = aStrategy;
    }

    @Override
    public String toString()
    {
        return "ProjectListSortState{" + "strategy=" + strategy + '}';
    }
}
