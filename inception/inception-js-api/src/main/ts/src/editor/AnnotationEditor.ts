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
import type { Offsets } from '../model/Offsets';
import type { DiffUnit } from '../util/DiffUnits';

/**
 * Vertical scroll position: where an editor's sync point currently falls in the document, expressed
 * layout-independently along the character-offset axis. The sync point is a horizontal line in the
 * viewport that the editor chooses: the viewport top, or a line that moves with the scroll position.
 * The receiver puts the same position at its own sync point. The position is the anchor element the
 * sync point cuts through, as the interval {@code begin..end}, plus {@code fraction}: how far the
 * sync point has progressed through it. Together they denote the fractional character offset
 * {@code begin + fraction*(end-begin)}.
 */
export type ViewportScrollPosition = {
    /** Document character offset at which the topmost visible anchor element begins. */
    begin: number;
    /** End offset of the anchor element, so a receiver can size the anchor. */
    end: number;
    /** Progress (0..1) of the sync point through the anchor element. */
    fraction: number;
    /**
     * The source's overall progress: how far its sync point has got through the range it moves in,
     * in [0,1] (0 = scrolled to the very top, 1 = scrolled to the very bottom). For a sync point at
     * the viewport top that is scrollTop / maxScroll.
     */
    scrollProgress?: number;
    /**
     * Key of the scroll-sync region covering the sync point, when the two documents share a
     * structure (regions are derived from DocumentStructureStrategy section keys). Lets a receiver
     * align by matching region rather than by absolute character offset -- correct even between two
     * different documents. Absent when there is no structure or no covering region; the receiver then
     * falls back to offset/fraction/scrollProgress anchoring.
     */
    sectionKey?: string;
    /**
     * The sync point's position within the keyed region as a pixel fraction in [0,1] (paired with
     * sectionKey). The receiver places its own sync point at the same fraction of its matching
     * region's pixel span.
     */
    sectionFraction?: number;
    /**
     * All of the source's scroll-sync regions in document order, with where each starts. Lets a
     * receiver without a region for {@code sectionKey} interpolate between the nearest regions
     * before and after it that it does have, falling back to offset sync if it has neither. Present
     * whenever {@code sectionKey} is, together with {@code scrollProgress}.
     */
    sections?: SectionTop[];
    /**
     * The source's viewport height in the unit of {@code scrollProgress}, so a receiver can measure
     * lengths in the source's viewport heights. Present together with {@code sections}.
     */
    viewportFraction?: number;
};

/**
 * Where one of the source's scroll-sync regions starts, see {@link ViewportScrollPosition.sections}.
 */
export type SectionTop = {
    /** The region's key. */
    key: string;
    /**
     * Where the region starts, in the same unit as {@code scrollProgress}: the position of the sync
     * point at which it reaches the region's start, as a fraction of the range the sync point moves
     * in, in [0,1]. A region starting beyond the end of that range has 1.
     */
    top: number;
    /**
     * The key of the nearest enclosing region, or undefined when no region encloses it. Lets a
     * receiver tell subsections it lacks from sections it lacks.
     */
    parent?: string;
};

/**
 * Input accepted by {@link AnnotationEditor.scrollToViewportPosition}. A relaxation of
 * {@link ViewportScrollPosition} in which {@code end} is optional: the receiver only needs
 * {@code begin} + {@code fraction} to align its viewport and defaults {@code end} to {@code begin}
 * when absent. A {@link ViewportScrollPosition} is assignable here, so producers can forward one
 * directly.
 */
export type ViewportScrollTarget = {
    /** Document character offset at which the anchor element begins. */
    begin: number;
    /** End offset of the anchor element. Defaults to {@code begin} when omitted. */
    end?: number;
    /** Progress (0..1) of the sync point through the anchor element. */
    fraction: number;
    /** See {@link ViewportScrollPosition.scrollProgress}. */
    scrollProgress?: number;
    /**
     * Key of the scroll-sync region to align to. When this receiver has a matching region it scrolls
     * region-fractionally by {@code sectionFraction} instead of using {@code begin}; on a miss it is
     * ignored.
     */
    sectionKey?: string;
    /** See {@link ViewportScrollPosition.sectionFraction}. */
    sectionFraction?: number;
    /** See {@link ViewportScrollPosition.sections}. */
    sections?: SectionTop[];
    /** See {@link ViewportScrollPosition.viewportFraction}. */
    viewportFraction?: number;
    /**
     * Scroll smoothly, and as if the user scrolled: not as a sync, so that the editor linked to this
     * one follows. Used to bring a given position to the sync point, e.g. when the user clicks a
     * band between two compared documents.
     */
    userScroll?: boolean;
};

/**
 * What an editor reports about its document so that it can be compared with another one.
 */
export type DiffSource = {
    units: DiffUnit[];
    /** The document's keyed sections. */
    sections: DiffSection[];
};

export type DiffSection = {
    key: string;
    start: number;
    /** Whether the key is synthesized rather than taken from the document. */
    generated: boolean;
};

/**
 * How a stretch of one document compares to its counterpart in the other: the same text, similar
 * text, different text in the same place (replaced), or text only one side has (deleted: only the
 * left side has it, inserted: only the right side).
 */
export type DiffKind = 'unchanged' | 'changed' | 'replaced' | 'deleted' | 'inserted';

/**
 * A way of marking the regions of a diff in an editor. They can be combined:
 * {@code lines} draws a line where each region starts, {@code bars} a bar along the edge facing the
 * other editor for each region that differs, {@code tint} a faint tint behind each region that
 * differs.
 */
export type DiffMark = 'lines' | 'bars' | 'tint';

/**
 * How an editor shows the diff regions it was given with {@link
 * AnnotationEditor.setExternalSyncRegions}.
 */
export type DiffDisplay = {
    marks: DiffMark[];
    /** Which of the two editors this one is, so it knows which of its edges faces the other. */
    side: 'left' | 'right';
};

/**
 * A scroll-sync region supplied from outside the editor. It extends to the start of the next one.
 */
export type ExternalSyncRegion = {
    key: string;
    start: number;
    /** If given, the editor marks where the region starts, in a way that tells the kinds apart. */
    kind?: DiffKind;
};

/**
 * A stretch of an editor's text that differs from the corresponding text in the other document:
 * words a changed block lost (deleted, on the left) or gained (inserted, on the right).
 */
export type DiffSpan = {
    start: number;
    end: number;
    kind: 'deleted' | 'inserted';
};

/**
 * Where an editor's scrollable viewport currently is.
 */
export type ViewportGeometry = {
    scrollTop: number;
    scrollHeight: number;
    clientHeight: number;
    /** The top of the viewport in client coordinates of the host page. */
    top: number;
    /**
     * Identifies the layout of the content: positions measured with {@link
     * AnnotationEditor.measureOffsets} and the scroll height hold while this stays the same. It must
     * change whenever the content may have moved: when the scroll area changes size, but also when
     * the content moves without that, e.g. when annotations render into the document. Opaque to the
     * caller.
     */
    layout: string;
};

/**
 * The peer-facing view of the host-page scroll-sync hub: the subset an editor uses to add and
 * remove itself as a sync peer. Kept minimal (and defined here rather than importing the concrete
 * hub) so an editor can register without depending on the external-editor module that owns the hub.
 */
export interface ViewportSyncPeer {
    /**
     * Register {@code aEditor} as a scroll-sync peer under {@code aId}. The editor passes the element
     * whose scrolling moves its viewport as {@code aScope} - the hub listens on that element's owner
     * document and uses it to tell the editor's own scroll apart from unrelated scrolls of nested
     * scrollers sharing the same document. Omit {@code aScope} when the editor scrolls its whole
     * document.
     */
    register(aId: string, aEditor: AnnotationEditor, aScope?: Element): void;

    /** Remove the peer previously registered under {@code aId}, detaching its scroll listener. */
    unregister(aId: string): void;
}

export interface AnnotationEditor {
    loadAnnotations(): void;

    /**
     * Editor should scroll to the given offset. The offset is given in relation to the entire
     * doocument, not to the viewport. So if the editor is showing only a part of the document in
     * its viewport, the offset should be adjusted accordingly.
     */
    scrollTo(args: { offset: number; position?: string; pingRanges?: Offsets[] }): void;

    /**
     * Report the vertical scroll position currently at the editor's sync point (see
     * {@link ViewportScrollPosition}). May return null when the position cannot be determined (e.g.
     * before initialization has completed).
     */
    getViewportScrollPosition?(): ViewportScrollPosition | null;

    /**
     * Place the editor's sync point at the given anchor offset plus intra-anchor fraction. The
     * editor resolves the offset in its own layout and clamps to its own scroll bounds.
     * <p>
     * The anchor + fraction denote a fractional character offset (begin + fraction*(end-begin)) at
     * the sync point. Interpolating in character space rather than pixels keeps the sync stable
     * when the two editors wrap the same text to different heights - each side converts that offset
     * to a pixel position with its own layout. {@code end} defaults to {@code begin} if omitted.
     */
    scrollToViewportPosition?(pos: ViewportScrollTarget): void;

    /**
     * Whether the viewport is where {@link scrollToViewportPosition} put it, or is still moving there,
     * so that the scroll events it causes are not mirrored back. False once anything else has moved
     * it. Editors without it are judged by their scroll position after the call.
     */
    isApplyingViewportSync?(): boolean;

    /**
     * Add this editor to the scroll-sync {@code aHub} under {@code aId} (a host-page markup id chosen
     * by the backend, which drives linking). The editor registers itself - rather than the hub or
     * the factory reaching in - because it owns its layout and so knows which of the elements it owns
     * actually scrolls; it passes that element to {@link ViewportSyncPeer.register} as the scope.
     * The editor should call this once its viewport is built (so the scroll container exists), and
     * re-run it if the container is rebuilt. Implementations remember {@code aHub}/{@code aId} so
     * {@link disconnectViewportSync} can undo it.
     */
    connectViewportSync?(aHub: ViewportSyncPeer, aId: string): void;

    /** Remove this editor from the hub it was connected to via {@link connectViewportSync}. */
    disconnectViewportSync?(): void;

    /**
     * Report the document's text units and keyed sections. Returns null before initialization has
     * completed.
     */
    getDiffSource?(): DiffSource | null;

    /**
     * Use the given regions for by-key scroll sync instead of the ones derived from the document
     * structure. While they are set, they are aligned with the other side's regions exactly as the
     * document's sections would be, including regions only one side has. Null restores the
     * document structure.
     */
    setExternalSyncRegions?(regions: ExternalSyncRegion[] | null): void;

    /**
     * Choose how the regions given to {@link setExternalSyncRegions} with a kind are marked. Null
     * returns to what the editor does by default.
     */
    setDiffDisplay?(display: DiffDisplay | null): void;

    /**
     * Highlight the given stretches of text, in ascending order and not overlapping, replacing those
     * given before. The highlight is for display only: it does not change the document or its
     * annotations. Null removes it.
     */
    setDiffHighlights?(spans: DiffSpan[] | null): void;

    /**
     * Measure the given offsets (in ascending order) as scroll positions in the viewport.
     */
    measureOffsets?(offsets: number[]): number[];

    /**
     * Report where the viewport is. Returns null before initialization has completed.
     */
    getViewportGeometry?(): ViewportGeometry | null;

    destroy(): void;
}
