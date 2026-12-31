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
import type { DiffSection, DiffSource } from '@inception-project/inception-js-api';
import {
    align,
    DEFAULT_MAX_PAIRING_COMPARISONS,
    pairBlocks,
    resolveSimilarity,
    syncRegions,
    visibleSegments,
    WordSequenceSimilarity,
    type Alignment,
    type AlignmentOptions,
    type BlockSimilarity,
} from './DiffAlignment';

const OPTIONS: AlignmentOptions = {
    similarity: new WordSequenceSimilarity(),
    pairingThreshold: 0.4,
    anchorsEnabled: true,
    anchorThreshold: 0.2,
};

function source(texts: string[], sections: DiffSection[] = []): DiffSource {
    let offset = 0;
    const units = texts.map((text) => {
        const unit = { start: offset, end: offset + text.length, text };
        offset += text.length;
        return unit;
    });
    return { units, sections };
}

function sectionAt(texts: string[], key: string, index: number, generated = false): DiffSection {
    const start = texts.slice(0, index).reduce((sum, text) => sum + text.length, 0);
    return { key, start, generated };
}

/** A section starting {@code shift} characters into the block at {@code index}. */
function sectionInside(texts: string[], key: string, index: number, shift: number): DiffSection {
    const section = sectionAt(texts, key, index);
    return { ...section, start: section.start + shift };
}

const kinds = (left: DiffSource, right: DiffSource, options = OPTIONS) =>
    align(left, right, options).segments.map((s) => s.kind);

const normalized = (unit: { text: string }) => unit.text.replace(/\s+/g, ' ').trim();

const documentEnd = (doc: DiffSource) => doc.units[doc.units.length - 1]?.end ?? 0;

/**
 * What every alignment must be: segments covering the blocks of both sides exactly once, in order,
 * each with the blocks its kind says it has, and unchanged ones joining equal text.
 */
function expectWellFormed(left: DiffSource, right: DiffSource, alignment: Alignment) {
    let l = 0;
    let r = 0;
    for (const segment of alignment.segments) {
        expect(segment.leftStart).toBe(l);
        expect(segment.rightStart).toBe(r);
        expect(segment.leftOffset).toBe(left.units[l]?.start ?? documentEnd(left));
        expect(segment.rightOffset).toBe(right.units[r]?.start ?? documentEnd(right));
        const leftCount = segment.leftEnd - segment.leftStart;
        const rightCount = segment.rightEnd - segment.rightStart;
        switch (segment.kind) {
            case 'unchanged':
                expect(leftCount).toBe(rightCount);
                expect(leftCount).toBeGreaterThan(0);
                for (let i = 0; i < leftCount; i++) {
                    expect(normalized(left.units[l + i])).toBe(normalized(right.units[r + i]));
                }
                break;
            case 'changed':
                expect([leftCount, rightCount]).toEqual([1, 1]);
                break;
            case 'deleted':
                expect(leftCount).toBeGreaterThan(0);
                expect(rightCount).toBe(0);
                break;
            case 'inserted':
                expect(leftCount).toBe(0);
                expect(rightCount).toBeGreaterThan(0);
                break;
            case 'replaced':
                expect(leftCount).toBeGreaterThan(0);
                expect(rightCount).toBeGreaterThan(0);
                break;
        }
        l = segment.leftEnd;
        r = segment.rightEnd;
    }
    expect(l).toBe(left.units.length);
    expect(r).toBe(right.units.length);
}

const A = 'The committee shall meet at least twice per year in the main hall.';
const A2 = 'The committee shall meet at least twice a year in the main hall.';
const B = 'Members are appointed for three years by the general assembly.';
const C = 'Quarterly reports go to the treasurer before the end of each month.';
const D = 'Votes are counted in public unless a majority of those present objects.';
const X = 'Completely different wording about some unrelated gardening equipment.';

describe('align', () => {
    it('treats identical documents as one unchanged segment', () => {
        const doc = source([A, B, C]);
        expect(kinds(doc, doc)).toEqual(['unchanged']);
    });

    it('finds a block inserted in the middle', () => {
        expect(kinds(source([A, B]), source([A, X, B]))).toEqual([
            'unchanged',
            'inserted',
            'unchanged',
        ]);
    });

    it('finds a block deleted in the middle', () => {
        expect(kinds(source([A, X, B]), source([A, B]))).toEqual([
            'unchanged',
            'deleted',
            'unchanged',
        ]);
    });

    it('pairs an edited block as changed', () => {
        const { segments } = align(source([B, A, C]), source([B, A2, C]), OPTIONS);
        expect(segments.map((s) => s.kind)).toEqual(['unchanged', 'changed', 'unchanged']);
        expect(segments[1]).toMatchObject({ leftStart: 1, leftEnd: 2, rightStart: 1, rightEnd: 2 });
    });

    it('keeps the text of the changed blocks only, as reported', () => {
        const edited = '  ' + A2 + '\n';
        const { segments } = align(source([B, A, C]), source([B, edited, C]), OPTIONS);
        expect(segments[1].texts).toEqual([A, edited]);
        expect(segments[0].texts).toBeUndefined();
        expect(segments[2].texts).toBeUndefined();
    });

    it('treats a moved block as a deletion plus an insertion', () => {
        const result = kinds(source([A, B, C, D]), source([A, D, B, C]));
        expect(result).toContain('inserted');
        expect(result).toContain('deleted');
        expect(result).not.toContain('changed');
    });

    it('treats unrelated documents as one replacement', () => {
        const { segments } = align(source([A, B]), source([X]), OPTIONS);
        expect(segments).toEqual([
            {
                kind: 'replaced',
                leftStart: 0,
                leftEnd: 2,
                rightStart: 0,
                rightEnd: 1,
                leftOffset: 0,
                rightOffset: 0,
            },
        ]);
    });

    it('replaces a block by an unrelated one in the same place', () => {
        const { segments } = align(source([A, B, C]), source([A, X, C]), OPTIONS);
        expect(segments.map((s) => s.kind)).toEqual(['unchanged', 'replaced', 'unchanged']);
        expect(segments[1]).toMatchObject({ leftStart: 1, leftEnd: 2, rightStart: 1, rightEnd: 2 });
        // Unrelated text is not compared word by word
        expect(segments[1].texts).toBeUndefined();
        // ... but its blocks were compared, and found not to match
        expect(segments[1].uncompared).toBeUndefined();
    });

    it('keeps a changed block between replacements apart', () => {
        // B and D have no counterpart, A was edited into A2, and X and C are new
        const result = kinds(source([B, A, D]), source([X, A2, C]));
        expect(result).toEqual(['replaced', 'changed', 'replaced']);
    });

    it('places a side without blocks where the next block starts, or at the document end', () => {
        // X is inserted between the changed block and B, and again after B
        const { segments } = align(source([A2, B]), source([A, X, B, X]), OPTIONS);

        expect(segments.map((s) => s.kind)).toEqual([
            'changed',
            'inserted',
            'unchanged',
            'inserted',
        ]);
        expect(segments[1]).toMatchObject({ leftOffset: A2.length, rightOffset: A.length });
        expect(segments[3]).toMatchObject({
            leftOffset: A2.length + B.length,
            rightOffset: A.length + X.length + B.length,
        });
    });

    it('survives empty documents', () => {
        expect(kinds(source([]), source([]))).toEqual([]);
        expect(kinds(source([A]), source([]))).toEqual(['deleted']);
        expect(kinds(source([]), source([A]))).toEqual(['inserted']);
    });

    it('ignores differences in whitespace', () => {
        expect(kinds(source(['  a   b\n']), source(['a b']))).toEqual(['unchanged']);
    });

    it('does not pair across the size cap', () => {
        const options = { ...OPTIONS, maxPairingComparisons: 0 };
        const { segments } = align(source([A]), source([A2]), options);
        expect(segments).toEqual([
            {
                kind: 'replaced',
                leftStart: 0,
                leftEnd: 1,
                rightStart: 0,
                rightEnd: 1,
                leftOffset: 0,
                rightOffset: 0,
                uncompared: true,
            },
        ]);
    });

    it('gives up on the diff above the edit length', () => {
        const options = { ...OPTIONS, maxEditLength: 1 };
        const { segments } = align(source([A, B, C]), source([X, D]), options);
        expect(segments).toEqual([
            {
                kind: 'replaced',
                leftStart: 0,
                leftEnd: 3,
                rightStart: 0,
                rightEnd: 2,
                leftOffset: 0,
                rightOffset: 0,
                uncompared: true,
            },
        ]);
    });

    it('gives up on the diff of one partition only, keeping the others', () => {
        // The first partition is too different to diff, the second one is identical
        const a = [A, B, C, D];
        const b = [X, X, X, C, D];
        const options = { ...OPTIONS, maxEditLength: 1 };
        const result = align(
            source(a, [sectionAt(a, 'k', 2)]),
            source(b, [sectionAt(b, 'k', 3)]),
            options
        );
        expectWellFormed(source(a), source(b), result);
        expect(result.segments.map((s) => s.kind)).toEqual(['replaced', 'unchanged']);
        expect(result.segments[0].uncompared).toBe(true);
        expect(result.segments[1]).toMatchObject({ leftStart: 2, rightStart: 3 });
        expect(result.segments[1].uncompared).toBeUndefined();
    });

    it('survives a document that is one huge block', () => {
        // E.g. a plain text without paragraphs: far more words than can be passed as arguments
        const huge = 'word '.repeat(300_000);
        const doc = source([huge], [{ key: 'a', start: 0, generated: false }]);
        expect(kinds(doc, doc)).toEqual(['unchanged']);
    });

    it('always covers both documents once, in order', () => {
        // Random documents from a few blocks that are equal, similar or unrelated, with random keys,
        // some of them generated, duplicated or starting inside a block
        const pool = [A, A2, B, C, D, X];
        let seed = 11;
        const random = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
        const pick = <T>(items: T[]) => items[Math.floor(random() * items.length)];
        const randomSource = () => {
            const texts = Array.from({ length: Math.floor(random() * 12) }, () => pick(pool));
            const sections: DiffSection[] = [];
            const count = texts.length ? Math.floor(random() * 4) : 0;
            for (let i = 0; i < count; i++) {
                const section = sectionAt(
                    texts,
                    pick(['k1', 'k2', 'k3', 'k4']),
                    pick([...texts.keys()])
                );
                if (random() < 0.3) section.start += 3;
                section.generated = random() < 0.2;
                sections.push(section);
            }
            return source(texts, sections);
        };

        for (let run = 0; run < 500; run++) {
            const left = randomSource();
            const right = randomSource();
            const options = { ...OPTIONS, anchorsEnabled: random() < 0.7 };
            expectWellFormed(left, right, align(left, right, options));
        }
    });
});

describe('on a slow machine', () => {
    afterEach(() => vi.restoreAllMocks());

    /**
     * A clock that moves on by a millisecond with every look at it, and a similarity measure that
     * takes a second to score the first block, A, against anything.
     */
    function slowOptions(): AlignmentOptions {
        let now = 0;
        vi.spyOn(Date, 'now').mockImplementation(() => ++now);
        const similarity = new WordSequenceSimilarity();
        return {
            ...OPTIONS,
            timeLimit: 100,
            similarity: {
                score(a, b) {
                    if (a.includes('per')) now += 1_000;
                    return similarity.score(a, b);
                },
            },
        };
    }

    it('does not pair blocks once the time is up, keeping what it paired before', () => {
        const left = source([A, B, D]);
        const right = source([A2, B, X]);
        const result = align(left, right, slowOptions());
        expectWellFormed(left, right, result);
        expect(result.segments.map((s) => s.kind)).toEqual(['changed', 'unchanged', 'replaced']);
        expect(result.segments[0].uncompared).toBeUndefined();
        expect(result.segments[2].uncompared).toBe(true);
    });

    it('does not pair a run whose time runs out while it is being paired', () => {
        // One changed run; pairing scores the last block, A, first, and that takes all the time
        const left = source([D, A]);
        const right = source([X, A2]);
        const result = align(left, right, slowOptions());
        expectWellFormed(left, right, result);
        expect(result.segments).toEqual([
            expect.objectContaining({
                kind: 'replaced',
                leftEnd: 2,
                rightEnd: 2,
                uncompared: true,
            }),
        ]);
    });

    it('does not diff a partition it reaches once the time is up', () => {
        // The blocks after the section are only reordered, because blocks that one side does not
        // have are found without a search
        const a = [A, B, C, D];
        const b = [A2, B, D, C];
        const left = source(a, [sectionAt(a, 'k', 2)]);
        const right = source(b, [sectionAt(b, 'k', 2)]);
        const result = align(left, right, slowOptions());
        expectWellFormed(left, right, result);
        // Even though both sides share C and D, neither is known to be unchanged
        expect(result.segments.map((s) => s.kind)).toEqual(['changed', 'unchanged', 'replaced']);
        expect(result.segments[2]).toMatchObject({
            leftStart: 2,
            rightStart: 2,
            uncompared: true,
        });
    });

    it('still finds partitions without changes once the time is up', () => {
        const a = [A, B, C, D];
        const b = [A2, B, C, D];
        const left = source(a, [sectionAt(a, 'k', 2)]);
        const right = source(b, [sectionAt(b, 'k', 2)]);
        const result = align(left, right, slowOptions());
        expect(result.segments.map((s) => s.kind)).toEqual(['changed', 'unchanged']);
        expect(result.segments.some((s) => s.uncompared)).toBe(false);
    });

    it('does not score sections it reaches once the time is up', () => {
        // Scoring the first section, which holds A, takes all the time, so the second is no anchor
        const a = [A, B, C, D];
        const b = [A2, B, C, D];
        const left = source(a, [sectionAt(a, 'k1', 0), sectionAt(a, 'k2', 2)]);
        const right = source(b, [sectionAt(b, 'k1', 0), sectionAt(b, 'k2', 2)]);
        const result = align(left, right, slowOptions());
        expectWellFormed(left, right, result);
        expect(result.segments.some((s) => s.leftStart === 2 || s.rightStart === 2)).toBe(false);
    });
});

describe('anchors', () => {
    // Without anchors the diff pairs the first block on the left with the identical one in the
    // second section on the right, which the keys say is wrong.
    const left = [A, B, C];
    const right = [B, A, C];

    const anchored = (
        leftSections: DiffSection[],
        rightSections: DiffSection[],
        options = OPTIONS
    ) => kinds(source(left, leftSections), source(right, rightSections), options);

    const sections = (texts: string[], generated = false) => [
        sectionAt(texts, 'one', 0, generated),
        sectionAt(texts, 'two', 2, generated),
    ];

    it('aligns at a shared key even where the diff alone could match elsewhere', () => {
        const a = [A, B, C];
        const b = [B, A, C];
        const result = align(
            source(a, [sectionAt(a, 'key', 0)]),
            source(b, [sectionAt(b, 'key', 1)]),
            OPTIONS
        );
        expect(result.segments.map((s) => s.kind)).toEqual([
            'inserted',
            'unchanged',
            'deleted',
            'unchanged',
        ]);
        expect(result.segments[1]).toMatchObject({ leftStart: 0, rightStart: 1 });
    });

    it('does not depend on anchors when switched off', () => {
        const off = { ...OPTIONS, anchorsEnabled: false };
        expect(anchored(sections(left), sections(right), off)).toEqual(
            kinds(source(left), source(right))
        );
    });

    it('ignores generated keys', () => {
        const a = [X, A, B];
        const b = [A, B];
        // Positionally, "sec-1" is the text A on one side and B on the other
        const result = kinds(
            source(a, [sectionAt(a, 'sec-1', 1, true)]),
            source(b, [sectionAt(b, 'sec-1', 1, true)])
        );
        expect(result).toEqual(['deleted', 'unchanged']);
    });

    it('ignores a key whose sections have different content', () => {
        // A chapter was inserted at the start, and the numbering of all others moved along
        const a = [A, B];
        const b = [X, A, B];
        const result = kinds(
            source(a, [sectionAt(a, '1', 0), sectionAt(a, '2', 1)]),
            source(b, [sectionAt(b, '1', 0), sectionAt(b, '2', 1), sectionAt(b, '3', 2)])
        );
        expect(result).toEqual(['inserted', 'unchanged']);
    });

    it('ignores keys occurring twice in a document', () => {
        const a = [A, B, C];
        const b = [X, A, B, C];
        const result = kinds(
            source(a, [sectionAt(a, 'dup', 0), sectionAt(a, 'dup', 1)]),
            source(b, [sectionAt(b, 'dup', 0), sectionAt(b, 'dup', 1)])
        );
        expect(result).toEqual(['inserted', 'unchanged']);
    });

    it('starts a partition empty on one side at an anchor', () => {
        // The section starts at the first block on the left, after a new block on the right
        const a = [A, B];
        const b = [X, A, B];
        const result = align(
            source(a, [sectionAt(a, 'k', 0)]),
            source(b, [sectionAt(b, 'k', 1)]),
            OPTIONS
        );
        expect(result.segments).toEqual([
            {
                kind: 'inserted',
                leftStart: 0,
                leftEnd: 0,
                rightStart: 0,
                rightEnd: 1,
                leftOffset: 0,
                rightOffset: 0,
            },
            {
                kind: 'unchanged',
                leftStart: 0,
                leftEnd: 2,
                rightStart: 1,
                rightEnd: 3,
                leftOffset: 0,
                rightOffset: X.length,
            },
        ]);
    });

    it('anchors two sections starting inside the same block once', () => {
        // "q" starts a few characters into A, the block "p" starts with, on both sides
        const a = [A, B, C];
        const b = [X, A, B, C];
        const result = align(
            source(a, [sectionInside(a, 'p', 0, 0), sectionInside(a, 'q', 0, 5)]),
            source(b, [sectionInside(b, 'p', 1, 0), sectionInside(b, 'q', 1, 5)]),
            OPTIONS
        );
        expectWellFormed(source(a), source(b), result);
        expect(result.segments.map((s) => s.kind)).toEqual(['inserted', 'unchanged']);
    });

    it('anchors only one of two sections starting inside the same block on one side only', () => {
        // "q" starts a few characters into A on the left, but into B on the right
        const a = [A, B, C];
        const b = [X, A, B, C];
        const result = align(
            source(a, [sectionInside(a, 'p', 0, 0), sectionInside(a, 'q', 0, 5)]),
            source(b, [sectionInside(b, 'p', 1, 0), sectionInside(b, 'q', 2, 5)]),
            OPTIONS
        );
        expectWellFormed(source(a), source(b), result);
        expect(result.segments.map((s) => s.kind)).toEqual(['inserted', 'unchanged']);
    });

    it('does not join a deletion and an insertion on either side of an anchor', () => {
        // D ends the section before the anchor on the left, X starts the anchored section on the
        // right. The diff never looks across an anchor, so neither does the merging of replacements.
        const a = [A, D, B, C];
        const b = [A, X, B, C];
        const result = align(
            source(a, [sectionAt(a, 'k', 2)]),
            source(b, [sectionAt(b, 'k', 1)]),
            OPTIONS
        );
        expect(result.segments.map((s) => s.kind)).toEqual([
            'unchanged',
            'deleted',
            'inserted',
            'unchanged',
        ]);
    });

    it('drops anchors that would cross', () => {
        const a = [A, B, C, D];
        const b = [C, D, A, B];
        const result = align(
            source(a, [sectionAt(a, 'x', 0), sectionAt(a, 'y', 2)]),
            source(b, [sectionAt(b, 'y', 0), sectionAt(b, 'x', 2)]),
            OPTIONS
        );
        for (let i = 1; i < result.segments.length; i++) {
            expect(result.segments[i].leftStart).toBeGreaterThanOrEqual(
                result.segments[i - 1].leftEnd
            );
            expect(result.segments[i].rightStart).toBeGreaterThanOrEqual(
                result.segments[i - 1].rightEnd
            );
        }
    });
});

describe('pairBlocks', () => {
    const similarity = new WordSequenceSimilarity();

    it('never produces crossing pairs', () => {
        const pairs = pairBlocks([A, B], [B, A], similarity, 0.4);
        expect(pairs).toHaveLength(1);
    });

    it('keeps the pairing that scores highest overall', () => {
        const pairs = pairBlocks([A, B], [A2, B], similarity, 0.4);
        expect(pairs).toEqual([
            [0, 0],
            [1, 1],
        ]);
    });

    it('skips blocks below the threshold', () => {
        expect(pairBlocks([A], [X], similarity, 0.4)).toEqual([]);
    });

    it('bounds the words it compares, not only the pairs of blocks', () => {
        // A rewritten chapter: about a hundred long paragraphs on each side, sharing no words
        let compared = 0;
        const counting: BlockSimilarity = {
            score(a, b) {
                compared += Math.min(a.length, 200) * Math.min(b.length, 200);
                return similarity.score(a, b);
            },
        };
        const paragraph = (side: string, i: number) =>
            Array.from({ length: 200 }, (_, k) => `${side}${i}w${k}`).join(' ');
        const deleted = Array.from({ length: 99 }, (_, i) => paragraph('l', i));
        const inserted = Array.from({ length: 99 }, (_, i) => paragraph('r', i));

        expect(pairBlocks(deleted, inserted, counting, 0.4)).toBeNull();
        expect(compared).toBeLessThanOrEqual(DEFAULT_MAX_PAIRING_COMPARISONS);
    });

    it('bounds the pairs of blocks, not only the words', () => {
        // A rewritten table: many one-word cells on each side
        const deleted = Array.from({ length: 1500 }, (_, i) => `l${i}`);
        const inserted = Array.from({ length: 1500 }, (_, i) => `r${i}`);
        expect(pairBlocks(deleted, inserted, similarity, 0.4)).toBeNull();
    });

    it('gives up when the time is up', () => {
        const deleted = Array.from({ length: 40 }, (_, i) => `${A} ${i}`);
        const inserted = Array.from({ length: 40 }, (_, i) => `${A2} ${i}`);
        const past = Date.now() - 1;
        expect(
            pairBlocks(deleted, inserted, similarity, 0.4, DEFAULT_MAX_PAIRING_COMPARISONS, past)
        ).toBeNull();
    });

    it('still pairs a run of short blocks', () => {
        const deleted = Array.from({ length: 40 }, (_, i) => `${A} ${i}`);
        const inserted = Array.from({ length: 40 }, (_, i) => `${A2} ${i}`);
        expect(pairBlocks(deleted, inserted, similarity, 0.4)).toHaveLength(40);
    });
});

describe('WordSequenceSimilarity', () => {
    const similarity = new WordSequenceSimilarity();

    it('scores from 0 to 1', () => {
        expect(similarity.score(['a', 'b'], ['a', 'b'])).toBe(1);
        expect(similarity.score(['a'], ['b'])).toBe(0);
        expect(similarity.score([], ['b'])).toBe(0);
    });

    it('notices word order', () => {
        expect(similarity.score(['a', 'b', 'c'], ['c', 'b', 'a'])).toBeLessThan(0.5);
    });
});

describe('resolveSimilarity', () => {
    it('knows word-sequence', () => {
        expect(resolveSimilarity('word-sequence')).toBeInstanceOf(WordSequenceSimilarity);
    });

    it('fails on an unknown name', () => {
        expect(() => resolveSimilarity('nonsense')).toThrow('nonsense');
    });
});

describe('visibleSegments', () => {
    // Brute force: the definition the binary search must agree with
    const expected = (left: number[], right: number[], height: number) => {
        const visible: number[] = [];
        for (let i = 0; i + 1 < left.length; i++) {
            const below = Math.max(left[i + 1], right[i + 1]) < 0;
            const above = Math.min(left[i], right[i]) > height;
            if (!below && !above) visible.push(i);
        }
        return visible;
    };
    const range = (left: number[], right: number[], height: number) => {
        const [from, to] = visibleSegments(left, 0, right, 0, height);
        return Array.from({ length: to - from }, (_, k) => from + k);
    };

    it('applies each side its own shift', () => {
        // The same layout as content positions, scrolled by 1000 on the left and 2000 on the right
        const left = [500, 900, 1050, 1120, 1900];
        const right = [1500, 1600, 2600, 2700, 2900];
        const [from, to] = visibleSegments(left, -1000, right, -2000, 300);
        expect([from, to]).toEqual([1, 4]);
    });

    it('finds the segments reaching into the strip on either side', () => {
        // Segment 0 is above the strip on both sides. Segment 2 is in view on the left only, while
        // on the right it lies below the strip; segment 3 covers the whole strip on the left.
        const left = [-500, -100, 50, 120, 900];
        const right = [-500, -400, 600, 700, 900];
        expect(range(left, right, 300)).toEqual([1, 2, 3]);
        expect(range(left, right, 300)).toEqual(expected(left, right, 300));
    });

    it('finds nothing when everything is above or below the strip', () => {
        expect(range([-300, -200, -100], [-300, -250, -100], 300)).toEqual([]);
        expect(range([400, 500, 600], [350, 500, 600], 300)).toEqual([]);
    });

    it('agrees with checking every segment', () => {
        let seed = 7;
        const random = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
        const tops = (n: number) => {
            let top = -2000 + random() * 1000;
            return Array.from(
                { length: n + 1 },
                () => (top += random() < 0.3 ? 0 : random() * 400)
            );
        };
        for (let run = 0; run < 200; run++) {
            const n = 1 + Math.floor(random() * 30);
            const left = tops(n);
            const right = tops(n);
            expect(range(left, right, 600)).toEqual(expected(left, right, 600));
        }
    });
});

describe('syncRegions', () => {
    const regions = (l: string[], r: string[]) => syncRegions(align(source(l), source(r), OPTIONS));

    it('shares keys of matched segments', () => {
        const { left, right } = regions([A, B], [A2, B]);
        expect(left.map((x) => x.key)).toEqual(right.map((x) => x.key));
    });

    it('gives an inserted block a key on one side only', () => {
        const { left, right } = regions([A, B], [A, X, B]);
        expect(left).toHaveLength(2);
        expect(right).toHaveLength(3);
        expect(left[1].key).toBe(right[2].key);
    });

    it('shares the key of a replacement', () => {
        const { left, right } = regions([A, B, C], [A, X, C]);
        expect(left.map((x) => x.key)).toEqual(right.map((x) => x.key));
    });

    it('tells each side the kind of its regions', () => {
        const { left, right } = regions([A, B], [A2, X, B]);
        expect(left.map((x) => x.kind)).toEqual(['changed', 'unchanged']);
        expect(right.map((x) => x.kind)).toEqual(['changed', 'inserted', 'unchanged']);
    });

    it('marks a replacement as replaced on both sides', () => {
        const { left, right } = regions([A, B, C], [A, X, C]);
        expect(left.map((x) => x.kind)).toEqual(['unchanged', 'replaced', 'unchanged']);
        expect(right.map((x) => x.kind)).toEqual(['unchanged', 'replaced', 'unchanged']);
    });
});
