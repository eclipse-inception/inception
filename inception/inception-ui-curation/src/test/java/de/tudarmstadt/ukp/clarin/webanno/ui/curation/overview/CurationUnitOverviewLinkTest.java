/*
 * Licensed to the Technische Universität Darmstadt under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The Technische Universität Darmstadt
 * licenses this file to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.tudarmstadt.ukp.clarin.webanno.ui.curation.overview;

import static de.tudarmstadt.ukp.clarin.webanno.ui.curation.overview.CurationUnitOverviewLink.isInRange;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CurationUnitOverviewLinkTest
{
    @Test
    void thatUnitsOverlappingTheWindowAreInRange()
    {
        assertThat(isInRange(new CurationUnit(10, 20, 1), 10, 20)).isTrue();
        assertThat(isInRange(new CurationUnit(10, 20, 1), 15, 30)).as("partially visible").isTrue();
        assertThat(isInRange(new CurationUnit(0, 100, 1), 20, 30)).as("wrapped into rows").isTrue();
    }

    @Test
    void thatUnitsOutsideTheWindowAreNotInRange()
    {
        assertThat(isInRange(new CurationUnit(0, 10, 1), 10, 20)).isFalse();
        assertThat(isInRange(new CurationUnit(20, 30, 1), 10, 20)).isFalse();
    }

    @Test
    void thatEmptyUnitsAtTheWindowBoundaryAreInRange()
    {
        assertThat(isInRange(new CurationUnit(10, 10, 1), 10, 20)).isTrue();
        assertThat(isInRange(new CurationUnit(30, 30, 1), 10, 20)).isFalse();
    }
}
