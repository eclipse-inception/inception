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
import { diffArrays } from 'diff';
import {
    firstIndex,
    type DiffKind,
    type DiffSource,
    type ExternalSyncRegion,
} from '@inception-project/inception-js-api';

/**
 * A stretch of the alignment. The ranges are half-open block indices, empty on the side where a
 * deleted or inserted block does not exist.
 */
export type Segment = {
    kind: DiffKind;
    leftStart: number;
    leftEnd: number;
    rightStart: number;
    rightEnd: number;
    /**
     * Where the segment starts on each side, as a document offset. On a side without blocks, where
     * it would start: at the next block, or at the end of the document.
     */
    leftOffset: number;
    rightOffset: number;
    /**
     * For a changed segment, the text of its block on each side, as the editors reported it, for
     * comparing the two word by word.
     */
    texts?: [string, string];
    /**
     * Set if the alignment gave up on this stretch, because comparing it would have taken too
     * long. Its blocks are then shown as deleted, inserted or replaced without knowing whether some
     * of them still match, which the reader must be able to tell from a real rewrite.
     */
    uncompared?: true;
};

export type Alignment = {
    segments: Segment[];
};

/** A segment as the alignment builds it, before it knows where its blocks are in the documents. */
type Run = Omit<Segment, 'leftOffset' | 'rightOffset'>;

/**
 * How alike two blocks are, given their words: from 0 (nothing in common) to 1 (the same).
 */
export interface BlockSimilarity {
    score(a: string[], b: string[]): number;
}

/** Scoring two blocks is quadratic in their length, and the start of a long block tells enough. */
const MAX_SCORED_WORDS = 200;

/**
 * {@code 2 * LCS / (|a| + |b|)} over the words. Unlike measures over sets of words, this notices
 * when two blocks merely share common words in a different order.
 */
export class WordSequenceSimilarity implements BlockSimilarity {
    score(a: string[], b: string[]): number {
        const xl = Math.min(a.length, MAX_SCORED_WORDS);
        const yl = Math.min(b.length, MAX_SCORED_WORDS);
        if (xl === 0 || yl === 0) return 0;

        let previous = new Uint16Array(yl + 1);
        let current = new Uint16Array(yl + 1);
        for (let i = 1; i <= xl; i++) {
            for (let j = 1; j <= yl; j++) {
                current[j] =
                    a[i - 1] === b[j - 1]
                        ? previous[j - 1] + 1
                        : Math.max(previous[j], current[j - 1]);
            }
            [previous, current] = [current, previous];
        }
        return (2 * previous[yl]) / (xl + yl);
    }
}

const SIMILARITY_MEASURES: Record<string, () => BlockSimilarity> = {
    'word-sequence': () => new WordSequenceSimilarity(),
};

/**
 * @throws Error if there is no measure of that name, so that a misconfiguration does not silently
 *         produce an alignment by another measure.
 */
export function resolveSimilarity(name: string): BlockSimilarity {
    const factory = SIMILARITY_MEASURES[name];
    if (!factory) {
        throw new Error(
            `Unknown similarity measure [${name}]. Known: ${Object.keys(SIMILARITY_MEASURES)}`
        );
    }
    return factory();
}

export type AlignmentOptions = {
    similarity: BlockSimilarity;
    /** Score from which two blocks count as one changed block. */
    pairingThreshold: number;
    /** Whether shared section keys split the documents before the diff. */
    anchorsEnabled: boolean;
    /** Score from which two sections sharing a key count as the same section. */
    anchorThreshold: number;
    /**
     * A run of changed blocks whose pairing would cost more than this is not paired, see
     * {@link pairBlocks}. The cost is the word comparisons plus a fixed cost per pair of blocks.
     */
    maxPairingComparisons?: number;
    /** Above this edit distance the diff gives up on a partition: all deleted plus all inserted. */
    maxEditLength?: number;
    /**
     * How long the whole alignment may take, in milliseconds. The limits above bound the work by
     * its size, but not by its time: a long partition can take long before it reaches them. What
     * is not compared once the time is up is marked {@link Segment.uncompared}.
     */
    timeLimit?: number;
};

/** Some tens of milliseconds of scoring, e.g. twenty paragraphs of ninety words on each side. */
export const DEFAULT_MAX_PAIRING_COMPARISONS = 4_000_000;
/** The alignment runs on the UI thread, once per pair of documents. */
export const DEFAULT_ALIGNMENT_TIME_LIMIT = 500;
const DEFAULT_MAX_EDIT_LENGTH = 5_000;
/** What filling one cell of the pairing table costs beyond its word comparisons, in those. */
const PAIRING_COST_PER_PAIR = 50;

function normalize(text: string): string {
    return text.replace(/\s+/g, ' ').trim();
}

function words(text: string): string[] {
    return text.toLowerCase().match(/[\p{L}\p{N}]+/gu) ?? [];
}

/**
 * Pair blocks of a run of deleted blocks with blocks of the adjacent run of inserted blocks, as a
 * dynamic programme maximizing the total score. It only allows pairs in document order, because a
 * pair crossing another could not be drawn.
 * <p>
 * Every block is scored against every other, and a score costs about the product of the words of
 * the two blocks, as far as the measure looks at them. So the cost of a run grows with its words,
 * not only with its blocks: a rewritten chapter of long paragraphs can take seconds. Each pair also
 * has a fixed cost, which dominates for many short blocks, e.g. a rewritten table. A run costing
 * more than {@code maxComparisons} word comparisons is not paired, nor is one still being scored
 * at {@code deadline}.
 *
 * @return for pairs, the indices into both runs, in ascending order; null if the run is not paired
 *         for its cost or its time.
 */
export function pairBlocks(
    deleted: string[],
    inserted: string[],
    similarity: BlockSimilarity,
    threshold: number,
    maxComparisons = DEFAULT_MAX_PAIRING_COMPARISONS,
    deadline = Infinity
): [number, number][] | null {
    const n = deleted.length;
    const m = inserted.length;
    if (n === 0 || m === 0) return [];

    const deletedWords = deleted.map(words);
    const insertedWords = inserted.map(words);
    const scored = (blocks: string[][]) =>
        blocks.reduce((sum, w) => sum + Math.min(w.length, MAX_SCORED_WORDS), 0);
    const cost = scored(deletedWords) * scored(insertedWords) + n * m * PAIRING_COST_PER_PAIR;
    if (cost > maxComparisons) return null;

    const best: Float64Array[] = [];
    const score: Float64Array[] = [];
    for (let i = 0; i <= n; i++) {
        best.push(new Float64Array(m + 1));
        score.push(new Float64Array(m + 1));
    }

    for (let i = n - 1; i >= 0; i--) {
        if (Date.now() > deadline) return null;
        for (let j = m - 1; j >= 0; j--) {
            const s = similarity.score(deletedWords[i], insertedWords[j]);
            score[i][j] = s;
            const pair = s >= threshold ? s + best[i + 1][j + 1] : -1;
            best[i][j] = Math.max(best[i + 1][j], best[i][j + 1], pair);
        }
    }

    const pairs: [number, number][] = [];
    let i = 0;
    let j = 0;
    while (i < n && j < m) {
        if (score[i][j] >= threshold && best[i][j] === score[i][j] + best[i + 1][j + 1]) {
            pairs.push([i, j]);
            i++;
            j++;
        } else if (best[i][j] === best[i + 1][j]) {
            i++;
        } else {
            j++;
        }
    }
    return pairs;
}

type Partition = { leftStart: number; leftEnd: number; rightStart: number; rightEnd: number };

/** One document as the alignment sees it. All arrays are indexed by block, like its units. */
type Side = {
    source: DiffSource;
    /** The normalized text of each block. */
    texts: string[];
    /** Each text as a number, equal for equal texts on both sides. */
    ids: number[];
};

type Sides = { left: Side; right: Side };

/** What every step of the alignment needs besides the two sides. */
type AlignContext = { options: AlignmentOptions; deadline: number };

type KeyedSection = { key: string; first: number; last: number };

/**
 * The section's blocks. A section only runs to the next section start, nested ones included, which
 * is the same flat view of the document scroll sync has.
 */
function resolveSections(source: DiffSource) {
    const { sections, units } = source;
    const counts = new Map<string, number>();
    sections.forEach((s) => counts.set(s.key, (counts.get(s.key) ?? 0) + 1));

    const sorted = [...sections].sort((a, b) => a.start - b.start);
    const result = new Map<string, KeyedSection>();
    let block = 0;
    sorted.forEach((section, i) => {
        while (block < units.length && units[block].end <= section.start) block++;
        const nextStart = sorted[i + 1]?.start ?? Number.POSITIVE_INFINITY;
        let last = block;
        while (last < units.length && units[last].start < nextStart) last++;
        if (!section.generated && counts.get(section.key) === 1 && last > block) {
            result.set(section.key, { key: section.key, first: block, last });
        }
    });
    return result;
}

/**
 * The longest run of candidates ascending on both sides, given that they are sorted on the left. Two
 * sections can start in the same block, so the left side must be checked as well.
 */
function longestAscending(candidates: { left: number; right: number }[]) {
    const lengths = candidates.map(() => 1);
    const previous = candidates.map(() => -1);
    let end = -1;
    candidates.forEach((candidate, i) => {
        for (let j = 0; j < i; j++) {
            if (
                candidates[j].left < candidate.left &&
                candidates[j].right < candidate.right &&
                lengths[j] + 1 > lengths[i]
            ) {
                lengths[i] = lengths[j] + 1;
                previous[i] = j;
            }
        }
        if (end < 0 || lengths[i] > lengths[end]) end = i;
    });

    const result: { left: number; right: number }[] = [];
    for (let i = end; i >= 0; i = previous[i]) result.push(candidates[i]);
    return result.reverse();
}

function sample(texts: string[], first: number, last: number): string[] {
    const sampled: string[] = [];
    for (let i = first; i < last && sampled.length < MAX_SCORED_WORDS; i++) {
        // Sliced before spreading: a single block can have more words than a call takes arguments
        sampled.push(...words(texts[i]).slice(0, MAX_SCORED_WORDS - sampled.length));
    }
    return sampled;
}

/**
 * Split the documents at the sections both have under a key taken from the document, whose content
 * also agrees, and which keep their order. A wrong anchor is worse than none, because the diff can
 * never look across it. A key alone proves little: a numbered key moves on to other content as soon
 * as a chapter is inserted before it. Sections not yet scored at {@code deadline} are no anchors.
 */
function partition({ left, right }: Sides, { options, deadline }: AlignContext): Partition[] {
    const whole = (start: { left: number; right: number }): Partition => ({
        leftStart: start.left,
        leftEnd: left.texts.length,
        rightStart: start.right,
        rightEnd: right.texts.length,
    });

    if (!options.anchorsEnabled) return [whole({ left: 0, right: 0 })];

    const leftSections = resolveSections(left.source);
    const rightSections = resolveSections(right.source);

    const candidates: { left: number; right: number }[] = [];
    for (const [key, section] of leftSections) {
        if (Date.now() > deadline) break;
        const other = rightSections.get(key);
        if (!other) continue;
        const score = options.similarity.score(
            sample(left.texts, section.first, section.last),
            sample(right.texts, other.first, other.last)
        );
        if (score >= options.anchorThreshold) {
            candidates.push({ left: section.first, right: other.first });
        }
    }
    candidates.sort((a, b) => a.left - b.left);

    const anchors = longestAscending(candidates);
    const partitions: Partition[] = [];
    let current = { left: 0, right: 0 };
    for (const anchor of anchors) {
        if (anchor.left === current.left && anchor.right === current.right) continue;
        partitions.push({
            leftStart: current.left,
            leftEnd: anchor.left,
            rightStart: current.right,
            rightEnd: anchor.right,
        });
        current = anchor;
    }
    partitions.push(whole(current));
    return partitions;
}

function alignChangedRun(
    run: Partition,
    { left, right }: Sides,
    { options, deadline }: AlignContext,
    emit: (segment: Run) => void
): void {
    const pairs =
        Date.now() > deadline
            ? null
            : pairBlocks(
                  left.texts.slice(run.leftStart, run.leftEnd),
                  right.texts.slice(run.rightStart, run.rightEnd),
                  options.similarity,
                  options.pairingThreshold,
                  options.maxPairingComparisons,
                  deadline
              );

    if (!pairs) {
        emitUnmatched(run, emit, true);
        return;
    }

    let l = run.leftStart;
    let r = run.rightStart;
    const emitUnpaired = (leftEnd: number, rightEnd: number) =>
        emitUnmatched({ leftStart: l, leftEnd, rightStart: r, rightEnd }, emit);
    for (const [i, j] of pairs) {
        const leftIndex = run.leftStart + i;
        const rightIndex = run.rightStart + j;
        emitUnpaired(leftIndex, rightIndex);
        emit({
            kind: 'changed',
            leftStart: leftIndex,
            leftEnd: leftIndex + 1,
            rightStart: rightIndex,
            rightEnd: rightIndex + 1,
        });
        l = leftIndex + 1;
        r = rightIndex + 1;
    }
    emitUnpaired(run.leftEnd, run.rightEnd);
}

/** All blocks of {@code part} as deleted plus inserted, optionally marked as not compared. */
function emitUnmatched(part: Partition, emit: (segment: Run) => void, uncompared = false): void {
    const { leftStart, leftEnd, rightStart, rightEnd } = part;
    const flag = uncompared ? { uncompared: true as const } : {};
    if (leftStart < leftEnd) {
        emit({ kind: 'deleted', leftStart, leftEnd, rightStart, rightEnd: rightStart, ...flag });
    }
    if (rightStart < rightEnd) {
        emit({ kind: 'inserted', leftStart: leftEnd, leftEnd, rightStart, rightEnd, ...flag });
    }
}

function alignPartition(
    part: Partition,
    sides: Sides,
    context: AlignContext,
    emit: (segment: Run) => void
): void {
    // Once the time is up the diff still runs, because it returns partitions that are equal, or that
    // differ only in blocks one side does not have, without a search
    const changes = diffArrays(
        sides.left.ids.slice(part.leftStart, part.leftEnd),
        sides.right.ids.slice(part.rightStart, part.rightEnd),
        {
            maxEditLength: context.options.maxEditLength ?? DEFAULT_MAX_EDIT_LENGTH,
            timeout: Math.max(0, context.deadline - Date.now()),
        }
    );

    if (!changes) {
        // Too different or too long to be worth a diff, and so not worth pairing either
        emitUnmatched(part, emit, true);
        return;
    }

    let l = part.leftStart;
    let r = part.rightStart;
    let run: Partition | null = null;
    const flush = () => {
        if (run) alignChangedRun(run, sides, context, emit);
        run = null;
    };
    for (const change of changes) {
        const count = change.count ?? change.value.length;
        if (change.added || change.removed) {
            run ??= { leftStart: l, leftEnd: l, rightStart: r, rightEnd: r };
            if (change.removed) {
                l += count;
                run.leftEnd = l;
            } else {
                r += count;
                run.rightEnd = r;
            }
        } else {
            flush();
            emit({
                kind: 'unchanged',
                leftStart: l,
                leftEnd: l + count,
                rightStart: r,
                rightEnd: r + count,
            });
            l += count;
            r += count;
        }
    }
    flush();
}

/**
 * Turn each deletion directly followed by an insertion into one replaced segment: blocks on both
 * sides in the same place that are too different to count as changed. Scroll sync moves through
 * them together, and the strip draws them as one band, instead of a deletion and an insertion that
 * meet at the same point. Deletions are always emitted before the insertions next to them.
 */
function mergeReplacements(segments: Run[]): void {
    let out = 0;
    for (let i = 0; i < segments.length; i++) {
        const segment = segments[i];
        const next = segments[i + 1];
        if (segment.kind === 'deleted' && next?.kind === 'inserted') {
            segments[out++] = {
                kind: 'replaced',
                leftStart: segment.leftStart,
                leftEnd: segment.leftEnd,
                rightStart: next.rightStart,
                rightEnd: next.rightEnd,
                ...(segment.uncompared || next.uncompared ? { uncompared: true } : {}),
            };
            i++;
        } else {
            segments[out++] = segment;
        }
    }
    segments.length = out;
}

/**
 * Align the blocks of two documents. Everything but the result is dropped when this returns,
 * including the text, apart from that of the changed blocks.
 */
export function align(left: DiffSource, right: DiffSource, options: AlignmentOptions): Alignment {
    // Equal text means equal id, so the diff compares numbers instead of strings
    const ids = new Map<string, number>();
    const intern = (text: string) => {
        let id = ids.get(text);
        if (id === undefined) {
            id = ids.size;
            ids.set(text, id);
        }
        return id;
    };

    const sideOf = (source: DiffSource): Side => {
        const texts = source.units.map((u) => normalize(u.text));
        return { source, texts, ids: texts.map(intern) };
    };
    const sides: Sides = { left: sideOf(left), right: sideOf(right) };

    const segments: Run[] = [];
    const append = (segment: Run) => {
        const last = segments[segments.length - 1];
        if (last && last.kind === 'unchanged' && segment.kind === 'unchanged') {
            last.leftEnd = segment.leftEnd;
            last.rightEnd = segment.rightEnd;
        } else {
            segments.push(segment);
        }
    };
    const context: AlignContext = {
        options,
        deadline: Date.now() + (options.timeLimit ?? DEFAULT_ALIGNMENT_TIME_LIMIT),
    };
    for (const part of partition(sides, context)) {
        // Replacements are merged per partition: like the diff, they never reach across an anchor
        const partSegments: Run[] = [];
        alignPartition(part, sides, context, (s) => partSegments.push(s));
        mergeReplacements(partSegments);
        partSegments.forEach(append);
    }

    const leftEnd = left.units[left.units.length - 1]?.end ?? 0;
    const rightEnd = right.units[right.units.length - 1]?.end ?? 0;
    return {
        segments: segments.map((segment) => ({
            ...segment,
            leftOffset: left.units[segment.leftStart]?.start ?? leftEnd,
            rightOffset: right.units[segment.rightStart]?.start ?? rightEnd,
            // A changed segment has exactly one block on each side
            ...(segment.kind === 'changed'
                ? {
                      texts: [
                          left.units[segment.leftStart].text,
                          right.units[segment.rightStart].text,
                      ] as [string, string],
                  }
                : {}),
        })),
    };
}

/**
 * The segments a band of the strip has to be drawn for: those reaching into [0, height] on either
 * side. {@code leftTops} and {@code rightTops} hold one top per segment plus the end of the last one,
 * as positions in each side's content, and never decrease. Adding a side's shift turns them into
 * strip coordinates. Segment {@code i} spans {@code tops[i]} to {@code tops[i + 1]}, so both the
 * tops and the bottoms of the segments never decrease, and the visible ones are a contiguous range:
 * found by binary search, without walking the segments of a long document on every frame.
 *
 * @return the range as {@code [from, to)}; empty if none is visible.
 */
export function visibleSegments(
    leftTops: number[],
    leftShift: number,
    rightTops: number[],
    rightShift: number,
    height: number
): [number, number] {
    const count = Math.min(leftTops.length, rightTops.length) - 1;
    // The first segment whose bottom on either side is at or below the strip top
    const from = firstIndex(
        count,
        (i) => Math.max(leftTops[i + 1] + leftShift, rightTops[i + 1] + rightShift) >= 0
    );
    // The first segment whose top on both sides is below the strip bottom: the end of the range
    const to = firstIndex(
        count,
        (i) => Math.min(leftTops[i] + leftShift, rightTops[i] + rightShift) > height
    );
    return [from, Math.max(from, to)];
}

/**
 * Turn an alignment into scroll-sync regions for both sides. Each segment gets one key, used on
 * every side it has blocks on: matched and replaced segments on both, deleted and inserted ones on
 * one. Each region carries the kind of its segment.
 */
export function syncRegions(alignment: Alignment): {
    left: ExternalSyncRegion[];
    right: ExternalSyncRegion[];
} {
    const left: ExternalSyncRegion[] = [];
    const right: ExternalSyncRegion[] = [];
    alignment.segments.forEach((segment, i) => {
        const key = `diff-${i}`;
        const { kind } = segment;
        if (segment.leftStart < segment.leftEnd) {
            left.push({ key, start: segment.leftOffset, kind });
        }
        if (segment.rightStart < segment.rightEnd) {
            right.push({ key, start: segment.rightOffset, kind });
        }
    });
    return { left, right };
}
