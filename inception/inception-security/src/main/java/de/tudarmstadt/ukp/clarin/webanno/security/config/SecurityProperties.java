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

import java.util.regex.Pattern;

import de.tudarmstadt.ukp.clarin.webanno.security.model.Role;

public interface SecurityProperties
{
    /**
     * @return encoded default password for the default admin user. If this is set, the system will
     *         create the admin user with the given encoded password on startup unless the user
     *         already exists.
     */
    String getDefaultAdminPassword();

    /**
     * @return whether to create the default admin user with {@link Role#ROLE_REMOTE}. Has no effect
     *         if the user already exists and is ignored if {@link #getDefaultAdminPassword} is not
     *         also set.
     */
    boolean isDefaultAdminRemoteAccess();

    /**
     * @return username for the default admin user.
     */
    String getDefaultAdminUsername();

    int getMinimumPasswordLength();

    int getMaximumPasswordLength();

    int getMinimumUsernameLength();

    int getMaximumUsernameLength();

    Pattern getUsernamePattern();

    Pattern getPasswordPattern();

    boolean isSpaceAllowedInUsername();
}
