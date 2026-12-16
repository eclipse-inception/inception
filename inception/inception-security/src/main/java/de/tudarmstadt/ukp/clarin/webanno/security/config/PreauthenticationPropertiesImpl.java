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
package de.tudarmstadt.ukp.clarin.webanno.security.config;

import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;

import de.tudarmstadt.ukp.clarin.webanno.security.model.Role;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.clarin.webanno.security.preauth.ShibbolethRequestHeaderAuthenticationFilter;

/**
 * This class is exposed as a Spring Component via {@link SecurityAutoConfiguration}.
 * <p>
 * There are additional pre-auth settings which are handled directly by the
 * {@link ShibbolethRequestHeaderAuthenticationFilter}.
 */
@ConfigurationProperties("auth.preauth")
public class PreauthenticationPropertiesImpl
    implements PreauthenticationProperties
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    /**
     * URL to call after logging out to also sign out of external authentication.
     */
    private String logoutUrl;

    private NewUser newuser = new NewUser();

    public static class NewUser
    {
        /**
         * Default roles for new users (comma separated). The {@code ROLE_USER} role is always
         * added, even if not specified explicitly. Adding {@code ROLE_PROJECT_CREATOR} allows all
         * auto-created users to create their own projects.
         */
        private List<String> roles = new ArrayList<>();

        public List<String> getRoles()
        {
            return roles;
        }

        public void setRoles(List<String> aRoles)
        {
            roles = aRoles;
        }
    }

    @Override
    public Optional<String> getLogoutUrl()
    {
        return Optional.ofNullable(logoutUrl);
    }

    @Override
    public void setLogoutUrl(String aLogoutUrl)
    {
        logoutUrl = aLogoutUrl;
    }

    public NewUser getNewuser()
    {
        return newuser;
    }

    public void setNewuser(NewUser aNewuser)
    {
        newuser = aNewuser;
    }

    @Override
    public Set<Role> getNewUserRoles(User aUser)
    {
        var roles = new HashSet<Role>();
        roles.add(Role.ROLE_USER);
        for (var roleName : newuser.getRoles()) {
            try {
                roles.add(Role.valueOf(roleName));
            }
            catch (IllegalArgumentException e) {
                LOG.debug("Ignoring unknown default role [{}] for user [{}]", roleName,
                        aUser.getUsername());
            }
        }
        return roles;
    }
}
