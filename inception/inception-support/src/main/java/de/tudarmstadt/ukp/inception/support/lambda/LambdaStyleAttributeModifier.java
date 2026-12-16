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
package de.tudarmstadt.ukp.inception.support.lambda;

import java.util.Map;
import java.util.function.Function;

import org.apache.wicket.StyleAttributeModifier;
import org.danekja.java.util.function.serializable.SerializableFunction;

public class LambdaStyleAttributeModifier
    extends StyleAttributeModifier
{
    private static final long serialVersionUID = 5428146771071453801L;

    private final Function<Map<String, String>, Map<String, String>> fnUpdate;

    public LambdaStyleAttributeModifier(
            SerializableFunction<Map<String, String>, Map<String, String>> aFnUpdate)
    {
        super();
        fnUpdate = aFnUpdate;
    }

    @Override
    protected Map<String, String> update(Map<String, String> aOldStyles)
    {
        return fnUpdate.apply(aOldStyles);
    }
}
