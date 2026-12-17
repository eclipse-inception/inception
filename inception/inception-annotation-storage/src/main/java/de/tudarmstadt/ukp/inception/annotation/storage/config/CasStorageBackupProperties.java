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
package de.tudarmstadt.ukp.inception.annotation.storage.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * <p>
 * This class is exposed as a Spring Component via {@link CasStorageServiceAutoConfiguration}.
 * </p>
 */
@ConfigurationProperties("backup")
public class CasStorageBackupProperties
{
    /**
     * Time between backups in seconds. Setting the interval to {@code 0} disables internal backups.
     */
    // Default value (86400 = 24 hours) is declared in
    // META-INF/additional-spring-configuration-metadata.json because the metadata processor
    // cannot extract values from method-call initializers.
    private long interval = Duration.ofHours(24).toSeconds();

    private final KeepOptions keep = new KeepOptions();

    public void setInterval(long aInterval)
    {
        interval = aInterval;
    }

    public long getInterval()
    {
        return interval;
    }

    public KeepOptions getKeep()
    {
        return keep;
    }

    public static class KeepOptions
    {
        /** Maximum age of backups to keep, in seconds. {@code 0} means unlimited. */
        private long time;

        /** Maximum number of backups to keep. {@code 0} means unlimited. */
        private int number = 2;

        public long getTime()
        {
            return time;
        }

        public void setTime(long aTime)
        {
            time = aTime;
        }

        public int getNumber()
        {
            return number;
        }

        public void setNumber(int aNumber)
        {
            number = aNumber;
        }
    }
}
