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
import { afterEach, describe, expect, it, vi } from 'vitest';
import type { Alignment } from './DiffAlignment';
import { diffWords, tokenize, wordHighlights, type WordChanges } from './DiffWords';

/** The module as loaded in a browser without Intl.Segmenter. */
async function withoutSegmenter() {
    vi.stubGlobal('Intl', Object.create(Intl, { Segmenter: { value: undefined } }));
    vi.resetModules();
    return import('./DiffWords');
}

/** The text of each stretch, to read the expectations as text rather than as positions. */
const texts = (text: string, stretches: [number, number][]) =>
    stretches.map(([start, end]) => text.substring(start, end));

describe('tokenize', () => {
    it('splits words and punctuation and leaves out whitespace', () => {
        const tokens = tokenize('  Hello,  world!\n');
        expect(tokens.map((t) => t.text)).toEqual(['Hello', ',', 'world', '!']);
        expect(tokens[2]).toEqual({ text: 'world', start: 10, end: 15 });
    });

    it('splits text written without spaces into words', () => {
        const tokens = tokenize('我们在会议室开会');
        expect(tokens.length).toBeGreaterThan(1);
        expect(tokens.map((t) => t.text).join('')).toBe('我们在会议室开会');
    });

    it('leaves out invisible separators like whitespace', () => {
        for (const separator of ['\u00A0', '\u200B']) {
            expect(tokenize(`x${separator}y`).map((t) => t.text)).toEqual(['x', 'y']);
        }
        // A word joiner does the opposite
        expect(tokenize('x\u2060y').map((t) => t.text)).toEqual(['x\u2060y']);
    });

    describe('without word segmentation in the browser', () => {
        afterEach(() => {
            vi.unstubAllGlobals();
            vi.resetModules();
        });

        it('splits words and punctuation and leaves out whitespace', async () => {
            const { tokenize } = await withoutSegmenter();
            expect(tokenize('  Hello,  world!\u200B').map((t) => t.text)).toEqual([
                'Hello',
                ',',
                'world',
                '!',
            ]);
        });

        it('keeps combining marks with their letter', async () => {
            const { tokenize } = await withoutSegmenter();
            expect(tokenize('cafe\u0301 au lait').map((t) => t.text)).toEqual([
                'cafe\u0301',
                'au',
                'lait',
            ]);
        });

        it('splits text written without spaces into its characters', async () => {
            const { diffWords } = await withoutSegmenter();
            const left = '我喜欢猫咪';
            const right = '我喜欢狗咪';
            const changes = diffWords(left, right)!;
            expect(texts(left, changes.left)).toEqual(['猫']);
            expect(texts(right, changes.right)).toEqual(['狗']);
        });
    });
});

describe('diffWords', () => {
    it('finds a replaced word on both sides', () => {
        const left = 'The committee meets twice per year.';
        const right = 'The committee meets twice a year.';
        const changes = diffWords(left, right)!;
        expect(texts(left, changes.left)).toEqual(['per']);
        expect(texts(right, changes.right)).toEqual(['a']);
    });

    it('finds words only one side has', () => {
        const left = 'Members serve three years.';
        const right = 'Members usually serve three full years.';
        const changes = diffWords(left, right)!;
        expect(changes.left).toEqual([]);
        expect(texts(right, changes.right)).toEqual(['usually', 'full']);
    });

    it('marks adjacent changed words as one stretch, with the whitespace between them', () => {
        const left = 'Reports go to the treasurer.';
        const right = 'Reports go straight to the board treasurer.';
        const changes = diffWords(left, right)!;
        expect(texts(right, changes.right)).toEqual(['straight', 'board']);

        const changes2 = diffWords('a b c', 'a x  y c')!;
        expect(texts('a x  y c', changes2.right)).toEqual(['x  y']);
    });

    it('ignores changes in whitespace alone', () => {
        expect(diffWords('one two', '  one\n two ')).toEqual({ left: [], right: [] });
        expect(diffWords('one\u00A0two', 'one two')).toEqual({ left: [], right: [] });
        expect(diffWords('one\u200Btwo', 'one two')).toEqual({ left: [], right: [] });
    });

    it('sees case and punctuation', () => {
        const changes = diffWords('Votes are public.', 'votes are public!')!;
        expect(texts('Votes are public.', changes.left)).toEqual(['Votes', '.']);
        expect(texts('votes are public!', changes.right)).toEqual(['votes', '!']);
    });

    it('gives up above the edit length', () => {
        expect(diffWords('a b c d', 'w x y z', 2)).toBeNull();
        expect(diffWords('a b c d', 'a b c z', 2)).not.toBeNull();
    });

    describe('on a slow machine', () => {
        afterEach(() => vi.restoreAllMocks());

        it('gives up once the time is up', () => {
            // Ten milliseconds pass with every look at the clock. The words are only reordered,
            // because words that one text does not have are found without a search.
            let now = 0;
            vi.spyOn(Date, 'now').mockImplementation(() => (now += 10));
            expect(diffWords('a b c d', 'a c b d', 1_000, 5)).toBeNull();
            expect(diffWords('a b c d', 'a c b d', 1_000, 1_000)).not.toBeNull();
        });

        it('still finds texts without changes', () => {
            let now = 0;
            vi.spyOn(Date, 'now').mockImplementation(() => (now += 10));
            expect(diffWords('a b c d', 'a b c d', 1_000, 5)).toEqual({ left: [], right: [] });
        });
    });
});

describe('wordHighlights', () => {
    const LEFT_A = 'The committee meets twice per year.';
    const RIGHT_A = 'The committee meets twice a year.';
    const LEFT_B = 'Members serve three years.';
    const RIGHT_B = 'Members serve four years.';

    // unchanged, changed (A), unchanged, changed (B); blocks start at offsets 100 apart
    const alignment: Alignment = {
        segments: [
            {
                kind: 'unchanged',
                leftStart: 0,
                leftEnd: 1,
                rightStart: 0,
                rightEnd: 1,
                leftOffset: 0,
                rightOffset: 0,
            },
            {
                kind: 'changed',
                leftStart: 1,
                leftEnd: 2,
                rightStart: 1,
                rightEnd: 2,
                leftOffset: 100,
                rightOffset: 110,
                texts: [LEFT_A, RIGHT_A],
            },
            {
                kind: 'unchanged',
                leftStart: 2,
                leftEnd: 3,
                rightStart: 2,
                rightEnd: 3,
                leftOffset: 200,
                rightOffset: 220,
            },
            {
                kind: 'changed',
                leftStart: 3,
                leftEnd: 4,
                rightStart: 3,
                rightEnd: 4,
                leftOffset: 300,
                rightOffset: 330,
                texts: [LEFT_B, RIGHT_B],
            },
        ],
    };

    it('gives the changed words of the changed segments in the range as document offsets', () => {
        const spans = wordHighlights(alignment, 0, 4, new Map());
        const per = 100 + LEFT_A.indexOf('per');
        const a = 110 + RIGHT_A.indexOf(' a ') + 1;
        expect(spans.left).toEqual([
            { start: per, end: per + 3, kind: 'deleted' },
            {
                start: 300 + LEFT_B.indexOf('three'),
                end: 300 + LEFT_B.indexOf(' years'),
                kind: 'deleted',
            },
        ]);
        expect(spans.right[0]).toEqual({ start: a, end: a + 1, kind: 'inserted' });
        expect(spans.right).toHaveLength(2);
    });

    it('leaves out the changed segments outside the range', () => {
        const spans = wordHighlights(alignment, 2, 4, new Map());
        expect(spans.left).toHaveLength(1);
        expect(spans.left[0].start).toBeGreaterThanOrEqual(300);
    });

    it('computes the word diff of a segment once', () => {
        const cache = new Map<number, WordChanges | null>();
        wordHighlights(alignment, 0, 2, cache);
        expect([...cache.keys()]).toEqual([1]);

        // A cached result is used as it is, even one that says the segment is too different
        cache.set(1, null);
        expect(wordHighlights(alignment, 0, 2, cache)).toEqual({ left: [], right: [] });
    });

    it('keeps a segment it ran out of time on as one it cannot compare', () => {
        // Reordered words, which take a search to compare
        const reordered: Alignment = {
            segments: [{ ...alignment.segments[1], texts: ['a b c d', 'a c b d'] }],
        };
        let now = 0;
        vi.spyOn(Date, 'now').mockImplementation(() => (now += 10));
        try {
            const cache = new Map<number, WordChanges | null>();
            expect(wordHighlights(reordered, 0, 1, cache, 1_000, 5)).toEqual({
                left: [],
                right: [],
            });
            expect(cache.get(0)).toBeNull();
        } finally {
            vi.restoreAllMocks();
        }
    });
});
