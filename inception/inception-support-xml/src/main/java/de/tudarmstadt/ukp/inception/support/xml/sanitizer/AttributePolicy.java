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
package de.tudarmstadt.ukp.inception.support.xml.sanitizer;

import java.util.Optional;

public class AttributePolicy
{
    protected final AttributeAction action;

    public AttributePolicy(AttributeAction aAction)
    {
        action = aAction;
    }

    public AttributeAction getAction()
    {
        return action;
    }

    public Optional<AttributeAction> apply(String aValue)
    {
        return Optional.ofNullable(action);
    }

    public static boolean isUndefined(AttributePolicy aPolicy)
    {
        if (aPolicy == null) {
            return true;
        }

        if (aPolicy.action == null) {
            return true;
        }

        return false;
    }

    @Override
    public String toString()
    {
        if (action == null) {
            return "UNDEFINED";
        }

        return action.toString();
    }
}
