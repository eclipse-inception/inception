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
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render } from '@testing-library/svelte';
import { flushSync } from 'svelte';
import type {
    DiffSource,
    ViewportGeometry,
    ViewportScrollTarget,
} from '@inception-project/inception-js-api';
import DiffAlignmentStrip from './DiffAlignmentStrip.svelte';

const MARKS = [{ kind: 'changed', className: 'changed' }] as any;

/** An editor recording what the strip gives it, laying its blocks out one pixel per character. */
class FakeEditor {
    regions: unknown[] | null | undefined = undefined;
    display: unknown = undefined;
    highlights: unknown = undefined;
    regionCalls = 0;
    measured: number[][] = [];
    viewport: Partial<ViewportGeometry>;
    /** Whether the editor has loaded its document, so that it can give the strip its blocks. */
    ready = true;
    private readonly source: DiffSource;

    constructor(texts: string[], viewport: Partial<ViewportGeometry> = {}) {
        this.viewport = viewport;
        let offset = 0;
        const units = texts.map((text) => {
            const unit = { start: offset, end: offset + text.length, text };
            offset += text.length;
            return unit;
        });
        this.source = { units, sections: [] };
    }

    getDiffSource() {
        return this.ready ? this.source : null;
    }

    setExternalSyncRegions(regions: unknown[] | null) {
        this.regionCalls++;
        this.regions = regions;
    }

    setDiffDisplay(display: unknown) {
        this.display = display;
    }

    setDiffHighlights(spans: unknown) {
        this.highlights = spans;
    }

    measureOffsets(offsets: number[]) {
        this.measured.push(offsets);
        return offsets.map((offset) => offset);
    }

    /** Where the strip last asked this editor to scroll. */
    scrollTarget: ViewportScrollTarget | undefined = undefined;

    scrollToViewportPosition(target: ViewportScrollTarget) {
        this.scrollTarget = target;
    }

    getViewportGeometry(): ViewportGeometry {
        const end = this.source.units[this.source.units.length - 1]?.end ?? 0;
        return {
            scrollTop: 0,
            scrollHeight: end,
            clientHeight: 100,
            top: 0,
            layout: 'initial',
            ...this.viewport,
        };
    }
}

let frames: FrameRequestCallback[] = [];
let editors: Record<string, FakeEditor> = {};

/** Run the animation frames requested so far, as the browser would on its next repaint. */
function nextFrame() {
    const pending = frames;
    frames = [];
    pending.forEach((callback) => callback(performance.now()));
}

/**
 * Two documents of which one has a block the other lacks: Alpha at 0 on both sides, Extra from
 * 100 to 400 on one side only, Beta at 400 on that side and at 100 on the other. Each block is 100
 * pixels high but Extra, which is 300.
 */
function editorsWithExtraBlock(side: 'left' | 'right') {
    const block = (text: string, height = 100) => text.padEnd(height, ' ');
    const alpha = block('Alpha one is here. ');
    const beta = block('Beta two is here. ');
    const withExtra = new FakeEditor([alpha, block('Extra text only on one side. ', 300), beta]);
    const without = new FakeEditor([alpha, beta]);
    editors.left = side === 'left' ? withExtra : without;
    editors.right = side === 'left' ? without : withExtra;
}

/** Click the band whose left end starts at {@code leftTop} in the strip. */
function clickBand(strip: HTMLElement, leftTop: number) {
    const band = Array.from(strip.querySelectorAll('path.i7n-diff-band')).find(
        (path) => path.getAttribute('d')!.split(' ')[2] === String(leftTop)
    );
    expect(band).toBeDefined();
    band!.dispatchEvent(new MouseEvent('click', { bubbles: true }));
}

function mountStrip() {
    return render(DiffAlignmentStrip, {
        props: {
            leftEditorId: 'left',
            rightEditorId: 'right',
            similarityMeasure: 'word-sequence',
            similarityThreshold: 0.4,
            anchorsEnabled: true,
            anchorThreshold: 0.2,
            marks: MARKS,
        },
    });
}

describe('DiffAlignmentStrip', () => {
    beforeEach(() => {
        frames = [];
        editors = {};
        vi.stubGlobal('requestAnimationFrame', (callback: FrameRequestCallback) => {
            frames.push(callback);
            return frames.length;
        });
        vi.stubGlobal('cancelAnimationFrame', () => {});
        (window as any).ExternalEditor = {
            viewportSync: { getEditor: (id: string) => editors[id] },
        };
        vi.spyOn(console, 'debug').mockImplementation(() => {});
    });

    afterEach(() => {
        cleanup();
        vi.unstubAllGlobals();
        vi.restoreAllMocks();
        delete (window as any).ExternalEditor;
    });

    it('aligns once and gives both editors their regions', () => {
        editors.left = new FakeEditor(['Alpha one. ', 'Beta two. ']);
        editors.right = new FakeEditor(['Alpha one. ', 'Beta two. ']);
        mountStrip();

        nextFrame();
        nextFrame();
        nextFrame();

        expect(editors.left.regionCalls).toBe(1);
        expect(editors.right.regionCalls).toBe(1);
        expect(editors.left.regions).not.toBeNull();
        expect(editors.right.regions).not.toBeNull();
        expect(editors.left.display).toEqual({ marks: MARKS, side: 'left' });
        expect(editors.right.display).toEqual({ marks: MARKS, side: 'right' });
    });

    it('aligns again when the editors are replaced', () => {
        editors.left = new FakeEditor(['Alpha one. ']);
        editors.right = new FakeEditor(['Alpha one. ']);
        mountStrip();
        nextFrame();

        const replaced = new FakeEditor(['Alpha one. ']);
        editors.left = replaced;
        nextFrame();

        expect(replaced.regionCalls).toBe(1);
        expect(replaced.regions).not.toBeNull();
    });

    it('highlights the changed words, again when the editors are replaced', () => {
        const left = ['Alpha one. ', 'The committee meets twice per year.'];
        const right = ['Alpha one. ', 'The committee meets twice a year.'];
        editors.left = new FakeEditor(left);
        editors.right = new FakeEditor(right);
        const { container } = mountStrip();
        const strip = container.querySelector('.i7n-diff-strip') as HTMLElement;
        vi.spyOn(strip, 'getBoundingClientRect').mockReturnValue(new DOMRect(0, 0, 20, 100));
        nextFrame();

        // "per" and "a" both start 26 characters into the second block, which starts at 11
        const deleted = [{ start: 37, end: 40, kind: 'deleted' }];
        const inserted = [{ start: 37, end: 38, kind: 'inserted' }];
        expect(editors.left.highlights).toEqual(deleted);
        expect(editors.right.highlights).toEqual(inserted);

        // The visible segments stay the same, but the new editor has no highlights yet
        const replaced = new FakeEditor(left);
        editors.left = replaced;
        nextFrame();

        expect(replaced.highlights).toEqual(deleted);
        expect(editors.right.highlights).toEqual(inserted);
    });

    it('draws nothing for a replaced editor until its document is loaded', () => {
        const left = ['Alpha one. ', 'The committee meets twice per year.'];
        const right = ['Alpha one. ', 'The committee meets twice a year.'];
        editors.left = new FakeEditor(left);
        editors.right = new FakeEditor(right);
        const { container } = mountStrip();
        const strip = container.querySelector('.i7n-diff-strip') as HTMLElement;
        vi.spyOn(strip, 'getBoundingClientRect').mockReturnValue(new DOMRect(0, 0, 20, 100));
        nextFrame();
        flushSync();
        expect(strip.querySelectorAll('path.i7n-diff-band').length).toBeGreaterThan(0);

        // The pane is repainted: a new editor registers before it has loaded its document
        const replaced = new FakeEditor(left);
        replaced.ready = false;
        editors.left = replaced;
        nextFrame();
        flushSync();

        expect(strip.querySelectorAll('path.i7n-diff-band')).toHaveLength(0);
        expect(editors.right.regions).toBeNull();

        replaced.ready = true;
        nextFrame();
        flushSync();

        expect(replaced.regions).not.toBeNull();
        expect(editors.right.regions).not.toBeNull();
        expect(strip.querySelectorAll('path.i7n-diff-band').length).toBeGreaterThan(0);
    });

    it('aligns the editors that replace one whose document is gone', () => {
        const left = ['Alpha one. ', 'The committee meets twice per year.'];
        const right = ['Alpha one. ', 'The committee meets twice a year.'];
        // The pane was repainted: its old editor is still registered, but its iframe is gone
        const stale = new FakeEditor(left);
        stale.getDiffSource = () => {
            throw new TypeError("Cannot read properties of null (reading 'getComputedStyle')");
        };
        editors.left = stale;
        editors.right = new FakeEditor(right);
        vi.spyOn(console, 'error').mockImplementation(() => {});
        const { container } = mountStrip();
        const strip = container.querySelector('.i7n-diff-strip') as HTMLElement;
        vi.spyOn(strip, 'getBoundingClientRect').mockReturnValue(new DOMRect(0, 0, 20, 100));
        nextFrame();
        flushSync();
        expect(strip.querySelectorAll('path.i7n-diff-band')).toHaveLength(0);

        // The new editor of the repainted pane registers in its place
        editors.left = new FakeEditor(left);
        nextFrame();
        flushSync();

        expect(editors.left.regions).toEqual(expect.any(Array));
        expect(editors.right.regions).toEqual(expect.any(Array));
        expect(strip.querySelectorAll('path.i7n-diff-band').length).toBeGreaterThan(0);
        expect(strip.getAttribute('title')).toBeNull();
    });

    it('clears the regions it set when it is unmounted', () => {
        editors.left = new FakeEditor(['Alpha one. ']);
        editors.right = new FakeEditor(['Alpha one. ']);
        const { unmount } = mountStrip();
        nextFrame();

        unmount();

        expect(editors.left.regions).toBeNull();
        expect(editors.right.regions).toBeNull();
        expect(editors.left.display).toBeNull();
        expect(editors.left.highlights).toBeNull();
    });

    it('lets go of the editors when one of them goes away', () => {
        const left = ['Alpha one. ', 'The committee meets twice per year.'];
        const right = ['Alpha one. ', 'The committee meets twice a year.'];
        editors.left = new FakeEditor(left);
        editors.right = new FakeEditor(right);
        const { container } = mountStrip();
        const strip = container.querySelector('.i7n-diff-strip') as HTMLElement;
        vi.spyOn(strip, 'getBoundingClientRect').mockReturnValue(new DOMRect(0, 0, 20, 100));
        nextFrame();
        flushSync();
        expect(strip.querySelectorAll('path.i7n-diff-band').length).toBeGreaterThan(0);

        // The left document fails to load and its editor is destroyed
        const gone = editors.left;
        const survivor = editors.right;
        delete editors.left;
        nextFrame();
        flushSync();

        expect(survivor.regions).toBeNull();
        expect(survivor.display).toBeNull();
        expect(survivor.highlights).toBeNull();
        expect(gone.regions).toBeNull();
        expect(strip.querySelectorAll('path.i7n-diff-band')).toHaveLength(0);

        const measured = gone.measured.length;
        nextFrame();
        expect(gone.measured).toHaveLength(measured);

        // A new editor takes its place
        editors.left = new FakeEditor(left);
        nextFrame();
        flushSync();

        expect(editors.left.regions).not.toBeNull();
        expect(survivor.regions).not.toBeNull();
        expect(strip.querySelectorAll('path.i7n-diff-band').length).toBeGreaterThan(0);
    });

    it('leaves the regions of the strip that replaced it alone', () => {
        editors.left = new FakeEditor(['Alpha one. ', 'Beta two. ']);
        editors.right = new FakeEditor(['Alpha one. ', 'Beta three. ']);
        const old = mountStrip();
        nextFrame();

        // A new strip takes over the editors; the old one is taken out of the page and only
        // notices on its next frame
        mountStrip();
        nextFrame();
        old.container.remove();
        nextFrame();

        expect(editors.left.regionCalls).toBe(2);
        expect(editors.right.regionCalls).toBe(2);
        expect(editors.left.regions).not.toBeNull();
        expect(editors.right.regions).not.toBeNull();
        expect(editors.left.display).not.toBeNull();
        expect(editors.right.display).not.toBeNull();
    });

    it('measures a document ending in an inserted segment at its end', () => {
        editors.left = new FakeEditor(['Alpha one. ', 'Beta two. ']);
        editors.right = new FakeEditor(['Alpha one. ', 'Beta two. ', 'Gamma three. ']);
        mountStrip();
        nextFrame();

        const leftEnd = editors.left.getViewportGeometry().scrollHeight;
        expect(editors.left.measured).toHaveLength(1);
        expect(editors.left.measured[0].every((offset) => offset !== undefined)).toBe(true);
        expect(editors.left.measured[0].at(-1)).toBe(leftEnd);
        expect(editors.right.measured[0].every((offset) => offset !== undefined)).toBe(true);
    });

    it('measures a document ending in a deleted segment at its end', () => {
        editors.left = new FakeEditor(['Alpha one. ', 'Beta two. ', 'Gamma three. ']);
        editors.right = new FakeEditor(['Alpha one. ', 'Beta two. ']);
        mountStrip();
        nextFrame();

        const rightEnd = editors.right.getViewportGeometry().scrollHeight;
        expect(editors.right.measured).toHaveLength(1);
        expect(editors.right.measured[0].every((offset) => offset !== undefined)).toBe(true);
        expect(editors.right.measured[0].at(-1)).toBe(rightEnd);
        expect(editors.left.measured[0].every((offset) => offset !== undefined)).toBe(true);
    });

    it('measures again when the layout changes without changing the editor size', () => {
        editors.left = new FakeEditor(['Alpha one. ', 'Beta two. ']);
        editors.right = new FakeEditor(['Alpha one. ', 'Beta two. ']);
        mountStrip();
        nextFrame();

        // Annotations rendering move the text inside a section that keeps its height
        editors.left.viewport = { layout: 'moved' };
        nextFrame();

        expect(editors.left.measured).toHaveLength(2);
        expect(editors.right.measured).toHaveLength(1);

        nextFrame();

        expect(editors.left.measured).toHaveLength(2);
    });

    it('draws bands only where both editor viewports show the strip', () => {
        // Ten blocks of 100 pixels each, every other one changed, so that each is a segment. The
        // viewports start 40 pixels below the strip top, below the card headers, and end 60 pixels
        // above its bottom, above the action bars.
        const block = (i: number, word: string) =>
            `Block ${i} ${i % 2 ? word : 'same'} words here. `.padEnd(100, '.');
        const viewport = { top: 40, clientHeight: 500, scrollTop: 220 };
        editors.left = new FakeEditor(
            Array.from({ length: 10 }, (_, i) => block(i, 'left')),
            viewport
        );
        editors.right = new FakeEditor(
            Array.from({ length: 10 }, (_, i) => block(i, 'right')),
            viewport
        );
        const { container } = mountStrip();
        const strip = container.querySelector('.i7n-diff-strip') as HTMLElement;
        vi.spyOn(strip, 'getBoundingClientRect').mockReturnValue(new DOMRect(0, 0, 20, 600));

        nextFrame();
        flushSync();

        const svg = strip.querySelector('svg') as SVGElement;
        expect(svg.style.getPropertyValue('clip-path')).toBe('inset(40px 0px 60px)');
        // Scrolled by 220, block i spans 100 * i - 180 to 100 * i - 80 in the strip. Blocks 0 and
        // 1 end above the viewports, blocks 8 and 9 start below them.
        const tops = Array.from(strip.querySelectorAll('path.i7n-diff-band')).map(
            (path) => path.getAttribute('d')!.split(' ')[2]
        );
        expect(tops).toEqual(['20', '120', '220', '320', '420', '520']);
    });

    it('marks the band of a changed block whose words it could not compare', () => {
        // The long blocks share their opening, so that they pair, but differ in more words after
        // it than the word diff compares
        const opening = Array.from({ length: 200 }, (_, i) => `word${i}`).join(' ');
        const left = [
            'Alpha one. ',
            'The committee meets twice per year.',
            `${opening} ${'left '.repeat(600)}`,
        ];
        const right = [
            'Alpha one. ',
            'The committee meets twice a year.',
            `${opening} ${'right '.repeat(600)}`,
        ];
        editors.left = new FakeEditor(left);
        editors.right = new FakeEditor(right);
        const { container } = mountStrip();
        const strip = container.querySelector('.i7n-diff-strip') as HTMLElement;
        vi.spyOn(strip, 'getBoundingClientRect').mockReturnValue(new DOMRect(0, 0, 20, 100));

        nextFrame();
        flushSync();

        const bands = Array.from(strip.querySelectorAll('path.i7n-diff-band'));
        expect(
            bands.map((band) => [
                band.classList.contains('i7n-diff-changed'),
                band.classList.contains('i7n-diff-uncompared'),
            ])
        ).toEqual([
            [false, false],
            [true, false],
            [true, true],
        ]);
        expect(bands.map((band) => band.querySelector('title')?.textContent)).toEqual([
            undefined,
            undefined,
            'Changed words not shown: comparing them would take too long',
        ]);
    });

    it('marks the bands of the blocks it had no time to align', () => {
        // A clock that moves on by a second with every look at it
        let now = 0;
        vi.spyOn(Date, 'now').mockImplementation(() => (now += 1_000));
        editors.left = new FakeEditor(['Alpha one. ', 'Beta two. ']);
        editors.right = new FakeEditor(['Gamma three. ', 'Delta four. ']);
        const { container } = mountStrip();
        const strip = container.querySelector('.i7n-diff-strip') as HTMLElement;
        vi.spyOn(strip, 'getBoundingClientRect').mockReturnValue(new DOMRect(0, 0, 20, 100));

        nextFrame();
        flushSync();

        const bands = Array.from(strip.querySelectorAll('path.i7n-diff-band'));
        expect(bands.length).toBeGreaterThan(0);
        for (const band of bands) {
            expect(band.classList.contains('i7n-diff-uncompared')).toBe(true);
            expect(band.querySelector('title')?.textContent).toBe(
                'Not compared: comparing this part would take too long'
            );
        }
    });

    describe('brings the sync points to a clicked band', () => {
        function mountAligned() {
            const { container } = mountStrip();
            const strip = container.querySelector('.i7n-diff-strip') as HTMLElement;
            // jsdom has no layout: the strip is 20 pixels wide, beside both 600 pixel viewports
            vi.spyOn(strip, 'getBoundingClientRect').mockReturnValue(new DOMRect(0, 0, 20, 600));
            nextFrame();
            flushSync();
            return strip;
        }

        /** Where each editor was asked to bring its sync point, as the user would scroll. */
        function syncPointOffsets() {
            const offset = (editor: FakeEditor) => {
                const target = editor.scrollTarget;
                if (!target) return undefined;
                expect(target).toEqual({ begin: target.begin, fraction: 0, userScroll: true });
                return target.begin;
            };
            return { left: offset(editors.left), right: offset(editors.right) };
        }

        it('scrolls the left editor to a block both sides have, for scroll sync to take the right along', () => {
            editorsWithExtraBlock('left');
            const strip = mountAligned();

            clickBand(strip, 400);

            expect(syncPointOffsets()).toEqual({ left: 400, right: undefined });
        });

        it('scrolls the left editor to a block only the left has', () => {
            editorsWithExtraBlock('left');
            const strip = mountAligned();

            clickBand(strip, 100);

            expect(syncPointOffsets()).toEqual({ left: 100, right: undefined });
        });

        it('scrolls the right editor to a block only the right has', () => {
            editorsWithExtraBlock('right');
            const strip = mountAligned();

            // The band of the inserted block starts where the left lacks it, between Alpha and Beta
            const inserted = Array.from(strip.querySelectorAll('path.i7n-diff-inserted'));
            expect(inserted).toHaveLength(1);
            inserted[0].dispatchEvent(new MouseEvent('click', { bubbles: true }));

            expect(syncPointOffsets()).toEqual({ left: undefined, right: 100 });
        });
    });
});
