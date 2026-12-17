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
package de.tudarmstadt.ukp.inception.support.yaml;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.dataformat.yaml.YAMLFactory;

public class YamlUtil
{
    private static final ObjectMapper OBJECT_MAPPER;

    static {
        OBJECT_MAPPER = new ObjectMapper(new YAMLFactory());
    }

    public static ObjectMapper getObjectMapper()
    {
        return OBJECT_MAPPER;
    }

    public static <T> T fromYamlStream(Class<T> aClass, InputStream aSrc) throws IOException
    {
        return getObjectMapper().readValue(aSrc, aClass);
    }

    public static String toYamlString(Object aObject) throws IOException
    {
        return toYamlString(getObjectMapper(), false, aObject);
    }

    public static String toYamlString(ObjectMapper aMapper, boolean aPretty, Object aObject)
        throws IOException
    {
        var out = new StringWriter();

        try (var yamlGenerator = aMapper.createGenerator(out)) {
            // if (aPretty) {
            // yamlGenerator.setPrettyPrinter(new DefaultPrettyPrinter()
            // .withObjectIndenter(new DefaultIndenter().withLinefeed("\n")));
            // }

            yamlGenerator.writePOJO(aObject);
        }

        return out.toString();
    }
}
