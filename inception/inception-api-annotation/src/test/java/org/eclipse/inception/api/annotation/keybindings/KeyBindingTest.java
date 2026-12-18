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
package org.eclipse.inception.api.annotation.keybindings;

import static org.assertj.core.api.Assertions.assertThat;

import org.eclipse.inception.api.annotation.keybindings.KeyBinding;
import org.junit.jupiter.api.Test;

public class KeyBindingTest
{
    @Test
    public void thatValidKeyBindingCanBeParsed() throws Exception
    {
        new KeyBinding("a", null).asKeyTypes();
        new KeyBinding("alt f5", null).asKeyTypes();
        new KeyBinding("shift enter", null).asKeyTypes();
        new KeyBinding("ctrl space", null).asKeyTypes();
    }

    @Test
    public void thatInvalidKeyBindingCanBeParsed()
    {
        assertThat(new KeyBinding("foo bar", null).isValid()).isFalse();
    }
}
