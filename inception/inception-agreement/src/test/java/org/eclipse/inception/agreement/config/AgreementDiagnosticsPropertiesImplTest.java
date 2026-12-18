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
package org.eclipse.inception.agreement.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.eclipse.inception.agreement.config.AgreementDiagnosticsPropertiesImpl;
import org.junit.jupiter.api.Test;

class AgreementDiagnosticsPropertiesImplTest
{
    @Test
    void thatSharesOutsideTheUnitIntervalAreRejected()
    {
        var properties = new AgreementDiagnosticsPropertiesImpl();

        assertThatIllegalArgumentException().isThrownBy(() -> properties.setSkewThreshold(-0.1))
                .withMessageContaining("agreement.diagnostics.skew-threshold");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> properties.setMarginalAsymmetryThreshold(1.5));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> properties.setBoundaryDisagreementThreshold(Double.NaN));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> properties.setUnusableDocumentThreshold(-1));
    }

    @Test
    void thatSharesAtTheBoundsAreAccepted()
    {
        var properties = new AgreementDiagnosticsPropertiesImpl();

        properties.setSkewThreshold(1.0);
        properties.setMarginalAsymmetryThreshold(0.0);

        assertThat(properties.getSkewThreshold()).isEqualTo(1.0);
        assertThat(properties.getMarginalAsymmetryThreshold()).isZero();
    }

    @Test
    void thatCountsBelowTheirMinimumAreRejected()
    {
        var properties = new AgreementDiagnosticsPropertiesImpl();

        assertThatIllegalArgumentException().isThrownBy(() -> properties.setMinimumBasisForShare(0))
                .withMessageContaining("agreement.diagnostics.minimum-basis-for-share");
        assertThatIllegalArgumentException().isThrownBy(() -> properties.setFewItemsLimit(-1));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> properties.setSparseCategoryLimit(-1));

        properties.setFewItemsLimit(0);
        assertThat(properties.getFewItemsLimit()).isZero();
    }
}
