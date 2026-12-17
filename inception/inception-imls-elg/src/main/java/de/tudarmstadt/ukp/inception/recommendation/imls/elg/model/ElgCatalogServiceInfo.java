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
package de.tudarmstadt.ukp.inception.recommendation.imls.elg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import tools.jackson.databind.annotation.JsonSerialize;

@JsonSerialize
@JsonIgnoreProperties(ignoreUnknown = true)
public class ElgCatalogServiceInfo
{
    private @JsonProperty("elg_execution_location") String elgExecutionLocation;
    private @JsonProperty("elg_execution_location_sync") String elgExecutionLocationSync;
    private @JsonProperty("tool_type") String toolType;

    public String getElgExecutionLocation()
    {
        return elgExecutionLocation;
    }

    public void setElgExecutionLocation(String aElgExecutionLocation)
    {
        elgExecutionLocation = aElgExecutionLocation;
    }

    public String getElgExecutionLocationSync()
    {
        return elgExecutionLocationSync;
    }

    public void setElgExecutionLocationSync(String aElgExecutionLocationSync)
    {
        elgExecutionLocationSync = aElgExecutionLocationSync;
    }

    public String getToolType()
    {
        return toolType;
    }

    public void setToolType(String aToolType)
    {
        toolType = aToolType;
    }
}
