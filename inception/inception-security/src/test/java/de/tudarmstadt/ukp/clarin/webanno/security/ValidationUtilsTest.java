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
package de.tudarmstadt.ukp.clarin.webanno.security;

import static de.tudarmstadt.ukp.clarin.webanno.security.ValidationUtils.isValidFilename;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ValidationUtilsTest
{
    @ParameterizedTest
    @ValueSource(strings = { "", "-a", ".a", "..", ".hidden.pdf", "a/b", "a\\b", "a:b", "a*b",
            "a\u0000b", "a\nb" })
    void thatInvalidFilenamesAreRejected(String aName)
    {
        assertThat(isValidFilename(aName)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = { "a", "a.pdf", "a-b.pdf", "a.b.c", "Guide v1..2.pdf" })
    void thatValidFilenamesAreAccepted(String aName)
    {
        assertThat(isValidFilename(aName)).isTrue();
    }
}
