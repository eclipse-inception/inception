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
package de.tudarmstadt.ukp.inception.annotation.feature.string;

public interface StringFeatureSupportProperties
{
    /**
     * @return if the tagset is larger than the threshold, a combo-box is used instead of a radio
     *         choice.
     */
    int getComboBoxThreshold();

    /**
     * @return if the tagset is larger than the threshold, an auto-complete field is used instead of
     *         a standard combobox.
     */
    int getAutoCompleteThreshold();

    /**
     * @return the maximum number of items shown in the dropdown menu if an auto-complete field is
     *         used.
     */
    int getAutoCompleteMaxResults();
}
