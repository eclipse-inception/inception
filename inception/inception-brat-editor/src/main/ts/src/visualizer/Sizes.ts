import { Measurements } from './Measurements';

/*
 * ## INCEpTION ##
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
 * SPDX-License-Identifier: Apache-2.0 AND MIT
 *
 * ## brat ##
 * Copyright (C) 2010-2012 The brat contributors, all rights reserved.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in
 * the Software without restriction, including without limitation the rights to
 * use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies
 * of the Software, and to permit persons to whom the Software is furnished to do
 * so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
export class Sizes {
    texts: Measurements;
    fragments: Measurements;
    arcs: Measurements;

    constructor(texts: Measurements, arcSizes: Measurements, fragments: Measurements) {
        this.texts = texts;
        this.arcs = arcSizes;
        this.fragments = fragments;
        Object.seal(this);
    }
}

/**
 * Compute the maximum measured text width.
 *
 * Iterates over `sizes.texts.widths` and returns the largest width value.
 * Uses `hasOwnProperty` to ignore inherited properties. Returns `0` if no
 * widths are present.
 *
 * @param sizes - `Sizes` instance containing measured text widths.
 * @returns The maximum width in pixels, or `0` when empty.
 */
export function calculateMaxTextWidth(sizes: Sizes): number {
    let maxTextWidth = 0;
    for (const text in sizes.texts.widths) {
        if (Object.prototype.hasOwnProperty.call(sizes.texts.widths, text)) {
            maxTextWidth = Math.max(maxTextWidth, sizes.texts.widths[text]);
        }
    }
    return maxTextWidth;
}
