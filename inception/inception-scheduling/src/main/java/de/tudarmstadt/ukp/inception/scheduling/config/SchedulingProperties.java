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
package de.tudarmstadt.ukp.inception.scheduling.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("inception.scheduling")
public class SchedulingProperties
{
    /**
     * Number of threads the scheduler uses to run tasks. Should be less than the number of hardware
     * threads available on the machine that runs the application. The higher the number, the more
     * tasks can be run in parallel.
     */
    private int numberOfThreads = 4;

    /**
     * Maximum number of tasks that can be waiting in the scheduler queue. If the queue is full,
     * then no new tasks can be scheduled until running tasks are completed.
     */
    private int queueSize = 100;

    public int getNumberOfThreads()
    {
        return numberOfThreads;
    }

    public void setNumberOfThreads(int aNumberOfThreads)
    {
        numberOfThreads = aNumberOfThreads;
    }

    public int getQueueSize()
    {
        return queueSize;
    }

    public void setQueueSize(int aQueueSize)
    {
        queueSize = aQueueSize;
    }
}
