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
import { it, expect } from 'vitest';
import { AnnotatedText, Span, Comment } from '..';
import { type CompactComment, unpackCompactComments } from './CompactComment';

it('Unpacking works', async () => {
    const doc = new AnnotatedText();
    const ann = new Span({
        document: doc,
        vid: 'T1',
        layer: undefined,
        offsets: [[0, 1]],
        hideScore: false,
    });
    doc.addAnnotation(ann);
    const input: CompactComment[] = [
        ['info comment 1'],
        ['info comment 2', 'I'],
        ['error comment', 'E'],
    ];

    const result = unpackCompactComments(doc, ann, input);

    expect(result).to.deep.equal([
        new Comment({ targetId: 'T1', target: ann, type: 'info', comment: 'info comment 1' }),
        new Comment({ targetId: 'T1', target: ann, type: 'info', comment: 'info comment 2' }),
        new Comment({ targetId: 'T1', target: ann, type: 'error', comment: 'error comment' }),
    ]);
});
