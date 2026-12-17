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
package de.tudarmstadt.ukp.inception.assistant.model;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnore;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.assistant.CommandDispatcher;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.AnnotationEditorContext;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.ToolUtils;
import de.tudarmstadt.ukp.inception.support.json.JSONUtil;

public record MToolCall(String id, String actor, @JsonIgnore Object instance,
        @JsonIgnore Method method, @JsonIgnore boolean stop, String name,
        Map<String, Object> arguments)
{
    private MToolCall(Builder builder)
    {
        this(builder.id, builder.actor, builder.instance, builder.method, builder.stop,
                builder.name, new LinkedHashMap<>(builder.arguments));
    }

    public Object invoke(User aSessionOwner, Project aProject, SourceDocument aDocument,
            String aDataOwner, CommandDispatcher aCommandDispatcher)
        throws Exception
    {
        var mapper = JSONUtil.getObjectMapper();
        var params = new ArrayList<Object>();
        for (var param : method().getParameters()) {
            if (ToolUtils.isParameter(param)) {
                var paramName = ToolUtils.getParameterName(param);
                var paramValue = arguments().get(paramName);

                // Convert parameter value to the expected type using Jackson
                // This handles LinkedHashMap -> POJO and List<LinkedHashMap> -> List<POJO>
                var expectedType = mapper.getTypeFactory()
                        .constructType(param.getParameterizedType());
                var convertedValue = mapper.convertValue(paramValue, expectedType);
                params.add(convertedValue);
                continue;
            }

            if (param.getType().isAssignableFrom(AnnotationEditorContext.class)) {
                params.add(AnnotationEditorContext.builder() //
                        .withDataOwner(aDataOwner) //
                        .withProject(aProject) //
                        .withDocument(aDocument) //
                        .withSessionOwner(aSessionOwner) //
                        .build());
            }
            else if (param.getType().isAssignableFrom(CommandDispatcher.class)) {
                params.add(aCommandDispatcher);
            }
            else if (param.getType().isAssignableFrom(Project.class)) {
                params.add(aProject);
            }
            else if (param.getType().isAssignableFrom(SourceDocument.class)) {
                params.add(aDocument);
            }
            else {
                throw new IllegalStateException("Injection of parameter [" + param.getName()
                        + "] of type [" + param.getType() + "] not supported.");
            }
        }

        return method.invoke(instance, params.toArray(Object[]::new));
    }

    @Override
    public final String toString()
    {
        return method.toGenericString();
    }

    public static Builder builder()
    {
        return new Builder();
    }

    public static final class Builder
    {
        private String id;
        private Object instance;
        private String name;
        private Method method;
        private String actor;
        private boolean stop;
        private Map<String, Object> arguments = new LinkedHashMap<>();

        private Builder()
        {
        }

        public Builder withId(String aId)
        {
            id = aId;
            return this;
        }

        public Builder withActor(String aActor)
        {
            actor = aActor;
            return this;
        }

        public Builder withInstance(Object aInstance)
        {
            instance = aInstance;
            return this;
        }

        public Builder withName(String aName)
        {
            this.name = aName;
            return this;
        }

        public Builder withMethod(Method aMethod)
        {
            this.method = aMethod;
            return this;
        }

        public Builder withStop(boolean aStop)
        {
            this.stop = aStop;
            return this;
        }

        public Builder withArguments(Map<String, Object> aArguments)
        {
            arguments.clear();
            if (aArguments != null) {
                arguments.putAll(aArguments);
            }
            return this;
        }

        public MToolCall build()
        {
            return new MToolCall(this);
        }
    }
}
