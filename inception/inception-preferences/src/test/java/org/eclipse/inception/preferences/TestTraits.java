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
package org.eclipse.inception.preferences;

import java.util.List;

import org.eclipse.inception.preferences.PreferenceValue;

public class TestTraits
    implements PreferenceValue
{
    private static final long serialVersionUID = 3910415681988129881L;

    private boolean testBoolean;
    private String testString;
    private List<String> testList;

    public boolean isTestBoolean()
    {
        return testBoolean;
    }

    public void setTestBoolean(boolean aTestBoolean)
    {
        testBoolean = aTestBoolean;
    }

    public String getTestString()
    {
        return testString;
    }

    public void setTestString(String aTestString)
    {
        testString = aTestString;
    }

    public List<String> getTestList()
    {
        return testList;
    }

    public void setTestList(List<String> aTestList)
    {
        testList = aTestList;
    }
}
