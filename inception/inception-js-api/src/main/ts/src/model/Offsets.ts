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
export type Offsets = [begin: number, end: number];

export function compareOffsets(offsets1: Offsets, offsets2: Offsets): number {
    // Ascending by begin offset
    if (offsets1[0] < offsets2[0]) return -1;
    if (offsets1[0] > offsets2[0]) return 1;
    // Descending by end offset
    if (offsets1[1] < offsets2[1]) return 1;
    if (offsets1[1] > offsets2[1]) return -1;
    return 0;
}
