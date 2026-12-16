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
package de.tudarmstadt.ukp.inception.support.lambda;

public interface HtmlElementEvents
{
    /**
     * @see <a href=
     *      "https://developer.mozilla.org/en-US/docs/Web/API/HTMLElement/change_event">HTMLElement:
     *      change event</a>
     */
    public static final String CHANGE_EVENT = "change";

    /**
     * @see <a href=
     *      "https://developer.mozilla.org/en-US/docs/Web/API/HTMLElement/input_event">HTMLElement:
     *      input event</a>
     */
    public static final String INPUT_EVENT = "input";

    public static final String KEYDOWN_EVENT = "keydown";

    public static final String KEYUP_EVENT = "keyup";

    public static final String KEYPRESS_EVENT = "keypress";

    public static final String CLICK_EVENT = "click";

    public static final String CONTEXTMENU_EVENT = "contextmenu";
}
