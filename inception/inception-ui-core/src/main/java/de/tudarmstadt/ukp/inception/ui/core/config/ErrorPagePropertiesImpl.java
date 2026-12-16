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

@ConfigurationProperties("ui.error-page")
public class ErrorPagePropertiesImpl
    implements ErrorPageProperties
{
    /**
     * Disable display of information about operating system, Java version, etc. on the error page.
     * While this information is useful for local users when reporting bugs, security-conscious
     * administrators running {product-name} as a service may want to enable hiding the details to
     * avoid information about their system being exposed.
     */
    private boolean hideDetails;

    @Override
    public boolean isHideDetails()
    {
        return hideDetails;
    }

    public void setHideDetails(boolean aHideDetails)
    {
        hideDetails = aHideDetails;
    }
}
