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
package de.tudarmstadt.ukp.inception.support.json;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/**
 * Reads an inline JSON property back into a {@link String} holding its JSON text. The counterpart
 * for serialization is {@link com.fasterxml.jackson.annotation.JsonRawValue @JsonRawValue}.
 *
 * @see <a href=
 *      "https://cassiomolin.com/2017/01/24/deserializing-json-property-as-string-with-jackson/">
 *      Deserializing JSON property as String with Jackson</a>
 */
public class RawJsonDeserializer
    extends ValueDeserializer<String>
{
    @Override
    public String deserialize(JsonParser aParser, DeserializationContext aContext)
    {
        return aContext.readTree(aParser).toString();
    }
}
