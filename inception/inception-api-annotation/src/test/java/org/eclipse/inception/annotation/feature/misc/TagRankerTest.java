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
package org.eclipse.inception.annotation.feature.misc;

import static java.util.Arrays.asList;
import static java.util.Collections.emptyList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;

import org.eclipse.inception.annotation.feature.misc.TagRanker;
import org.eclipse.inception.model.ReorderableTag;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class TagRankerTest
{
    private TagRanker sut;

    @BeforeEach
    public void setup()
    {
        sut = new TagRanker();
        sut.setMaxResults(10);
        sut.setTagCreationAllowed(false);
    }

    @Test
    public void thatReorderedTagsComeFirst()
    {
        List<ReorderableTag> tagset = asList( //
                new ReorderableTag("normal", false), //
                new ReorderableTag("reordered", true));

        List<ReorderableTag> result = sut.rank("", tagset);

        assertThat(result) //
                .extracting(ReorderableTag::getName) //
                .containsExactly("reordered", "normal");
    }

    @Test
    public void thatNewTagIsNotOfferedWhenItDoesNotExistYet()
    {
        sut.setTagCreationAllowed(false);

        List<ReorderableTag> result = sut.rank("test", emptyList());

        assertThat(result).isEmpty();
    }

    @Test
    public void thatNewTagIsOfferedWhenItDoesNotExistYet()
    {
        sut.setTagCreationAllowed(true);

        List<ReorderableTag> result = sut.rank("new", emptyList());

        assertThat(result) //
                .extracting(ReorderableTag::getName) //
                .containsExactly("new");
    }

    @Test
    public void thatNewTagOfferedBeforeReorderedTags()
    {
        sut.setTagCreationAllowed(true);

        List<ReorderableTag> tagset = asList( //
                new ReorderableTag("normal", false), //
                new ReorderableTag("reordered", true));

        List<ReorderableTag> result = sut.rank("nor", tagset);

        assertThat(result) //
                .extracting(ReorderableTag::getName) //
                .containsExactly("nor", "reordered", "normal");
    }

    @Test
    public void thatExistingTagIsOfferedFirstWhenCreationIsAllowed()
    {
        sut.setTagCreationAllowed(true);

        List<ReorderableTag> tagset = asList( //
                new ReorderableTag("normal", false), //
                new ReorderableTag("reordered", true));

        List<ReorderableTag> result = sut.rank("normal", tagset);

        assertThat(result) //
                .extracting(ReorderableTag::getName, ReorderableTag::getDescription) //
                .containsExactly( //
                        tuple("normal", null), //
                        tuple("reordered", null));
    }
}
