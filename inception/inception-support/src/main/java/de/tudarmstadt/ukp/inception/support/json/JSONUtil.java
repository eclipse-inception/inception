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

import static java.util.stream.Collectors.toList;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.net.URL;
import java.util.List;

import org.apache.commons.io.FileUtils;

import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.dialect.Dialects;

import de.tudarmstadt.ukp.inception.support.logging.LogMessage;
import tools.jackson.core.SerializableString;
import tools.jackson.core.StreamReadConstraints;
import tools.jackson.core.io.CharacterEscapes;
import tools.jackson.core.io.SerializedString;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.cfg.EnumFeature;
import tools.jackson.databind.json.JsonMapper;

public class JSONUtil
{
    private static final JsonMapper J3_MAPPER;

    static {
        var j3JsonFactory = JsonFactory.builder() //
                .streamReadConstraints(StreamReadConstraints.builder() //
                        .maxStringLength(250_000_000) //
                        .build()) //
                .build();
        J3_MAPPER = JsonMapper.builder(j3JsonFactory) //
                .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS) //
                // .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY) //
                .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES) //
                .enable(EnumFeature.READ_UNKNOWN_ENUM_VALUES_USING_DEFAULT_VALUE) //
                .disable(EnumFeature.READ_ENUMS_USING_TO_STRING) //
                .disable(EnumFeature.WRITE_ENUMS_USING_TO_STRING) //
                .enable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS) //
                .build();
    }

    /**
     * Convert Java objects into JSON format and write it to a file
     * 
     * @param aMapper
     *            the object mapper to be used
     * @param aObject
     *            the object.
     * @param aFile
     *            the file
     * @throws IOException
     *             if an I/O error occurs.
     */
    public static void generatePrettyJson(ObjectMapper aMapper, Object aObject, File aFile)
        throws IOException
    {
        FileUtils.writeStringToFile(aFile, toPrettyJsonString(aMapper, aObject), "UTF-8");
    }

    public static void generatePrettyJson(Object aObject, File aFile) throws IOException
    {
        FileUtils.writeStringToFile(aFile, toPrettyJsonString(aObject), "UTF-8");
    }

    public static String toPrettyJsonString(ObjectMapper aMapper, Object aObject) throws IOException
    {
        return toJsonString(aMapper, true, aObject);
    }

    public static String toJsonString(Object aObject) throws IOException
    {
        return toJsonString(getObjectMapper(), false, aObject);
    }

    public static String toJsonString(ObjectMapper aMapper, boolean aPretty, Object aObject)
        throws IOException
    {
        if (aPretty) {
            return aMapper.writerWithDefaultPrettyPrinter().writeValueAsString(aObject);
        }
        return aMapper.writeValueAsString(aObject);
    }

    public static JsonNode fromJsonString(String aJSON) throws IOException
    {
        if (aJSON == null) {
            return null;
        }

        return getObjectMapper().readTree(aJSON);
    }

    public static <T> T fromJsonString(Class<T> aClass, String aJSON) throws IOException
    {
        if (aJSON == null) {
            return null;
        }

        return getObjectMapper().readValue(aJSON, aClass);
    }

    public static <T> T fromJsonString(Class<T> aClass, String aJSON, T aDefaultValue)
    {
        if (aJSON == null) {
            return aDefaultValue;
        }

        try {
            return getObjectMapper().readValue(aJSON, aClass);
        }
        catch (Exception e) {
            return aDefaultValue;
        }
    }

    public static <T> T fromValidatedJsonString(Class<T> aClass, String aJSON, Schema aSchema)
        throws IOException
    {
        if (aJSON == null) {
            return null;
        }

        var mapper = getObjectMapper();
        var jsonNode = mapper.readTree(aJSON);
        var errors = aSchema.validate(jsonNode);
        if (!errors.isEmpty()) {
            throw new IOException(
                    "JSON does not match JSON schema: " + errors.iterator().next().getMessage());
        }

        return mapper.treeToValue(jsonNode, aClass);
    }

    public static <T> T fromJsonStream(Class<T> aClass, InputStream aSrc) throws IOException
    {
        return getObjectMapper().readValue(aSrc, aClass);
    }

    public static String toPrettyJsonString(Object aObject) throws IOException
    {
        return toPrettyJsonString(getObjectMapper(), aObject);
    }

    public static ObjectMapper getObjectMapper()
    {
        return J3_MAPPER;
    }

    public static String toInterpretableJsonString(Object aObject) throws IOException
    {
        var out = new StringWriter();
        try (var jsonGenerator = JSONUtil.getObjectMapper().createGenerator(out)) {
            jsonGenerator.setCharacterEscapes(JavaScriptCharacterEscapes.get());
            jsonGenerator.writePOJO(aObject);
        }
        return out.toString();
    }

    public static String toInterpretableJsonString(JsonNode aTree) throws IOException
    {
        var out = new StringWriter();
        try (var jsonGenerator = JSONUtil.getObjectMapper().createGenerator(out)) {
            jsonGenerator.setCharacterEscapes(JavaScriptCharacterEscapes.get());
            jsonGenerator.writeTree(aTree);
        }
        return out.toString();
    }

    public static Schema loadJsonSchema(InputStream aSource)
    {
        return SchemaRegistry.withDialect(Dialects.getDraft202012()).getSchema(aSource);
    }

    public static List<LogMessage> validateJsonString(URL aSchemaUrl, String aJsonString)
        throws IOException
    {
        try (var schemaStream = aSchemaUrl.openStream()) {
            var jsonNode = getObjectMapper().readTree(aJsonString);
            var jsonSchema = loadJsonSchema(schemaStream);
            return jsonSchema.validate(jsonNode).stream() //
                    .map(e -> LogMessage.error(JSONUtil.class, "%s", e.getMessage())) //
                    .collect(toList());
        }
    }

    private static class JavaScriptCharacterEscapes
        extends CharacterEscapes
    {
        private static final long serialVersionUID = -2189758484099286957L;
        private final int[] asciiEscapes = standardAsciiEscapesForJSON();

        public static final JavaScriptCharacterEscapes INSTANCE = new JavaScriptCharacterEscapes();

        public static JavaScriptCharacterEscapes get()
        {
            return INSTANCE;
        }

        @Override
        public SerializableString getEscapeSequence(int aCh)
        {
            switch (aCh) {
            case '\u2028':
                return new SerializedString("\\u2028");
            case '\u2029':
                return new SerializedString("\\u2029");
            default:
                return null;
            }
        }

        @Override
        public int[] getEscapeCodesForAscii()
        {
            return asciiEscapes;
        }
    }
}
