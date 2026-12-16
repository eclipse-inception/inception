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
package de.tudarmstadt.ukp.inception.ui.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("debug")
public class DebugPropertiesImpl
    implements DebugProperties
{
    /**
     * If enabled, server-side request processing timings are measured and reported back to the
     * browser via the {@code Server-Timing} HTTP response header so they show up in the browser
     * developer tools. Intended for development and performance debugging.
     */
    private boolean sendServerSideTimings = false;

    @Override
    public boolean isSendServerSideTimings()
    {
        return sendServerSideTimings;
    }

    public void setSendServerSideTimings(boolean aSendServerSideTimings)
    {
        sendServerSideTimings = aSendServerSideTimings;
    }
}
