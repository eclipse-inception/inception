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
package de.tudarmstadt.ukp.clarin.webanno.agreement.measures;

import static de.tudarmstadt.ukp.clarin.webanno.curation.casdiff.Tag.COMPLETE;
import static de.tudarmstadt.ukp.clarin.webanno.curation.casdiff.Tag.DIFFERENCE;
import static de.tudarmstadt.ukp.clarin.webanno.curation.casdiff.Tag.INCOMPLETE_POSITION;
import static de.tudarmstadt.ukp.clarin.webanno.curation.casdiff.Tag.USED;
import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Set;
import java.util.stream.StreamSupport;

import org.dkpro.statistics.agreement.IAnnotationUnit;
import org.dkpro.statistics.agreement.coding.ICodingAnnotationStudy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import de.tudarmstadt.ukp.clarin.webanno.agreement.AgreementSummary;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.gwetac2.GwetAC2AgreementMeasureSupport;
import de.tudarmstadt.ukp.clarin.webanno.agreement.results.coding.FullCodingAgreementResult;
import de.tudarmstadt.ukp.clarin.webanno.curation.casdiff.ConfigurationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.Tag;
import de.tudarmstadt.ukp.clarin.webanno.model.TagSet;

public class GwetAC2AgreementMeasureTest
    extends AgreementMeasureTestSuite_ImplBase
{
    private AgreementMeasureSupport<DefaultAgreementTraits, //
            FullCodingAgreementResult, ICodingAnnotationStudy> sut;
    private DefaultAgreementTraits traits;

    @Override
    @BeforeEach
    public void setup()
    {
        super.setup();

        sut = new GwetAC2AgreementMeasureSupport(annotationService, diffAdapterRegistry);
        traits = sut.createTraits();
    }

    @Test
    public void multiLinkWithRoleLabelDifference() throws Exception
    {
        when(annotationService.listSupportedFeatures(any(Project.class))).thenReturn(features);

        var result = multiLinkWithRoleLabelDifferenceTest(sut);

        var diff = result.getDiff();

        assertThat(diff.size()).isEqualTo(3);
        assertThat(diff.getDifferingConfigurationSets()).isEmpty();
        assertThat(diff.getIncompleteConfigurationSets()).hasSize(2);

        assertThat(result.getAgreement()).isNaN();
    }

    @Test
    public void twoEmptyCasTest() throws Exception
    {
        var result = twoEmptyCasTest(sut);

        var diff = result.getDiff();

        assertThat(diff.size()).isEqualTo(0);
        assertThat(diff.getDifferingConfigurationSets()).isEmpty();
        assertThat(diff.getIncompleteConfigurationSets()).isEmpty();

        assertThat(result.getAgreement()).isNaN();
        assertThat(result.getIncompleteSetsByPosition()).isEmpty();
    }

    /**
     * With a nominal distance function, AC2 reduces to AC1. Excluding the incomplete positions
     * yields the same two-item study as the Cohen/AC1 tests, so the coefficient must match AC1's
     * 0.2727 on that study.
     */
    @Test
    public void twoWithoutLabel_excludeIncomplete() throws Exception
    {
        traits.setExcludeIncomplete(true);

        var result = twoWithoutLabelTest(sut, traits);

        assertThat(result.getStudy().getItems())
                .extracting(item -> StreamSupport.stream(item.getUnits().spliterator(), false)
                        .map(IAnnotationUnit::getCategory).toList())
                .containsExactly( //
                        asList("", ""), //
                        asList("A", "B"));

        assertThat(result.getAllSets()).hasSize(4);
        assertThat(result.getIrrelevantSets()).isEmpty();
        assertThat(result.getIncompleteSetsByPosition()) //
                .extracting(ConfigurationSet::getCasGroupIds, ConfigurationSet::getTags) //
                .containsExactly( //
                        tuple(Set.of("user1"), Set.of(INCOMPLETE_POSITION)), //
                        tuple(Set.of("user2"), Set.of(INCOMPLETE_POSITION)));
        assertThat(result.getIncompleteSetsByLabel()).isEmpty();
        assertThat(result.getSetsWithDifferences()) //
                .extracting(ConfigurationSet::getCasGroupIds, ConfigurationSet::getTags) //
                .containsExactly( //
                        tuple(Set.of("user1", "user2"), Set.of(DIFFERENCE, COMPLETE, USED)));
        assertThat(result.getRelevantSets()) //
                .extracting(ConfigurationSet::getCasGroupIds, ConfigurationSet::getTags) //
                .containsExactly( //
                        tuple(Set.of("user1", "user2"), Set.of(COMPLETE, USED)), //
                        tuple(Set.of("user1"), Set.of(INCOMPLETE_POSITION)), //
                        tuple(Set.of("user2"), Set.of(INCOMPLETE_POSITION)), //
                        tuple(Set.of("user1", "user2"), Set.of(DIFFERENCE, COMPLETE, USED)));

        // AC2 with nominal distance == AC1 == (0.5 - 0.3125) / (1 - 0.3125) = 0.2727...
        assertThat(result.getAgreement()).isCloseTo(0.273, within(0.01));
        assertThat(result.isScoringSingleValueItems()).isFalse();
    }

    /**
     * AC2 does not score items with a value from only one rater. When incomplete positions are not
     * excluded, those items are still part of the study, but the pairwise table must not count them
     * as used - otherwise it claims nothing was excluded while the score ignores them.
     */
    @Test
    public void twoWithoutLabel_includeIncomplete_singleValueItemsAreNotUsed() throws Exception
    {
        traits.setExcludeIncomplete(false);

        var result = twoWithoutLabelTest(sut, traits);
        var summary = AgreementSummary.of(result);

        assertThat(summary.getRelevantSetCount()).isEqualTo(4);
        assertThat(summary.getUnscoredSetCount()).isEqualTo(2);
        assertThat(summary.getUsedSetCount()).isEqualTo(2);
    }

    @Test
    public void fullSingleCategoryAgreementWithTagsetTest() throws Exception
    {
        var tagset = new TagSet(project, "tagset");
        var tag1 = new Tag(tagset, "+");
        var tag2 = new Tag(tagset, "-");
        when(annotationService.listTags(tagset)).thenReturn(asList(tag1, tag2));
        when(annotationService.listSupportedFeatures(any(Project.class))).thenReturn(features);

        var result = fullSingleCategoryAgreementWithTagset(sut, traits);

        var item1 = result.getStudy().getItem(0);
        assertThat(item1.getUnit(0).getCategory()).isEqualTo("+");

        assertThat(result.getAllSets()).hasSize(1);
        assertThat(result.getIrrelevantSets()).isEmpty();
        assertThat(result.getIncompleteSetsByPosition()).isEmpty();
        assertThat(result.getIncompleteSetsByLabel()).isEmpty();
        assertThat(result.getSetsWithDifferences()).isEmpty();
        assertThat(result.getRelevantSets()).hasSize(1);
        assertThat(result.getAgreement()).isCloseTo(1.0, within(0.01));
    }
}
