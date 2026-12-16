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
package de.tudarmstadt.ukp.inception.preferences;

import java.util.List;
import java.util.Optional;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.preferences.model.DefaultProjectPreference;
import de.tudarmstadt.ukp.inception.preferences.model.UserProjectPreference;

public interface PreferencesService
{
    <T extends PreferenceValue> T loadTraitsForUser(PreferenceKey<T> aKey, User aUser);

    <T extends PreferenceValue> void saveTraitsForUser(PreferenceKey<T> aKey, User aUser,
            T aTraits);

    <T extends PreferenceValue> T loadTraitsForUserAndProject(PreferenceKey<T> aKey, User aUser,
            Project aProject);

    <T extends PreferenceValue> Optional<T> loadOptionalTraitsForUserAndProject(
            PreferenceKey<T> aKey, User aUser, Project aProject);

    <T extends PreferenceValue> void saveTraitsForUserAndProject(PreferenceKey<T> aKey, User aUser,
            Project aProject, T aTraits);

    List<UserProjectPreference> listUserPreferencesForProject(Project aProject);

    void saveUserProjectPreference(UserProjectPreference aPreference);

    <T extends PreferenceValue> T loadDefaultTraitsForProject(PreferenceKey<T> aKey,
            Project aProject);

    <T extends PreferenceValue> void saveDefaultTraitsForProject(PreferenceKey<T> aKey,
            Project aProject, T aTraits);

    <T extends PreferenceValue> void clearDefaultTraitsForProject(PreferenceKey<T> aKey,
            Project aProject);

    List<DefaultProjectPreference> listDefaultTraitsForProject(Project aProject);

    void saveDefaultProjectPreference(DefaultProjectPreference aPreference);
}
