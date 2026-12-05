/*
 * Licensed to the Technische Universität Darmstadt under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The Technische Universität Darmstadt
 * licenses this file to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
import { describe, it, expect } from 'vitest';
import { AnnotatedText, Layer, Span } from '@inception-project/inception-js-api';

import { uniqueLabels, uniqueLayers } from './Utils';

function layer(id: number, name: string): Layer {
    const l = new Layer();
    l.id = id;
    l.name = name;
    return l;
}

function text(...annotations: Array<[Layer, string]>): AnnotatedText {
    const data = new AnnotatedText();
    annotations.forEach(([l, label], i) => {
        const span = new Span();
        span.vid = `${i}`;
        span.layer = l;
        span.label = label;
        span.offsets = [[i, i + 1]];
        data.addAnnotation(span);
    });
    return data;
}

describe('uniqueLayers', () => {
    it('lists each layer once even when another layer has the same name', () => {
        const l1 = layer(1, 'Entity');
        const l2 = layer(2, 'Entity');
        const data = text([l1, 'a'], [l2, 'b'], [l1, 'c']);

        expect(uniqueLayers(data)).toEqual([l1, l2]);
    });

    it('lists layers once each, sorted by name', () => {
        const pos = layer(1, 'POS');
        const ner = layer(2, 'Named entity');
        const data = text([pos, 'a'], [ner, 'b'], [pos, 'c'], [ner, 'd']);

        expect(uniqueLayers(data)).toEqual([ner, pos]);
    });
});

describe('uniqueLabels', () => {
    it('lists each label once, sorted', () => {
        const l = layer(1, 'Entity');
        const data = text([l, 'PER'], [l, 'LOC'], [l, 'PER'], [l, 'ORG'], [l, 'LOC']);

        expect(uniqueLabels(data)).toEqual(['LOC', 'ORG', 'PER']);
    });

    it('lists each label once even when the collator considers another label equal', () => {
        // Composed and decomposed forms of "é" are different strings that compare as equal
        const composed = '\u00e9';
        const decomposed = 'e\u0301';
        const l = layer(1, 'Entity');
        const data = text([l, composed], [l, decomposed], [l, composed]);

        expect(uniqueLabels(data)).toEqual([composed, decomposed]);
    });
});
