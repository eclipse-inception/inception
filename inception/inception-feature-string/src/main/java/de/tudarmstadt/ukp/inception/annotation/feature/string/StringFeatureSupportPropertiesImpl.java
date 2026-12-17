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

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * <p>
 * This class is exposed as a Spring Component via {@code AnnotationSchemaServiceAutoConfiguration}.
 * </p>
 */
@ConfigurationProperties("annotation.feature-support.string")
public class StringFeatureSupportPropertiesImpl
    implements StringFeatureSupportProperties
{
    /**
     * If the tagset is larger than the threshold, an combo-box field is used instead of a
     * radio-choice.
     */
    private int comboBoxThreshold = 6;

    /**
     * If the tagset is larger than the threshold, an auto-complete field is used instead of a
     * standard combobox.
     */
    private int autoCompleteThreshold = 75;

    /**
     * When an auto-complete field is used, this determines the maximum number of items shown in the
     * dropdown menu.
     */
    private int autoCompleteMaxResults = 100;

    @Override
    public int getComboBoxThreshold()
    {
        return comboBoxThreshold;
    }

    public void setComboBoxThreshold(int aComboBoxThreshold)
    {
        comboBoxThreshold = aComboBoxThreshold;
    }

    @Override
    public int getAutoCompleteThreshold()
    {
        return autoCompleteThreshold;
    }

    public void setAutoCompleteThreshold(int aAutoCompleteThreshold)
    {
        autoCompleteThreshold = aAutoCompleteThreshold;
    }

    @Override
    public int getAutoCompleteMaxResults()
    {
        return autoCompleteMaxResults;
    }

    public void setAutoCompleteMaxResults(int aAutoCompleteMaxResults)
    {
        autoCompleteMaxResults = aAutoCompleteMaxResults;
    }
}
