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
package de.tudarmstadt.ukp.inception.recommendation.imls.llm.support.preset;

import static java.util.Collections.emptyList;

import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import de.tudarmstadt.ukp.inception.support.io.WatchedResourceFile;
import de.tudarmstadt.ukp.inception.support.yaml.YamlUtil;
import tools.jackson.core.type.TypeReference;

public final class Presets
{
    private final static Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private static final WatchedResourceFile<ArrayList<Preset>> PRESETS;

    static {
        var presetsResource = MethodHandles.lookup().lookupClass().getResource("presets.yaml");
        PRESETS = new WatchedResourceFile<>(presetsResource, is -> YamlUtil.getObjectMapper()
                .readValue(is, new TypeReference<ArrayList<Preset>>()
                {
                }));
    }

    private Presets()
    {
        // No instances;
    }

    public static List<Preset> getPresets()
    {
        try {
            if (PRESETS.get().isPresent()) {
                return PRESETS.get().get();
            }

            return emptyList();
        }
        catch (Exception e) {
            LOG.error("Unable to load presets", e);
            return Collections.emptyList();
        }
    }
}
