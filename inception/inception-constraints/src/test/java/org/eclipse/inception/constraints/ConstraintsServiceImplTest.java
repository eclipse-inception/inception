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
package org.eclipse.inception.constraints;

import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.inception.constraints.ConstraintsServiceImpl.mergeConstraintSets;

import java.util.Map;

import org.eclipse.inception.constraints.model.Condition;
import org.eclipse.inception.constraints.model.ParsedConstraints;
import org.eclipse.inception.constraints.model.Restriction;
import org.eclipse.inception.constraints.model.Rule;
import org.eclipse.inception.constraints.model.Scope;
import org.junit.jupiter.api.Test;

class ConstraintsServiceImplTest
{
    @Test
    void testMergeConstraintSets() throws Exception
    {
        var rule1 = new Rule(new Condition("foo", "lala"), new Restriction("fee", "lili"));
        var set1 = new ParsedConstraints(Map.of("Foo", "some.Foo"),
                asList(new Scope("Foo", asList(rule1))));

        var rule2 = new Rule(new Condition("bar", "lolo"), new Restriction("faa", "lulu"));
        var set2 = new ParsedConstraints(Map.of("Bar", "some.Bar"),
                asList(new Scope("Bar", asList(rule2))));

        var merged = mergeConstraintSets(asList(set1, set2));

        assertThat(merged.getImports()) //
                .hasSize(2) //
                .containsEntry("Foo", "some.Foo") //
                .containsEntry("Bar", "some.Bar");

        assertThat(merged.getShortName("some.Foo")).isEqualTo("Foo");
        assertThat(merged.getShortName("some.Bar")).isEqualTo("Bar");

        assertThat(merged.getScopes()) //
                .extracting(Scope::getScopeName) //
                .containsExactlyInAnyOrder("Foo", "Bar");

        assertThat(merged.getScopeByName("Foo")) //
                .extracting(Scope::getScopeName) //
                .isEqualTo("Foo");
        assertThat(merged.getScopeByName("Foo").getRules()) //
                .containsExactly(rule1);

        assertThat(merged.getScopeByName("Bar")) //
                .extracting(Scope::getScopeName) //
                .isEqualTo("Bar");
        assertThat(merged.getScopeByName("Bar").getRules()) //
                .containsExactly(rule2);
    }
}
