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
package de.tudarmstadt.ukp.inception.ui.core.dashboard.admin.settings.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Root structure of a Spring Boot {@code META-INF/spring-configuration-metadata.json} file.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ConfigurationMetadata
{
    private List<ConfigurationMetadataGroup> groups = List.of();
    private List<ConfigurationMetadataProperty> properties = List.of();

    public List<ConfigurationMetadataGroup> getGroups()
    {
        return groups;
    }

    public void setGroups(List<ConfigurationMetadataGroup> aGroups)
    {
        groups = aGroups != null ? aGroups : List.of();
    }

    public List<ConfigurationMetadataProperty> getProperties()
    {
        return properties;
    }

    public void setProperties(List<ConfigurationMetadataProperty> aProperties)
    {
        properties = aProperties != null ? aProperties : List.of();
    }
}
