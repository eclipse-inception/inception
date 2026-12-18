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
package org.eclipse.inception.agreement.measures;

import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.Assertions.within;
import static org.eclipse.inception.curation.casdiff.Tag.COMPLETE;
import static org.eclipse.inception.curation.casdiff.Tag.DIFFERENCE;
import static org.eclipse.inception.curation.casdiff.Tag.INCOMPLETE_POSITION;
import static org.eclipse.inception.curation.casdiff.Tag.USED;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Set;
import java.util.stream.StreamSupport;

import org.dkpro.statistics.agreement.IAnnotationUnit;
import org.dkpro.statistics.agreement.coding.ICodingAnnotationStudy;
import org.eclipse.inception.agreement.measures.AgreementMeasureSupport;
import org.eclipse.inception.agreement.measures.DefaultAgreementTraits;
import org.eclipse.inception.agreement.measures.fleisskappa.FleissKappaAgreementMeasureSupport;
import org.eclipse.inception.agreement.results.coding.FullCodingAgreementResult;
import org.eclipse.inception.curation.casdiff.ConfigurationSet;
import org.eclipse.inception.model.Project;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class FleissKappaAgreementMeasureTest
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

        sut = new FleissKappaAgreementMeasureSupport(annotationService, diffAdapterRegistry);
        traits = sut.createTraits();
    }

    @Test
    public void multiLinkWithRoleLabelDifference() throws Exception
    {
        when(annotationService.listSupportedFeatures(any(Project.class))).thenReturn(features);

        var result = multiLinkWithRoleLabelDifferenceTest(sut);

        var diff = result.getDiff();

        diff.print(System.out);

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

    // @Test
    // public void singleNoDifferencesWithAdditionalCasTest() throws Exception
    // {
    // PairwiseAnnotationResult<CodingAgreementResult> agreement =
    // singleNoDifferencesWithAdditionalCasTest(
    // sut);
    //
    // CodingAgreementResult result1 = agreement.getStudy("user1", "user2");
    // assertEquals(0, result1.getTotalSetCount());
    // assertEquals(0, result1.getIrrelevantSets().size());
    // assertEquals(0, result1.getRelevantSetCount());
    //
    // CodingAgreementResult result2 = agreement.getStudy("user1", "user3");
    // assertEquals(1, result2.getTotalSetCount());
    // assertEquals(0, result2.getIrrelevantSets().size());
    // assertEquals(1, result2.getRelevantSetCount());
    //
    // assertEquals(NaN, agreement.getStudy("user1", "user2").getAgreement(), 0.01);
    // assertEquals(NaN, agreement.getStudy("user1", "user3").getAgreement(), 0.01);
    // assertEquals(NaN, agreement.getStudy("user2", "user3").getAgreement(), 0.01);
    // }

    @Test
    public void twoWithoutLabelTest() throws Exception
    {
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

        assertThat(result.getAgreement()).isCloseTo(0.2, within(0.01));
    }

    @Test
    public void fullSingleCategoryAgreementWithTagsetTest() throws Exception
    {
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
