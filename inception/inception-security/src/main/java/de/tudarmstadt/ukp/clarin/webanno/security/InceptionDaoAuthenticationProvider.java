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
package de.tudarmstadt.ukp.clarin.webanno.security;

import static de.tudarmstadt.ukp.clarin.webanno.security.UserDao.EMPTY_PASSWORD;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

public class InceptionDaoAuthenticationProvider
    extends DaoAuthenticationProvider
{
    public InceptionDaoAuthenticationProvider(UserDetailsService aUserDetailsService)
    {
        super(aUserDetailsService);
    }

    @Override
    protected void additionalAuthenticationChecks(UserDetails aUserDetails,
            UsernamePasswordAuthenticationToken aAuthentication)
        throws AuthenticationException
    {
        var presentedPassword = aAuthentication.getCredentials().toString();

        // Users which are created through the pre-auth mechanism end up with an empty password.
        // So we do not want to accept these blank passwords when we have a non-preauth login.
        if (presentedPassword == null || EMPTY_PASSWORD.equals(presentedPassword)) {
            throw new BadCredentialsException(messages.getMessage(
                    "AbstractUserDetailsAuthenticationProvider.badCredentials", "Bad credentials"));
        }

        super.additionalAuthenticationChecks(aUserDetails, aAuthentication);
    }
}
