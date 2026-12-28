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
package org.eclipse.inception.support.uima;

import static java.util.Arrays.asList;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.reflect.MethodUtils;
import org.apache.uima.cas.CAS;
import org.apache.uima.cas.Feature;
import org.apache.uima.cas.FeatureStructure;
import org.apache.uima.cas.Type;
import org.apache.uima.fit.util.CasUtil;
import org.apache.uima.fit.util.FSUtil;
import org.apache.uima.jcas.JCas;
import org.apache.uima.jcas.cas.TOP;

public class FeatureStructureBuilder<T extends FeatureStructure>
{
    private final CAS cas;
    private final Type type;
    private final Map<String, Object> features;

    public FeatureStructureBuilder(CAS aCas, Type aType)
    {
        cas = aCas;
        type = aType;
        features = new HashMap<>();
    }

    public FeatureStructureBuilder<T> withFeature(String aName, Object aValue)
    {
        features.put(aName, aValue);
        return this;
    }

    public FeatureStructureBuilder<T> withFeature(String aName, Object aValue,
            Object... aAdditionalValues)
    {
        var values = new ArrayList<Object>();
        values.add(aValue);
        values.addAll(asList(aAdditionalValues));
        features.put(aName, values);
        return this;
    }

    public FeatureStructureBuilder<T> withFeature(Feature aFeature, Object aValue)
    {
        features.put(aFeature.getShortName(), aValue);
        return this;
    }

    public T buildWithoutAddingToIndexes()
    {
        T subject = cas.createFS(type);

        for (Entry<String, Object> fv : features.entrySet()) {
            setFeature(subject, fv.getKey(), fv.getValue());
        }

        return subject;
    }

    public T buildAndAddToIndexes()
    {
        T subject = buildWithoutAddingToIndexes();
        cas.addFsToIndexes(subject);
        return subject;
    }

    private void setFeature(FeatureStructure aFS, String aName, Object aValue)
    {
        if (aValue == null) {
            FSUtil.setFeature(aFS, aName, (FeatureStructure) null);
            return;
        }

        try {
            boolean isFeatureStructureValue = FeatureStructure.class
                    .isAssignableFrom(aValue.getClass());
            boolean isFeatureStructureVarArgValue = aValue.getClass().isArray()
                    && FeatureStructure.class
                            .isAssignableFrom(aValue.getClass().getComponentType());

            // Workaround for https://issues.apache.org/jira/browse/LANG-1597
            if (isFeatureStructureValue || isFeatureStructureVarArgValue) {
                // MethodUtils.invokeStaticMethod has a "bug" that vararg methods are only
                // properly found/matched if the parameter value type or the supertype of the
                // parameter value matches the varargs type. So here we have FeatureStructure...
                // as the varargs definition, but we may want to set a value of type Annotation
                // and from Annotation to FeatureStructure is a long way through the inheritance
                // hierarchy.
                // Note: commons-lang3 3.22.0 still fails on arrays (e.g. Annotation[]) - only a
                // single value works without this workaround.
                MethodUtils.invokeStaticMethod(FSUtil.class, "setFeature",
                        new Object[] { aFS, aName, aValue }, new Class[] { FeatureStructure.class,
                                String.class, FeatureStructure[].class });
                return;
            }

            // Workaround for https://issues.apache.org/jira/browse/LANG-1596
            // Note: we probable need to add this workaround for more types...
            // Note: commons-lang3 3.22.0 still fails on Boolean[] and boolean[] - only a single
            // Boolean works without this workaround.
            if (aValue instanceof Boolean) {
                FSUtil.setFeature(aFS, aName, (boolean) aValue);
                return;
            }
            if (aValue instanceof Boolean[]) {
                FSUtil.setFeature(aFS, aName, ArrayUtils.toPrimitive((Boolean[]) aValue));
                return;
            }
            if (aValue instanceof boolean[]) {
                FSUtil.setFeature(aFS, aName, (boolean[]) aValue);
                return;
            }

            MethodUtils.invokeStaticMethod(FSUtil.class, "setFeature", aFS, aName, aValue);
        }
        catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
            throw new IllegalArgumentException("Cannot set feature [" + aName + "]", e);
        }
    }

    public static FeatureStructureBuilder<FeatureStructure> buildFS(JCas aJCas, String aType)
    {
        return buildFS(aJCas.getCas(), aType);
    }

    public static FeatureStructureBuilder<FeatureStructure> buildFS(JCas aJCas,
            Class<? extends TOP> aType)
    {
        return buildFS(aJCas.getCas(), aType);
    }

    public static FeatureStructureBuilder<FeatureStructure> buildFS(CAS aCas, String aType)
    {
        return new FeatureStructureBuilder<FeatureStructure>(aCas, CasUtil.getType(aCas, aType));
    }

    public static FeatureStructureBuilder<FeatureStructure> buildFS(CAS aCas,
            Class<? extends TOP> aType)
    {
        return new FeatureStructureBuilder<FeatureStructure>(aCas, CasUtil.getType(aCas, aType));
    }

    public CAS getCas()
    {
        return cas;
    }
}
