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
package de.tudarmstadt.ukp.clarin.webanno.webapp.remoteapi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("remote-api")
public class RemoteApiProperties
{
    /**
     * Enable the remote API. When enabled, the role {@code ROLE_REMOTE} can be assigned to a user
     * to grant access to the remote API. The remote API is disabled by default.
     */
    private boolean enabled = false;

    private HttpBasicProperties httpBasic = new HttpBasicProperties();
    private OAuth2Properties oauth2 = null;

    public boolean isEnabled()
    {
        boolean enabledViaLegacySystemProperty = "true"
                .equals(System.getProperty("webanno.remote-api.enable"));

        return enabled || enabledViaLegacySystemProperty;
    }

    public void setEnabled(boolean aRemoteApiEnabled)
    {
        enabled = aRemoteApiEnabled;
    }

    public HttpBasicProperties getHttpBasic()
    {
        return httpBasic;
    }

    public void setHttpBasic(HttpBasicProperties aHttpBasic)
    {
        httpBasic = aHttpBasic;
    }

    public OAuth2Properties getOauth2()
    {
        return oauth2;
    }

    public void setOauth2(OAuth2Properties aOauth2)
    {
        oauth2 = aOauth2;
    }

    public static class HttpBasicProperties
    {
        /**
         * Enable HTTP basic authentication for the remote API.
         */
        private boolean enabled = true;

        public boolean isEnabled()
        {
            return enabled;
        }

        public void setEnabled(boolean aEnabled)
        {
            enabled = aEnabled;
        }
    }

    public static class OAuth2Properties
    {
        /**
         * Enable OAuth2 authentication for the remote API.
         */
        private boolean enabled = false;

        /**
         * Claim containing the username. Defaults to {@code sub}.
         */
        private String userNameAttribute;

        /**
         * Client ID used by the OAuth2 IdP. Mandatory if OAuth2 is enabled.
         */
        private String realm;

        public boolean isEnabled()
        {
            return enabled;
        }

        public void setEnabled(boolean aEnabled)
        {
            enabled = aEnabled;
        }

        public String getUserNameAttribute()
        {
            return userNameAttribute;
        }

        public void setUserNameAttribute(String aUserNameAttribute)
        {
            userNameAttribute = aUserNameAttribute;
        }

        public void setRealm(String aRealm)
        {
            realm = aRealm;
        }

        public String getRealm()
        {
            return realm;
        }
    }
}
