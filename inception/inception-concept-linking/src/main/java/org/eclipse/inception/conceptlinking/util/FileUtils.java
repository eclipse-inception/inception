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
package org.eclipse.inception.conceptlinking.util;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Contains utility methods to process files needed for Concept Linking
 */
public class FileUtils
{

    private final static Logger log = LoggerFactory.getLogger(FileUtils.class);

    private static List<String> readLines(File r, String reason)
    {
        List<String> lines = new ArrayList<>();
        String l;
        try (var br = new BufferedReader(new InputStreamReader(new FileInputStream(r), UTF_8))) {
            while ((l = br.readLine()) != null) {
                lines.add(l);
            }
        }
        catch (IOException e) {
            log.debug("File [{}] is missing - {}", r.getName(), reason);
        }
        return lines;
    }

    public static Set<String> loadStopwordFile(File r)
    {
        String reason = "Using entity linking support without stopwords will have a negative "
                + "impact on the suggestion ranking.";
        List<String> lines = readLines(r, reason);
        return new HashSet<>(lines);
    }
}
