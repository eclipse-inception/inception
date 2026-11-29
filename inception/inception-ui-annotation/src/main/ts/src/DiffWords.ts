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
import { diffArrays } from 'diff';
import type { DiffSpan } from '@inception-project/inception-js-api';
import type { Alignment } from './DiffAlignment';

/** A token of a text, with its position in it. */
export type Token = {
    text: string;
    start: number;
    end: number;
};

/** The changed stretches of two texts, as [start, end) positions in each. */
export type WordChanges = {
    left: [number, number][];
    right: [number, number][];
};

/** A pair of blocks too different to be diffed word by word cheaply gets no word changes. */
const DEFAULT_MAX_EDIT_LENGTH = 1_000;
/**
 * The word diff of a block runs on the UI thread while scrolling, in milliseconds. A long block
 * with many changes may need more than its edits suggest.
 */
export const DEFAULT_WORD_DIFF_TIME_LIMIT = 20;

// Browsers without Intl.Segmenter get the regular expression fallback in tokenize()
const segmenter =
    typeof Intl.Segmenter === 'function'
        ? new Intl.Segmenter(undefined, { granularity: 'word' })
        : null;

/**
 * Something visible: not whitespace, nor one of the invisible characters that only mark where a
 * line may break or must not, which {@code trim()} keeps.
 */
const VISIBLE = /[^\s\u200B-\u200D\u2060\uFEFF]/u;

// Scripts written without spaces between words
const UNSPACED = '\\p{Script=Han}\\p{Script=Hiragana}\\p{Script=Katakana}';

/**
 * Without word segmentation: a character of a script written without spaces, or a run of other
 * letters and digits, or any other character; each with the combining marks that follow it.
 */
const FALLBACK_TOKEN = new RegExp(
    `[${UNSPACED}]\\p{M}*|(?:(?![${UNSPACED}])[\\p{L}\\p{N}]\\p{M}*)+|\\S\\p{M}*`,
    'gu'
);

/**
 * Split a text into words and punctuation, leaving out whitespace. Words come from the browser's
 * word segmentation, which also splits text written without spaces, such as Chinese or Japanese.
 * Without it, runs of letters and digits are words, each character of a script written without
 * spaces is a word, and every other character is a token of its own.
 */
export function tokenize(text: string): Token[] {
    const tokens: Token[] = [];
    const add = (token: string, start: number) => {
        if (VISIBLE.test(token)) tokens.push({ text: token, start, end: start + token.length });
    };

    if (segmenter) {
        for (const { segment, index } of segmenter.segment(text)) {
            add(segment, index);
        }
        return tokens;
    }

    for (const match of text.matchAll(FALLBACK_TOKEN)) {
        add(match[0], match.index!);
    }
    return tokens;
}

/**
 * Compare two texts word by word. Adjacent changed tokens make up one stretch, so that the
 * whitespace between them is marked as well. Unlike the alignment, the comparison sees case and
 * punctuation: it shows what really changed between two blocks already known to belong together.
 *
 * @return null if the texts differ in more than {@code maxEditLength} tokens, or if comparing them
 *         takes longer than {@code timeLimit} milliseconds.
 */
export function diffWords(
    left: string,
    right: string,
    maxEditLength = DEFAULT_MAX_EDIT_LENGTH,
    timeLimit = DEFAULT_WORD_DIFF_TIME_LIMIT
): WordChanges | null {
    const leftTokens = tokenize(left);
    const rightTokens = tokenize(right);
    const changes = diffArrays(
        leftTokens.map((t) => t.text),
        rightTokens.map((t) => t.text),
        { maxEditLength, timeout: timeLimit }
    );
    if (!changes) return null;

    const result: WordChanges = { left: [], right: [] };
    let l = 0;
    let r = 0;
    for (const change of changes) {
        const count = change.count ?? change.value.length;
        if (change.removed) {
            result.left.push([leftTokens[l].start, leftTokens[l + count - 1].end]);
            l += count;
        } else if (change.added) {
            result.right.push([rightTokens[r].start, rightTokens[r + count - 1].end]);
            r += count;
        } else {
            l += count;
            r += count;
        }
    }
    return result;
}

/**
 * The changed words of the changed segments in {@code [from, to)}, as document offsets on each side.
 * The word diff of a segment is computed the first time it is asked for and kept in {@code cache},
 * by segment index, so that scrolling back and forth does not compute it again. A segment whose
 * words cannot be compared is kept as null.
 */
export function wordHighlights(
    alignment: Alignment,
    from: number,
    to: number,
    cache: Map<number, WordChanges | null>,
    maxEditLength = DEFAULT_MAX_EDIT_LENGTH,
    timeLimit = DEFAULT_WORD_DIFF_TIME_LIMIT
): { left: DiffSpan[]; right: DiffSpan[] } {
    const left: DiffSpan[] = [];
    const right: DiffSpan[] = [];
    for (let i = from; i < to; i++) {
        const segment = alignment.segments[i];
        if (!segment.texts) continue;

        let changes = cache.get(i);
        if (changes === undefined) {
            changes = diffWords(segment.texts[0], segment.texts[1], maxEditLength, timeLimit);
            cache.set(i, changes);
        }
        if (!changes) continue;

        const leftBase = segment.leftOffset;
        for (const [start, end] of changes.left) {
            left.push({ start: leftBase + start, end: leftBase + end, kind: 'deleted' });
        }
        const rightBase = segment.rightOffset;
        for (const [start, end] of changes.right) {
            right.push({ start: rightBase + start, end: rightBase + end, kind: 'inserted' });
        }
    }
    return { left, right };
}
