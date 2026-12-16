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
package de.tudarmstadt.ukp.inception.feature.lookup;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import de.tudarmstadt.ukp.inception.security.client.auth.AuthenticationTraits;
import de.tudarmstadt.ukp.inception.security.client.auth.AuthenticationType;

/**
 * Traits for lookup features.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class LookupFeatureTraits
    implements Serializable
{
    private static final long serialVersionUID = -8450181605003189055L;

    private String remoteUrl;
    private int limit = 100;
    private boolean includeQueryContext = true;
    private AuthenticationType authenticationType;
    private AuthenticationTraits authentication;

    public void setRemoteUrl(String aRemoteUrl)
    {
        remoteUrl = aRemoteUrl;
    }

    public String getRemoteUrl()
    {
        return remoteUrl;
    }

    public AuthenticationType getAuthenticationType()
    {
        return authenticationType;
    }

    public void setAuthenticationType(AuthenticationType aAuthenticationType)
    {
        authenticationType = aAuthenticationType;
    }

    public AuthenticationTraits getAuthentication()
    {
        return authentication;
    }

    public void setAuthentication(AuthenticationTraits aAuthentication)
    {
        authentication = aAuthentication;
    }

    public int getLimit()
    {
        return limit;
    }

    public void setLimit(int aLimit)
    {
        limit = aLimit;
    }

    public boolean isIncludeQueryContext()
    {
        return includeQueryContext;
    }

    public void setIncludeQueryContext(boolean aIncludeQueryContext)
    {
        includeQueryContext = aIncludeQueryContext;
    }
}
