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

public interface CasStorageCacheProperties
{
    /**
     * @return maximum time to wait when trying to perform an exclusive action on a CAS for another
     *         exclusive action to finish.
     */
    Duration getCasBorrowWaitTimeout();

    /**
     * @return time how often the exclusive-access pool is checked for idle CASes that can be
     *         removed and how long shared-access CASes remain the cache when not being used.
     */
    Duration getIdleCasEvictionDelay();

    /**
     * @return time that a CAS should remain in the exclusive-access pool before being evicted. This
     *         is meant to ensure that CASes that are used regularly remain a while in the pool
     *         before we have to read them from disk again.
     */
    Duration getMinIdleCasTime();

    /**
     * @return number of CAS instances that should be kept in memory for shared-read-only access.
     */
    long getSharedCasCacheSize();

    /**
     * @return whether access to CASes in the cache should be traced by capturing stack traces; this
     *         is useful for debugging but may incur noticeable overhead due to the additional
     *         stack-trace capture on each access.
     */
    boolean isTraceAccess();

}
