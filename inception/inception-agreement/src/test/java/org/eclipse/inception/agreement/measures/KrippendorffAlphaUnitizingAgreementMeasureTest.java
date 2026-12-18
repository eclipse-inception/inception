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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.dkpro.statistics.agreement.unitizing.IUnitizingAnnotationStudy;
import org.eclipse.inception.agreement.measures.AgreementMeasureSupport_ImplBase;
import org.eclipse.inception.agreement.measures.DefaultAgreementTraits;
import org.eclipse.inception.agreement.measures.krippendorffalphaunitizing.KrippendorffAlphaUnitizingAgreementMeasureSupport;
import org.eclipse.inception.agreement.results.unitizing.FullUnitizingAgreementResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class KrippendorffAlphaUnitizingAgreementMeasureTest
    extends AgreementMeasureTestSuite_ImplBase
{
    private AgreementMeasureSupport_ImplBase<DefaultAgreementTraits, //
            FullUnitizingAgreementResult, IUnitizingAnnotationStudy> sut;
    private DefaultAgreementTraits traits;

    @Override
    @BeforeEach
    public void setup()
    {
        super.setup();

        sut = new KrippendorffAlphaUnitizingAgreementMeasureSupport();
        traits = sut.createTraits();
    }

    @Test
    public void twoEmptyCasTest() throws Exception
    {
        var result = twoEmptyCasTest(sut);

        assertThat(result.getAgreement()).isNaN();
    }

    // @Test
    // public void singleNoDifferencesWithAdditionalCasTest() throws Exception
    // {
    // var agreement = singleNoDifferencesWithAdditionalCasTest(sut);
    //
    // assertThat(agreement.getStudy("user1", "user2").getAgreement()).isNaN();
    // assertThat(agreement.getStudy("user1", "user3").getAgreement()).isEqualTo(-4.5d);
    // assertThat(agreement.getStudy("user2", "user3").getAgreement()).isEqualTo(-4.5d);
    // }

    @Test
    public void testTwoWithoutLabel_noExcludeIncomplete() throws Exception
    {
        traits.setExcludeIncomplete(false);

        var result = twoWithoutLabelTest(sut, traits);

        assertThat(result.getAgreement()).isCloseTo(0.0, within(0.01));
    }

    @Test
    public void fullSingleCategoryAgreementWithTagsetTest() throws Exception
    {
        var result = fullSingleCategoryAgreementWithTagset(sut, traits);

        assertThat(result.getAgreement()).isCloseTo(1.0, within(0.01));
    }

    @Test
    public void multiValueStringPartialAgreementTest() throws Exception
    {
        var result = multiValueStringPartialAgreement(sut);

        assertThat(result.getAgreement()).isCloseTo(0.4893, within(0.001));
    }

    @Test
    public void selfOverlappingAgreementTest() throws Exception
    {
        var result = selfOverlappingAgreement(sut);

        assertThat(result.getAgreement()).isCloseTo(0.6783, within(0.001));
    }
}
