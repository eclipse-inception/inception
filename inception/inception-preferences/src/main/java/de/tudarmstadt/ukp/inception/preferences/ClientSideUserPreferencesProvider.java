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

import java.io.IOException;
import java.util.Optional;

import com.networknt.schema.Schema;

public interface ClientSideUserPreferencesProvider
{
    /**
     * @return the schema against which to validate the preferences.
     * @throws IOException
     *             if the schema cannot be loaded.
     */
    Optional<Schema> getUserPreferencesSchema() throws IOException;

    /**
     * @return the key under which to store the preferences.
     */
    <T extends PreferenceValue> Optional<ClientSidePreferenceKey<T>> getUserPreferencesKey();
}
