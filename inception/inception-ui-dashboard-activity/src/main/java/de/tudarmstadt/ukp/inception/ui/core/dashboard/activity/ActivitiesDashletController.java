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
package de.tudarmstadt.ukp.inception.ui.core.dashboard.activity;

import static de.tudarmstadt.ukp.inception.security.config.InceptionSecurityWebUIApiAutoConfiguration.BASE_API_URL;

import java.util.List;
import java.util.Optional;

import de.tudarmstadt.ukp.inception.ui.core.dashboard.activity.panel.ActivityOverview;
import de.tudarmstadt.ukp.inception.ui.core.dashboard.activity.panel.ActivitySummary;

public interface ActivitiesDashletController
{
    String BASE_URL = BASE_API_URL + "/activity";
    String RECENT_ACTIVITY_PATH = "/project/{projectId}/recent";
    String ACTIVITY_OVERVIEW_PATH = "/project/{projectId}/overview";
    String ACTIVITY_PATH = "/project/{projectId}";

    String getListActivitiesUrl(long aProjectId);

    List<Activity> listActivities(long aProjectId);

    String getActivityOverviewUrl(long aProjectId);

    ActivityOverview activityOverview(long aProjectId, Optional<Integer> aYear,
            Optional<String> aDataOwner);

    ActivitySummary activitySummary(long aProjectId, Optional<String> aFrom, Optional<String> aTo,
            Optional<String> aDataOwner);

    String getActivitySummaryUrl(long aProjectId);
}
