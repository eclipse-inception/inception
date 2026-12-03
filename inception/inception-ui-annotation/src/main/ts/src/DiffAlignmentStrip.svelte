<script lang="ts" module>
    /** Which strip set an editor's regions, as a replaced strip cleans up after the new one started. */
    const regionOwners = new WeakMap<object, Element>();
</script>

<script lang="ts">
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
    import { onMount } from 'svelte';
    import type {
        AnnotationEditor,
        DiffKind,
        DiffMark,
        ViewportGeometry,
    } from '@inception-project/inception-js-api';
    import {
        align,
        resolveSimilarity,
        syncRegions,
        visibleSegments,
        type Alignment,
    } from './DiffAlignment';
    import { wordHighlights, type WordChanges } from './DiffWords';

    /**
     * How far beyond the strip, in strip heights, changed words are highlighted as well, so that
     * scrolling shows them in place. The same margin as the marks the editors draw for the regions.
     */
    const WORD_MARGIN = 0.5;

    const UNCOMPARED_NOTE = 'Not compared: comparing this part would take too long';
    const WORDS_UNCOMPARED_NOTE = 'Changed words not shown: comparing them would take too long';

    interface Props {
        leftEditorId: string;
        rightEditorId: string;
        similarityMeasure: string;
        similarityThreshold: number;
        anchorsEnabled: boolean;
        anchorThreshold: number;
        /** How the editors mark the regions; if not given, they mark them as they do by default. */
        marks?: DiffMark[];
    }

    let {
        leftEditorId,
        rightEditorId,
        similarityMeasure,
        similarityThreshold,
        anchorsEnabled,
        anchorThreshold,
        marks,
    }: Props = $props();

    /**
     * {@code segment} is the index of the segment the band connects, {@code note} says why a band is
     * not compared in full, if it is not.
     */
    type Band = { segment: number; path: string; kind: DiffKind; note?: string };

    let root: HTMLElement;
    let bands = $state<Band[]>([]);
    let width = $state(0);
    let height = $state(0);
    /** The part of the strip both editor viewports show, as an inset from its top and bottom. */
    let clipTop = $state(0);
    let clipBottom = $state(0);
    let error = $state<string | null>(null);

    type Measured = { tops: number[]; layout: string };

    let leftEditor: AnnotationEditor | undefined;
    let rightEditor: AnnotationEditor | undefined;
    /** The editors the strip failed to align, not to be tried again until one is replaced. */
    let failedLeft: AnnotationEditor | undefined;
    let failedRight: AnnotationEditor | undefined;
    let alignment: Alignment | null = null;
    /**
     * The offsets of the segment boundaries on each side, one per segment. An empty range measures
     * as the boundary it sits on.
     */
    let leftMeasurable: number[] = [];
    let rightMeasurable: number[] = [];
    let leftMeasured: Measured | null = null;
    let rightMeasured: Measured | null = null;
    let lastFrame = '';
    /** The word diffs of the changed segments computed so far, by segment index. */
    let wordCache = new Map<number, WordChanges | null>();
    /** The segments whose changed words the editors were last given, as "from:to". */
    let wordWindow = '';

    function peer(id: string): AnnotationEditor | undefined {
        return (window as any).ExternalEditor?.viewportSync?.getEditor?.(id);
    }

    function clearRegions(editor?: AnnotationEditor) {
        if (editor && regionOwners.get(editor) === root) {
            editor.setExternalSyncRegions?.(null);
            editor.setDiffDisplay?.(null);
            editor.setDiffHighlights?.(null);
            regionOwners.delete(editor);
        }
    }

    /** Let go of the editors and the alignment, e.g. when one of the editors is gone. */
    function release() {
        if (!leftEditor && !rightEditor) return;

        clearRegions(leftEditor);
        clearRegions(rightEditor);
        leftEditor = undefined;
        rightEditor = undefined;
        alignment = null;
        bands = [];
    }

    /** Take on a new pair of editors, to be aligned once both have loaded their documents. */
    function adopt(left: AnnotationEditor, right: AnnotationEditor) {
        release();
        leftEditor = left;
        rightEditor = right;
    }

    function compute() {
        const left = leftEditor!;
        const right = rightEditor!;
        const leftSource = left.getDiffSource?.();
        const rightSource = right.getDiffSource?.();
        if (!leftSource || !rightSource) return;

        const start = performance.now();
        alignment = align(leftSource, rightSource, {
            similarity: resolveSimilarity(similarityMeasure),
            pairingThreshold: similarityThreshold,
            anchorsEnabled,
            anchorThreshold,
        });
        console.debug(
            `[DiffAlignmentStrip] Aligned [${leftSource.units.length}] and [${rightSource.units.length}] blocks into [${alignment.segments.length}] segments in [${performance.now() - start}]ms`
        );
        leftMeasurable = alignment.segments.map((s) => s.leftOffset);
        rightMeasurable = alignment.segments.map((s) => s.rightOffset);

        const regions = syncRegions(alignment);
        left.setExternalSyncRegions?.(regions.left);
        right.setExternalSyncRegions?.(regions.right);
        if (marks) {
            left.setDiffDisplay?.({ marks, side: 'left' });
            right.setDiffDisplay?.({ marks, side: 'right' });
        }
        regionOwners.set(left, root);
        regionOwners.set(right, root);
        leftMeasured = null;
        rightMeasured = null;
        lastFrame = '';
        wordCache = new Map();
        wordWindow = '';
        error = null;
    }

    function measured(
        editor: AnnotationEditor,
        geometry: ViewportGeometry,
        current: Measured | null,
        measurable: number[]
    ): Measured {
        const layout = geometry.layout;
        if (current?.layout === layout) return current;

        // One top per segment boundary
        const tops = editor.measureOffsets?.(measurable) ?? [];
        tops.push(geometry.scrollHeight);
        return { tops, layout };
    }

    function render() {
        if (!alignment || !leftEditor || !rightEditor) return;

        const left = leftEditor.getViewportGeometry?.();
        const right = rightEditor.getViewportGeometry?.();
        if (!left || !right) return;

        const rect = root.getBoundingClientRect();
        const frame = [
            left.scrollTop,
            left.top,
            left.clientHeight,
            left.layout,
            right.scrollTop,
            right.top,
            right.clientHeight,
            right.layout,
            rect.top,
            rect.width,
            rect.height,
        ].join();
        if (frame === lastFrame) return;
        lastFrame = frame;

        leftMeasured = measured(leftEditor, left, leftMeasured, leftMeasurable);
        rightMeasured = measured(rightEditor, right, rightMeasured, rightMeasurable);

        width = rect.width;
        height = rect.height;

        // Beside the card headers and action bars, the bands would point at text scrolled away
        const viewTop = Math.max(0, Math.max(left.top, right.top) - rect.top);
        const viewBottom = Math.min(
            rect.height,
            Math.min(left.top + left.clientHeight, right.top + right.clientHeight) - rect.top
        );
        clipTop = viewTop;
        clipBottom = Math.max(0, rect.height - Math.max(viewTop, viewBottom));

        const leftShift = left.top - left.scrollTop - rect.top;
        const rightShift = right.top - right.scrollTop - rect.top;
        const leftTops = leftMeasured.tops;
        const rightTops = rightMeasured.tops;
        // First, so that the bands already know which of their blocks the word diff gave up on
        highlightWords(leftTops, leftShift, rightTops, rightShift, rect.height);

        const [from, to] = visibleSegments(
            leftTops,
            leftShift - viewTop,
            rightTops,
            rightShift - viewTop,
            Math.max(0, viewBottom - viewTop)
        );
        const next: Band[] = [];
        const w = rect.width;
        const mid = w / 2;
        for (let i = from; i < to; i++) {
            const segment = alignment.segments[i];
            const leftTop = leftTops[i] + leftShift;
            const leftBottom = leftTops[i + 1] + leftShift;
            const rightTop = rightTops[i] + rightShift;
            const rightBottom = rightTops[i + 1] + rightShift;

            next.push({
                segment: i,
                kind: segment.kind,
                note: segment.uncompared
                    ? UNCOMPARED_NOTE
                    : wordCache.get(i) === null
                      ? WORDS_UNCOMPARED_NOTE
                      : undefined,
                path:
                    `M 0 ${leftTop} C ${mid} ${leftTop}, ${mid} ${rightTop}, ${w} ${rightTop} ` +
                    `L ${w} ${rightBottom} ` +
                    `C ${mid} ${rightBottom}, ${mid} ${leftBottom}, 0 ${leftBottom} Z`,
            });
        }
        bands = next;
    }

    /**
     * Give the editors the changed words of the changed segments in and around the strip. The word
     * diff of a segment is only computed once it comes near, so a long document with many changes
     * costs no more than a short one.
     */
    function highlightWords(
        leftTops: number[],
        leftShift: number,
        rightTops: number[],
        rightShift: number,
        stripHeight: number
    ) {
        const margin = WORD_MARGIN * stripHeight;
        const [from, to] = visibleSegments(
            leftTops,
            leftShift + margin,
            rightTops,
            rightShift + margin,
            stripHeight + 2 * margin
        );
        const window = `${from}:${to}`;
        if (window === wordWindow) return;
        wordWindow = window;

        const spans = wordHighlights(alignment!, from, to, wordCache);
        leftEditor!.setDiffHighlights?.(spans.left);
        rightEditor!.setDiffHighlights?.(spans.right);
    }

    /**
     * Scroll so that both editors' sync points come to lie at the start of the given segment. One
     * editor scrolls there and scroll sync takes the other one along, so that the two stay together
     * when scrolled on. The left editor leads unless only the right has the segment's text.
     */
    function lineUp(index: number) {
        const segment = alignment?.segments[index];
        if (!segment || !leftEditor || !rightEditor) return;

        const [editor, offset] =
            segment.leftStart < segment.leftEnd
                ? [leftEditor, segment.leftOffset]
                : [rightEditor, segment.rightOffset];
        editor.scrollToViewportPosition?.({ begin: offset, fraction: 0, userScroll: true });
    }

    onMount(() => {
        let handle = 0;
        let stopped = false;

        const stop = () => {
            if (stopped) return;
            stopped = true;
            cancelAnimationFrame(handle);
            release();
        };

        const tick = () => {
            // Wicket replaces the element without telling us when it repaints or hides the strip
            if (!root.isConnected) {
                stop();
                return;
            }

            try {
                const left = peer(leftEditorId);
                const right = peer(rightEditorId);
                if (!left || !right) {
                    // The held editor may be destroyed - measuring its detached document is costly
                    release();
                } else if (left === failedLeft && right === failedRight) {
                    // Still the editors that failed, e.g. one of a repainted pane whose new editor
                    // has not registered yet
                } else if (left !== leftEditor || right !== rightEditor) {
                    adopt(left, right);
                }
                if (leftEditor && rightEditor && !alignment) {
                    compute();
                }
                render();
            } catch (e) {
                console.error('[DiffAlignmentStrip] Unable to align the documents', e);
                error = String(e);
                failedLeft = leftEditor;
                failedRight = rightEditor;
                release();
            }

            handle = requestAnimationFrame(tick);
        };
        handle = requestAnimationFrame(tick);

        return stop;
    });
</script>

<div bind:this={root} class="i7n-diff-strip" title={error}>
    <svg
        {width}
        {height}
        aria-hidden="true"
        style:clip-path="inset({clipTop}px 0 {clipBottom}px 0)"
    >
        {#each bands as band, i (i)}
            <!-- A shortcut for the mouse: the strip is hidden from assistive technology, and
                 scrolling either editor gets to the same place -->
            <!-- svelte-ignore a11y_click_events_have_key_events, a11y_no_static_element_interactions -->
            <path
                d={band.path}
                onclick={() => lineUp(band.segment)}
                class="i7n-diff-band i7n-diff-{band.kind}"
                class:i7n-diff-uncompared={band.note}
            >
                {#if band.note}<title>{band.note}</title>{/if}
            </path>
        {/each}
    </svg>
</div>

<style>
    .i7n-diff-strip {
        width: 100%;
        height: 100%;
        overflow: hidden;
    }

    svg {
        display: block;
    }

    .i7n-diff-band {
        stroke-width: 1;
        cursor: pointer;
    }

    .i7n-diff-unchanged {
        fill: rgba(128, 128, 128, 0.12);
        stroke: rgba(128, 128, 128, 0.35);
    }

    .i7n-diff-changed {
        fill: rgba(13, 110, 253, 0.3);
        stroke: rgba(13, 110, 253, 0.7);
    }

    .i7n-diff-replaced {
        fill: rgba(255, 176, 0, 0.35);
        stroke: rgba(230, 150, 0, 0.9);
    }

    .i7n-diff-deleted {
        fill: rgba(220, 53, 69, 0.35);
        stroke: rgba(220, 53, 69, 0.8);
    }

    .i7n-diff-inserted {
        fill: rgba(25, 135, 84, 0.35);
        stroke: rgba(25, 135, 84, 0.8);
    }

    /* Paler, with a dashed outline: what is there is known, how it matches is not */
    .i7n-diff-uncompared {
        fill-opacity: 0.5;
        stroke-dasharray: 4 3;
    }

    /* The band a click would line up */
    .i7n-diff-band:hover {
        stroke-width: 2;
        fill-opacity: 1;
    }

    .i7n-diff-unchanged:hover {
        fill: rgba(128, 128, 128, 0.3);
    }

    .i7n-diff-changed:hover {
        fill: rgba(13, 110, 253, 0.55);
    }

    .i7n-diff-replaced:hover {
        fill: rgba(255, 176, 0, 0.6);
    }

    .i7n-diff-deleted:hover {
        fill: rgba(220, 53, 69, 0.6);
    }

    .i7n-diff-inserted:hover {
        fill: rgba(25, 135, 84, 0.6);
    }
</style>
