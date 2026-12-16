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
@ConfigurationProperties("cas-storage.cache")
public class CasStorageCachePropertiesImpl
    implements CasStorageCacheProperties
{
    /**
     * Periodic interval in which the system should check if CASes can be removed from the memory
     * cache.
     */
    private Duration idleCasEvictionDelay = Duration.ofMinutes(5);

    /** Time a CAS should at least remain cached in memory to avoid loading from disk. */
    private Duration minIdleCasTime = Duration.ofMinutes(5);

    /** Time for an exclusive action to wait for another exclusive action to finish. */
    private Duration casBorrowWaitTimeout = Duration.ofMinutes(3);

    /**
     * Number of shared read-only CASes to keep in memory. Defaults between {@code 10} and
     * {@code 5000} depending on the heap size.
     */
    // Default value is computed at runtime based on the heap size and is declared in
    // META-INF/additional-spring-configuration-metadata.json because the metadata processor
    // cannot extract values from method-call initializers.
    private long sharedCasCacheSize = getDefaultCasCacheSize();

    /**
     * Whether to capture and record the stack trace each time a CAS is checked out from the
     * exclusive pool so it can be included in diagnostics when errors occur. Capturing a stack
     * trace on every checkout adds noticeable overhead!
     */
    private boolean traceAccess = false;

    @Override
    public boolean isTraceAccess()
    {
        return traceAccess;
    }

    public void setTraceAccess(boolean aTraceAccess)
    {
        traceAccess = aTraceAccess;
    }

    @Override
    public Duration getIdleCasEvictionDelay()
    {
        return idleCasEvictionDelay;
    }

    public void setIdleCasEvictionDelay(Duration aIdleCasEvictionDelay)
    {
        idleCasEvictionDelay = aIdleCasEvictionDelay;
    }

    @Override
    public Duration getCasBorrowWaitTimeout()
    {
        return casBorrowWaitTimeout;
    }

    public void setCasBorrowWaitTimeout(Duration aCasBorrowWaitTimeout)
    {
        casBorrowWaitTimeout = aCasBorrowWaitTimeout;
    }

    @Override
    public long getSharedCasCacheSize()
    {
        return sharedCasCacheSize;
    }

    public void setSharedCasCacheSize(long aSharedCasCacheSize)
    {
        sharedCasCacheSize = aSharedCasCacheSize;
    }

    @Override
    public Duration getMinIdleCasTime()
    {
        return minIdleCasTime;
    }

    public void setMinIdleCasTime(Duration aMinIdleCasTime)
    {
        minIdleCasTime = aMinIdleCasTime;
    }

    private static final long MB = 1024 * 1024;

    public static long getDefaultCasCacheSize()
    {
        long maxMemory = Runtime.getRuntime().maxMemory();

        if (maxMemory < 256 * MB) {
            return 10;
        }

        if (maxMemory < 512 * MB) {
            return 50;
        }

        if (maxMemory < 1024 * MB) {
            return 250;
        }

        if (maxMemory < 2048 * MB) {
            return 750;
        }

        if (maxMemory < 4096 * MB) {
            return 1500;
        }

        return 5000;
    }
}
