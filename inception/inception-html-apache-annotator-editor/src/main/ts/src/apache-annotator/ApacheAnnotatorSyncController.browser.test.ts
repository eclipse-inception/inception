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

// Runs in a real Chromium (see vitest.config.js): the panes below are laid out by the browser, so
// section heights follow from the text wrapping at each pane's width instead of being stubbed.

import { describe, it, expect, afterEach } from 'vitest';
import {
    buildDocumentStructure,
    calculateStartOffset,
    measureOffsetTops,
    type DocumentStructureStrategy,
} from '@inception-project/inception-js-api';

import type { ViewportScrollTarget } from '@inception-project/inception-js-api';

import {
    ApacheAnnotatorSyncController,
    DEFAULT_SEGMENT_BAND,
} from './ApacheAnnotatorSyncController';
import { endMarginLostWhenEmptied } from './SectionMaterialization';
// The hub lives in the external editor package; this test drives it with two real panes
import { ViewportSyncHub } from '../../../../../../inception-external-editor/src/main/ts/src/ViewportSyncHub';

const PANE_HEIGHT = 400;

const PARAGRAPH =
    'Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ' +
    'ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ' +
    'ullamco laboris nisi ut aliquip ex ea commodo consequat.';

const strategy: DocumentStructureStrategy = {
    sectionSelector: 'section',
    preprocess: () => {},
    extractTitle: (s) => (s as HTMLElement).dataset.title,
    extractKey: (s) => (s as HTMLElement).dataset.key,
    scrollTarget: (s) => s,
};

interface Pane {
    container: HTMLElement;
    controller: ApacheAnnotatorSyncController;
    section: (key: string) => HTMLElement;
}

const panes: Pane[] = [];

afterEach(() => {
    while (panes.length) panes.pop()!.container.remove();
});

function paragraph(): HTMLParagraphElement {
    const p = document.createElement('p');
    p.textContent = PARAGRAPH;
    p.style.margin = '0 0 1em';
    return p;
}

/** A keyed section with a heading and the given number of paragraphs. */
function keyedSection(key: string, paragraphs: number): HTMLElement {
    const section = document.createElement('section');
    section.dataset.key = key;
    section.dataset.title = `Chapter ${key}`;
    const heading = document.createElement('h2');
    heading.textContent = `Chapter ${key}`;
    heading.style.margin = '0';
    section.appendChild(heading);
    for (let i = 0; i < paragraphs; i++) section.appendChild(paragraph());
    return section;
}

/**
 * A scroll pane of the given width whose document is filled by {@code fill}.
 */
function build(width: number, fill: (root: HTMLElement) => void): Pane {
    const container = document.createElement('div');
    // position: relative makes the container the sections' offsetParent, so a section's offsetTop
    // is its position in the scrolled content. Without scroll anchoring the browser does not
    // adjust scrollTop to hide layout shifts (Safari has none), so the tests see them.
    container.style.cssText = `position: relative; overflow: auto; overflow-anchor: none; width: ${width}px; height: ${PANE_HEIGHT}px; font: 16px/1.5 serif;`;

    const root = document.createElement('div');
    const title = document.createElement('h1');
    title.textContent = 'Title';
    root.appendChild(title);
    fill(root);
    container.appendChild(root);
    document.body.appendChild(container);

    const toc = buildDocumentStructure(root, strategy);
    const controller = new ApacheAnnotatorSyncController(root, () => container);
    // The tests read where a sync puts the viewport right away
    controller.glide = false;
    controller.setDocumentStructure({
        sectionSelector: () => strategy.sectionSelector,
        extractKey: (s) => strategy.extractKey(s),
        tocRoot: () => toc,
    });

    const p: Pane = {
        container,
        controller,
        section: (key) => root.querySelector(`section[data-key="${key}"]`) as HTMLElement,
    };
    panes.push(p);
    return p;
}

/** A pane showing a title followed by one keyed section per chapter number. */
function pane(width: number, chapters: [number, number][]): Pane {
    return build(width, (root) => {
        for (const [n, paragraphs] of chapters) {
            root.appendChild(keyedSection(`ch${n}`, paragraphs));
        }
    });
}

/**
 * A section's extent in the scrolled content: from its top to the next section's top. That is how
 * the controller delimits a region, and unlike offsetHeight it includes the bottom margin of the
 * section's last paragraph, which collapses through the section's border.
 */
function extent(p: Pane, key: string): { top: number; height: number } {
    const section = p.section(key);
    const next = section.nextElementSibling as HTMLElement;
    return { top: section.offsetTop, height: next.offsetTop - section.offsetTop };
}

/** Where the pane's sync point is in its scrolled content. */
function syncPoint(p: Pane): number {
    return p.container.scrollTop + p.controller.syncPointOffset(p.container);
}

/** Scroll the sender so its sync point is the given fraction into a section, then sync. */
function syncFrom(sender: Pane, receiver: Pane, key: string, fraction: number) {
    const { top, height } = extent(sender, key);
    sender.container.scrollTop = sender.controller.scrollTopForSyncPoint(
        sender.container,
        top + fraction * height
    );

    const pos = sender.controller.getViewportScrollPosition();
    expect(pos?.sectionKey).toBe(key);
    receiver.controller.reset();
    receiver.controller.scrollToViewportPosition(pos!);
}

/**
 * Expects the pane's sync point to lie at the given fraction of the section. The tolerance is in
 * pixels, not fraction units, so it does not grow with the section. It is two pixels because
 * scrollTop is whole pixels and on the start ramp (see syncPointFraction) the sync point moves about
 * twice as fast as scrollTop, so one pixel of rounding shows as two at the sync point.
 */
function expectSyncPointAt(p: Pane, key: string, fraction: number) {
    const { top, height } = extent(p, key);
    expect(Math.abs(syncPoint(p) - (top + fraction * height))).toBeLessThanOrEqual(2);
}

const CHAPTERS: [number, number][] = [
    [1, 4],
    [2, 6],
    [3, 3],
    [4, 6],
    [5, 8],
];

describe('ApacheAnnotatorSyncController in a real browser', () => {
    it('lays out the panes for real', () => {
        const wide = pane(700, CHAPTERS);
        const narrow = pane(300, CHAPTERS);

        // Guards the premise of the tests below: without real layout both would be 0
        expect(wide.container.scrollHeight).toBeGreaterThan(PANE_HEIGHT);
        expect(narrow.section('ch2').offsetHeight).toBeGreaterThan(
            wide.section('ch2').offsetHeight
        );
    });

    it('keeps the sync point at the same place in a section across panes of different widths', () => {
        const wide = pane(700, CHAPTERS);
        const narrow = pane(300, CHAPTERS);

        for (const [key, fraction] of [
            ['ch1', 0.5],
            ['ch2', 0.25],
            ['ch3', 0.75],
            ['ch4', 0.1],
        ] as [string, number][]) {
            syncFrom(wide, narrow, key, fraction);
            expectSyncPointAt(narrow, key, fraction);

            syncFrom(narrow, wide, key, fraction);
            expectSyncPointAt(wide, key, fraction);
        }
    });

    it('puts the sync point half a viewport down in the middle of the document', () => {
        const p = pane(500, CHAPTERS);
        const max = p.container.scrollHeight - p.container.clientHeight;
        p.container.scrollTop = Math.round(max / 2);

        // Away from both ends the sync point sits at the middle of the viewport, measured in layout
        expect(p.container.scrollTop).toBeGreaterThan(PANE_HEIGHT);
        expect(p.container.scrollTop).toBeLessThan(max - PANE_HEIGHT);
        expect(
            Math.abs(p.controller.syncPointOffset(p.container) - PANE_HEIGHT / 2)
        ).toBeLessThanOrEqual(1);
    });

    it('creeps through the end of the section before while the sender is in a section the receiver lacks', () => {
        const source = pane(500, CHAPTERS);
        const gap = pane(
            500,
            CHAPTERS.filter(([n]) => n !== 3)
        );

        const band = DEFAULT_SEGMENT_BAND * gap.container.clientHeight;
        const ch4 = gap.section('ch4').offsetTop;
        let previous = -Infinity;
        for (const fraction of [0, 0.5, 0.99]) {
            syncFrom(source, gap, 'ch3', fraction);
            // Within the band at the end of ch2, moving forward. Within a pixel: the browser may
            // snap scrollTop to device pixels.
            expect(syncPoint(gap)).toBeGreaterThanOrEqual(ch4 - band - 1);
            expect(syncPoint(gap)).toBeLessThanOrEqual(ch4 + 1);
            expect(syncPoint(gap)).toBeGreaterThan(previous);
            previous = syncPoint(gap);
        }
    });

    it('maps back to where it came from when the other pane takes the lead', () => {
        // The screenshot case: one pane scrolls in a section the other lacks, then the other pane
        // is scrolled, and the first must not jump
        const source = pane(500, CHAPTERS);
        const gap = pane(
            500,
            CHAPTERS.filter(([n]) => n !== 3)
        );

        for (const [key, fraction] of [
            ['ch2', 0.5],
            ['ch3', 0.2],
            ['ch3', 0.8],
        ] as [string, number][]) {
            syncFrom(source, gap, key, fraction);
            const before = syncPoint(source);

            source.controller.reset();
            source.controller.scrollToViewportPosition(gap.controller.getViewportScrollPosition()!);
            // A few pixels: scrollTop is whole pixels on both sides
            expect(Math.abs(syncPoint(source) - before)).toBeLessThanOrEqual(3);
        }
    });
});

/** The deepest paragraph or heading whose box straddles the seam, or null. */
function deepestTextBlockAt(p: Pane, seamY: number): HTMLElement | null {
    let best: HTMLElement | null = null;
    let bestDepth = -1;
    p.container.querySelectorAll<HTMLElement>('p, h1, h2').forEach((el) => {
        const r = el.getBoundingClientRect();
        if (r.top > seamY || r.bottom <= seamY) return;
        let depth = 0;
        for (let n: Element | null = el; n; n = n.parentElement) depth++;
        if (depth > bestDepth) {
            best = el;
            bestDepth = depth;
        }
    });
    return best;
}

/** Every section's own box, as the seclusion observer decides it: far outside the viewport. */
function setSeclusion(p: Pane, secluded: boolean) {
    const viewport = p.container.getBoundingClientRect();
    const sections = Array.from(p.container.querySelectorAll<HTMLElement>('section'));
    const far = sections.map((s) => {
        const r = s.getBoundingClientRect();
        return r.bottom < viewport.top - 1000 || r.top > viewport.bottom + 1000;
    });
    sections.forEach((s, i) => s.classList.toggle('iaa-secluded', secluded && far[i]));
}

/**
 * What the visualizer's optimizeLayout does before secluding: pin each section's height
 * (materializeWidthAndHeight), so hiding a section does not reflow the document around it, and let
 * the sync record where everything is.
 */
function materialize(p: Pane) {
    // Measure everything first, then write, as the visualizer does
    const sections = Array.from(p.container.querySelectorAll<HTMLElement>('section'));
    const heights = sections.map(
        (s) => s.getBoundingClientRect().height + endMarginLostWhenEmptied(s)
    );
    sections.forEach((s, i) => {
        s.style.boxSizing = 'border-box';
        s.style.minHeight = `${heights[i]}px`;
    });
    p.controller.recordLayout();
}

/**
 * The seclusion rules of ApacheAnnotatorEditor.scss, copied here (the stylesheet needs the build to
 * compile).
 */
const SECLUSION_CSS = `
    .iaa-secluded { visibility: hidden !important; }
    .iaa-secluded .iaa-secluded { display: none !important; }
`;

/**
 * A pane where "part" holds the nested chapters "a1" and "a2" followed by more text in "part"
 * itself, and "b" follows "part". "b" is tall enough that the viewport can sit well past "part",
 * which then hides "a1" and "a2".
 */
function nestedPane(bMarginTop = '0'): Pane {
    return build(500, (root) => {
        const part = keyedSection('part', 1);
        part.appendChild(keyedSection('a1', 30));
        part.appendChild(keyedSection('a2', 10));
        for (let i = 0; i < 20; i++) part.appendChild(paragraph());
        root.appendChild(part);
        const b = keyedSection('b', 40);
        b.style.marginTop = bMarginTop;
        root.appendChild(b);
    });
}

describe('ApacheAnnotatorSyncController regressions', () => {
    it('moves nothing on screen when sections are secluded', () => {
        // Hiding a nested section moves the text after it in the section around it, but that
        // section is then secluded too, so far off screen, and its pinned height keeps the rest of
        // the document where it was
        const p = nestedPane();
        const style = document.createElement('style');
        style.textContent = SECLUSION_CSS;
        document.head.appendChild(style);
        materialize(p);

        const paragraphs = Array.from(p.container.querySelectorAll('p'));
        const max = p.container.scrollHeight - p.container.clientHeight;
        const moved: string[] = [];
        for (let s = 0; s <= max; s += 20) {
            p.container.scrollTop = s;
            setSeclusion(p, false);
            const viewport = p.container.getBoundingClientRect();
            const onScreen = paragraphs.filter((el) => {
                const r = el.getBoundingClientRect();
                return r.bottom > viewport.top && r.top < viewport.bottom;
            });
            const plain = onScreen.map((el) => el.getBoundingClientRect().top);
            setSeclusion(p, true);
            onScreen.forEach((el, i) => {
                const top = el.getBoundingClientRect().top;
                if (Math.abs(top - plain[i]) > 1) {
                    moved.push(`scrollTop ${s}: ${plain[i].toFixed(1)} -> ${top.toFixed(1)}`);
                }
            });
        }
        setSeclusion(p, false);
        style.remove();

        expect(moved).toEqual([]);
    });

    it('keeps what follows a secluded section in place whatever margin it has', () => {
        // The last paragraph's bottom margin collapses out of "part"; once "part" is secluded and
        // its nested sections are hidden, it would stay inside unless the pinned height allows for
        // it. How much of it is lost depends on the margin of what follows.
        const moved: string[] = [];
        for (const marginTop of ['0', '10px', '30px']) {
            const p = nestedPane(marginTop);
            const style = document.createElement('style');
            style.textContent = SECLUSION_CSS;
            document.head.appendChild(style);
            materialize(p);

            const b = p.section('b');
            const max = p.container.scrollHeight - p.container.clientHeight;
            for (let s = 0; s <= max; s += 200) {
                p.container.scrollTop = s;
                setSeclusion(p, false);
                const plain = [b.offsetTop, p.container.scrollHeight];
                setSeclusion(p, true);
                const secluded = [b.offsetTop, p.container.scrollHeight];
                if (plain.some((v, i) => Math.abs(v - secluded[i]) > 1)) {
                    moved.push(`margin ${marginTop}, scrollTop ${s}: ${plain} -> ${secluded}`);
                }
            }
            setSeclusion(p, false);
            style.remove();
        }

        expect(moved).toEqual([]);
    });

    it('reports the paragraph that straddles the sync point, not the section around it', () => {
        const p = pane(500, CHAPTERS);
        const max = p.container.scrollHeight - p.container.clientHeight;
        const wrong: string[] = [];

        for (let s = 0; s <= max; s += 2) {
            p.container.scrollTop = s;
            const seamY =
                p.container.getBoundingClientRect().top + p.controller.syncPointOffset(p.container);
            const block = deepestTextBlockAt(p, seamY);
            const pos = p.controller.getViewportScrollPosition();
            if (!block || !pos) continue;

            const r = block.getBoundingClientRect();
            const expected = (seamY - r.top) / r.height;
            if (Math.abs(pos.fraction - expected) > 0.02) {
                wrong.push(
                    `scrollTop ${s}: ${block.tagName} expected ${expected.toFixed(2)}, got ${pos.fraction.toFixed(2)}`
                );
            }
        }

        expect(wrong).toEqual([]);
    });

    it('scrolls to a nested region the same whether or not that region is secluded', () => {
        const sender = nestedPane();
        const receiver = nestedPane();
        const style = document.createElement('style');
        style.textContent = SECLUSION_CSS;
        document.head.appendChild(style);
        materialize(sender);
        materialize(receiver);

        // a1 is hidden itself; a2 is hidden and comes after the hidden a1. A region runs up to the
        // next region's start.
        const diffs: string[] = [];
        for (const [key, next] of [
            ['a1', 'a2'],
            ['a2', 'b'],
        ]) {
            // The sender's sync point sits halfway through the region
            const top = sender.section(key).offsetTop;
            const target = top + (sender.section(next).offsetTop - top) / 2;
            sender.container.scrollTop = sender.controller.scrollTopForSyncPoint(
                sender.container,
                target
            );
            const pos = sender.controller.getViewportScrollPosition();
            expect(pos?.sectionKey).toBe(key);

            const max = receiver.container.scrollHeight - receiver.container.clientHeight;
            for (let s = 0; s <= max; s += 20) {
                const landed = (secluded: boolean) => {
                    receiver.container.scrollTop = s;
                    setSeclusion(receiver, secluded);
                    receiver.controller.reset();
                    receiver.controller.scrollToViewportPosition(pos!);
                    return receiver.container.scrollTop;
                };
                const plain = landed(false);
                const secluded = landed(true);
                if (Math.abs(plain - secluded) > 1) {
                    diffs.push(`${key} from scrollTop ${s}: plain ${plain}, secluded ${secluded}`);
                }
            }
        }
        setSeclusion(receiver, false);
        style.remove();

        expect(diffs).toEqual([]);
    });

    it('reports the same position from a pane whose sections around it are secluded', () => {
        // The sender's own report depends on where its regions start, a2 among them, which is
        // hidden while the sender is in b
        const p = nestedPane();
        const style = document.createElement('style');
        style.textContent = SECLUSION_CSS;
        document.head.appendChild(style);
        materialize(p);

        const max = p.container.scrollHeight - p.container.clientHeight;
        const diffs: string[] = [];
        for (let s = 0; s <= max; s += 20) {
            p.container.scrollTop = s;
            setSeclusion(p, false);
            const plain = p.controller.getViewportScrollPosition();
            setSeclusion(p, true);
            const secluded = p.controller.getViewportScrollPosition();
            // Recorded and live tops are taken at different scroll positions, so allow rounding
            const plainSections = plain?.sections ?? [];
            const secludedSections = secluded?.sections ?? [];
            const same =
                plain?.sectionKey === secluded?.sectionKey &&
                Math.abs((plain?.sectionFraction ?? 0) - (secluded?.sectionFraction ?? 0)) <
                    0.001 &&
                plainSections.length === secludedSections.length &&
                plainSections.every(
                    (section, i) =>
                        section.key === secludedSections[i].key &&
                        Math.abs(section.top - secludedSections[i].top) < 0.0001
                );
            if (!same) {
                diffs.push(
                    `scrollTop ${s}: ${plain?.sectionKey}/${plain?.sectionFraction?.toFixed(3)} vs ` +
                        `${secluded?.sectionKey}/${secluded?.sectionFraction?.toFixed(3)}`
                );
            }
        }
        setSeclusion(p, false);
        style.remove();

        expect(diffs).toEqual([]);
    });
    it('measures offsets in secluded sections where they are laid out in full', () => {
        const p = nestedPane();
        const style = document.createElement('style');
        style.textContent = SECLUSION_CSS;
        document.head.appendChild(style);
        materialize(p);

        // The viewport at the end, far past "part", which hides "a1" and "a2"
        const root = p.container.firstElementChild!;
        const part = p.section('part');
        const offsets = [
            calculateStartOffset(root, p.section('a2')),
            // Text in "part" itself after the hidden chapters, which moves up when they are hidden
            calculateStartOffset(root, part.lastElementChild!),
            calculateStartOffset(root, p.section('b')),
        ];
        p.container.scrollTop = p.container.scrollHeight;
        const scrollTop = p.container.scrollTop;

        const plain = p.controller.measureOffsets(offsets);
        setSeclusion(p, true);
        expect(part.classList.contains('iaa-secluded')).toBe(true);
        // Measure again, instead of taking what was measured before the seclusion
        p.controller.layoutChanged();
        const secluded = p.controller.measureOffsets(offsets);

        // The seclusion and the scroll position are as they were
        expect(part.classList.contains('iaa-secluded')).toBe(true);
        expect(p.container.scrollTop).toBe(scrollTop);
        setSeclusion(p, false);
        style.remove();

        expect(plain[0]).toBeLessThan(plain[1]);
        secluded.forEach((top, i) => expect(Math.abs(top - plain[i])).toBeLessThanOrEqual(1));
    });

    it('lays out the document for measuring once per layout, for the regions and the strip alike', () => {
        const p = nestedPane();
        const style = document.createElement('style');
        style.textContent = SECLUSION_CSS;
        document.head.appendChild(style);
        materialize(p);
        p.container.scrollTop = p.container.scrollHeight;
        setSeclusion(p, true);

        const root = p.container.firstElementChild!;
        const starts = ['a1', 'a2', 'b'].map((key) => calculateStartOffset(root, p.section(key)));
        p.controller.setExternalSyncRegions(
            starts.map((start, i) => ({ key: `r${i}`, start, kind: 'unchanged' }))
        );

        // Lifting the seclusion takes the class off the secluded sections and puts it back
        let lifts = 0;
        const observer = new MutationObserver((records) => (lifts += records.length));
        const observe = () => observer.observe(root, { attributeFilter: ['class'], subtree: true });
        const measure = (offsets: number[]) => {
            lifts = 0;
            observe();
            const tops = p.controller.measureOffsets(offsets);
            lifts += observer.takeRecords().length;
            observer.disconnect();
            return { tops, lifts };
        };

        // The strip asks for one start first: the regions are measured along with it
        const first = measure([starts[1]]);
        expect(first.lifts).toBeGreaterThan(0);
        const regions = measure(starts);
        expect(regions.lifts).toBe(0);
        expect(regions.tops[1]).toBe(first.tops[0]);

        // What was measured before is measured again once the layout has changed
        p.controller.layoutChanged();
        const again = measure(starts);
        expect(again.lifts).toBeGreaterThan(0);
        expect(again.tops).toEqual(regions.tops);

        setSeclusion(p, false);
        style.remove();
    });

    it('places offsets after the last rendered text at the end and never measures one higher than the one before', () => {
        const p = build(500, (root) => {
            for (let i = 0; i < 6; i++) root.appendChild(paragraph());
            // Text only an overlay holds, after the last paragraph
            const marks = document.createElement('div');
            marks.className = 'iaa-diff-marks';
            marks.textContent = 'marks';
            root.appendChild(marks);
        });
        const root = p.container.firstElementChild!;
        const paragraphs = root.querySelectorAll('p');
        const first = calculateStartOffset(root, paragraphs[0]);
        const last = calculateStartOffset(root, paragraphs[paragraphs.length - 1]);
        const overlay = root.textContent!.lastIndexOf('marks');

        const [firstTop, lastTop, overlayTop, earlierTop] = p.controller.measureOffsets([
            first,
            last,
            overlay,
            first,
        ]);
        // The first paragraph comes after the title
        expect(firstTop).toBeGreaterThan(0);
        expect(lastTop).toBeGreaterThan(firstTop);
        expect(overlayTop).toBe(p.container.scrollHeight);
        expect(earlierTop).toBe(overlayTop);

        // The first region starts at the top of the document, the others where their text starts
        p.controller.setExternalSyncRegions([
            { key: 'r0', start: first, kind: 'unchanged' },
            { key: 'r1', start: last, kind: 'unchanged' },
            { key: 'r2', start: overlay, kind: 'unchanged' },
        ]);
        expect(p.controller.externalBoundaries()!.map((boundary) => boundary.top)).toEqual([
            0,
            lastTop,
            p.container.scrollHeight,
        ]);
    });

    it('reads the text of secluded sections for the diff like the rest', () => {
        const p = nestedPane();
        const style = document.createElement('style');
        style.textContent = SECLUSION_CSS;
        document.head.appendChild(style);
        materialize(p);
        p.container.scrollTop = p.container.scrollHeight;

        const plain = p.controller.getDiffSource();
        // "a1" is secluded inside the secluded "part", so it is not displayed at all
        setSeclusion(p, true);
        expect(getComputedStyle(p.section('a1')).display).toBe('none');
        const secluded = p.controller.getDiffSource();

        expect(p.section('a1').classList.contains('iaa-secluded')).toBe(true);
        setSeclusion(p, false);
        style.remove();

        expect(plain.units.length).toBeGreaterThan(40);
        expect(secluded).toEqual(plain);
    });
});

describe('measureOffsetTops', () => {
    /**
     * A pane holding the given HTML, and where the first character of an element matching a
     * selector is drawn: below the element's top by the half-leading of its line.
     */
    function measured(html: string) {
        const p = build(500, (root) => root.insertAdjacentHTML('beforeend', html));
        const root = p.container.firstElementChild!;
        const top = (selector: string) => {
            const text = root.querySelector(selector)!.firstChild!;
            const range = document.createRange();
            range.setStart(text, 0);
            range.setEnd(text, String.fromCodePoint(text.nodeValue!.codePointAt(0)!).length);
            return range.getBoundingClientRect().top;
        };
        return { root, top };
    }

    it('measures at the first rendered character at or after an offset', () => {
        const { root, top } = measured('<p id="a">one</p>\n\n<p id="b">two</p>');
        const offset = (text: string) => root.textContent!.indexOf(text);
        const [a, gap, b] = measureOffsetTops(root, [offset('one'), offset('\n\n'), offset('two')]);
        expect(Math.abs(a! - top('#a'))).toBeLessThanOrEqual(1);
        // The whitespace between the blocks has no box: the next character is measured instead
        expect(gap).toBe(b);
        expect(Math.abs(b! - top('#b'))).toBeLessThanOrEqual(1);
    });

    it('skips text that is ignored or not rendered, and gives null after the last rendered text', () => {
        const { root, top } = measured(
            '<p id="a">one</p><div class="overlay">x</div><p id="b">two</p><div class="overlay">y</div>'
        );
        const text = root.textContent!;
        const tops = measureOffsetTops(root, [text.indexOf('x'), text.indexOf('y')], '.overlay');
        expect(Math.abs(tops[0]! - top('#b'))).toBeLessThanOrEqual(1);
        expect(tops[1]).toBeNull();
    });

    it('measures text starting with a character outside the basic plane', () => {
        const { root, top } = measured('<p id="a">\u{1F600} smile</p><p id="b">\u{1F600}</p>');
        const text = root.textContent!;
        const tops = measureOffsetTops(root, [
            text.indexOf('\u{1F600}'),
            text.lastIndexOf('\u{1F600}'),
        ]);
        expect(Math.abs(tops[0]! - top('#a'))).toBeLessThanOrEqual(1);
        expect(Math.abs(tops[1]! - top('#b'))).toBeLessThanOrEqual(1);
    });
});

const sleep = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));

describe('ViewportSyncHub with two panes', () => {
    it('keeps a genuine scroll that starts within the echo window after a sync', async () => {
        const a = pane(500, CHAPTERS);
        const b = pane(500, CHAPTERS);
        const hub = new ViewportSyncHub();
        // Counts how often the hub moves each pane, to catch echoes bouncing between them
        const moves = { a: 0, b: 0 };
        const adapt = (p: Pane, id: 'a' | 'b') =>
            ({
                getViewportScrollPosition: () => p.controller.getViewportScrollPosition(),
                scrollToViewportPosition: (t: ViewportScrollTarget) => {
                    moves[id]++;
                    p.controller.scrollToViewportPosition(t);
                },
            }) as unknown as Parameters<ViewportSyncHub['register']>[1];
        hub.register('a', adapt(a, 'a'), a.container);
        hub.register('b', adapt(b, 'b'), b.container);
        hub.link('a', 'b');

        // The user scrolls a; b follows and its echo is not passed back
        a.container.scrollTop = 300;
        await sleep(100);

        // The user then scrolls b right after a's move, so it must not be mistaken for the echo
        b.container.scrollTop = 900;
        await sleep(600);

        hub.unregister('a');
        hub.unregister('b');

        // Same content and width, so the panes should line up at the same scroll position
        expect(Math.abs(a.container.scrollTop - b.container.scrollTop)).toBeLessThanOrEqual(2);
        // One move for a's scroll, one for b's, and no echo of either
        expect(moves.a + moves.b).toBeLessThanOrEqual(2);
    });
});

describe('A scroll as the user would', () => {
    it('brings the sync points of both linked panes to the start of the same section', async () => {
        // Different widths, so that the sections start at different heights in the two panes
        const a = pane(300, CHAPTERS);
        const b = pane(700, CHAPTERS);
        const hub = new ViewportSyncHub();
        const adapt = (p: Pane) =>
            ({
                getViewportScrollPosition: () => p.controller.getViewportScrollPosition(),
                scrollToViewportPosition: (t: ViewportScrollTarget) =>
                    p.controller.scrollToViewportPosition(t),
                isApplyingViewportSync: () => p.controller.isApplyingViewportSync(),
            }) as unknown as Parameters<ViewportSyncHub['register']>[1];
        hub.register('a', adapt(a), a.container);
        hub.register('b', adapt(b), b.container);
        hub.link('a', 'b');

        try {
            const root = a.container.firstElementChild!;
            const begin = calculateStartOffset(root, a.section('ch4'));
            a.controller.scrollToViewportPosition({ begin, fraction: 0, userScroll: true });

            // a scrolls there, and b follows. Whether a animates is up to the browser: headless
            // Chromium on the Windows CI runners jumps at once despite behavior 'smooth'.
            await expect
                .poll(() => Math.abs(syncPoint(a) - extent(a, 'ch4').top), { timeout: 3000 })
                .toBeLessThanOrEqual(2);
            await expect
                .poll(() => Math.abs(syncPoint(b) - extent(b, 'ch4').top), { timeout: 3000 })
                .toBeLessThanOrEqual(2);
        } finally {
            hub.unregister('a');
            hub.unregister('b');
        }
    });
});
