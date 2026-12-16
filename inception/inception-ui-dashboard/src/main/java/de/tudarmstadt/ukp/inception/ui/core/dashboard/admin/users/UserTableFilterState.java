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
package de.tudarmstadt.ukp.inception.ui.core.dashboard.admin.users;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class UserTableFilterState
    implements Serializable
{
    private static final long serialVersionUID = -6340607235253080789L;

    private String username;
    private final List<UserState> states = new ArrayList<>();

    public List<UserState> getStates()
    {
        return states;
    }

    public void setState(List<UserState> states)
    {
        states.clear();
        if (states != null) {
            states.addAll(states);
        }
    }

    public String getUsername()
    {
        return username;
    }

    public void setUsername(String aUsername)
    {
        username = aUsername;
    }
}
