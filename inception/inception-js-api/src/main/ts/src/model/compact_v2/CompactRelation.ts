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
import type { VID, AnnotatedText } from '..';
import { Relation } from '..';
import type { CompactArgument } from './CompactArgument';
import { unpackCompactArgument } from './CompactArgument';
import { unpackCompactComments } from './CompactComment';
import type { CompactRelationAttributes } from './CompactRelationAttributes';

export type CompactRelation = [
    layerId: number,
    vid: VID,
    arguments: Array<CompactArgument>,
    attributes?: CompactRelationAttributes,
];

export function unpackCompactRelation(
    doc: AnnotatedText,
    raw: CompactRelation
): Relation | undefined {
    const cooked = new Relation();
    cooked.document = doc;
    cooked.layer = doc.__getOrCreateLayer(raw[0]);
    cooked.vid = raw[1];
    cooked.arguments = raw[2].map((arg) => unpackCompactArgument(doc, arg));
    cooked.color = raw[3]?.c;
    cooked.label = raw[3]?.l;
    cooked.score = raw[3]?.s;
    cooked.hideScore = !!raw[3]?.hs;
    cooked.comments = unpackCompactComments(doc, cooked, raw[3]?.cm);

    // Check if all arguments are defined
    if (cooked.arguments.some((arg) => arg === undefined)) {
        console.warn(
            `Not decoding invalid relation relation ${cooked.vid}: undefined arguments`,
            cooked
        );
        return undefined;
    }

    return cooked;
}
