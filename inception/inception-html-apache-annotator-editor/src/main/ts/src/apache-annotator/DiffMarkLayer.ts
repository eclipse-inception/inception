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
import { firstIndex, type DiffDisplay } from '@inception-project/inception-js-api';
import type { DiffBoundary } from './ApacheAnnotatorSyncController';

const LAYER_CLASS = 'iaa-diff-marks';

/** What is shown while no display has been chosen, see {@link DiffMarkLayer.setDisplay}. */
const DEFAULT_DISPLAY: DiffDisplay = { marks: ['lines'], side: 'left' };

/**
 * How far beyond the viewport, in viewport heights, regions are marked as well, so that scrolling
 * shows the marks in place before the next frame updates the layer.
 */
const MARGIN = 0.5;

/**
 * Marks the regions of a diff in the document, in the colour of each region's kind, in any
 * combination of: a line where a region starts, a bar along the edge facing the other editor for
 * each region that differs, and a faint tint behind each region that differs. Only the regions
 * in and around the viewport are marked, so a long document with many differences costs no more
 * than a short one; the marks are updated on the frame after a scroll or a change of size.
 * <p>
 * The layer is the last child of the scroll container, which in the editor is the document root
 * itself, next to the other overlays such as the relation overlay. It holds no text, so it shifts no
 * offsets, and the scroll sync skips it as one of its overlays.
 */
export class DiffMarkLayer {
    private readonly container: Element;
    private readonly content: Element;
    private readonly boundaries: () => DiffBoundary[] | undefined;
    private display = DEFAULT_DISPLAY;
    private layer?: HTMLElement;
    private frame?: number;
    private readonly resizeObserver: ResizeObserver;

    /** What is drawn: the boundaries it was drawn from, and the regions and display drawn. */
    private drawnFrom?: DiffBoundary[];
    private drawn = '';

    /**
     * @param container the scroll container, which must be positioned so the layer scrolls with
     *        the content
     * @param content the element holding the document, watched for changes of its size
     * @param boundaries where the regions to mark start, in document order; undefined if there are
     *        none
     */
    constructor(
        container: Element,
        content: Element,
        boundaries: () => DiffBoundary[] | undefined
    ) {
        this.container = container;
        this.content = content;
        this.boundaries = boundaries;
        container.addEventListener('scroll', this.update, { passive: true });
        this.resizeObserver = new ResizeObserver(() => this.update());
        this.resizeObserver.observe(container);
        this.resizeObserver.observe(content);
    }

    /** Choose how the regions are marked; null returns to the default (lines only). */
    setDisplay(display: DiffDisplay | null): void {
        this.display = display ?? DEFAULT_DISPLAY;
        this.update();
    }

    /** Bring the layer up to date on the next frame, e.g. after the boundaries were replaced. */
    update = (): void => {
        if (this.frame !== undefined) return;
        this.frame = requestAnimationFrame(() => {
            this.frame = undefined;
            this.render();
        });
    };

    render(): void {
        const boundaries = this.boundaries();
        const { marks, side } = this.display;
        if (!boundaries?.length || !marks.length) {
            this.clear();
            return;
        }

        const height = this.container.clientHeight;
        const windowTop = this.container.scrollTop - MARGIN * height;
        const windowBottom = this.container.scrollTop + (1 + MARGIN) * height;
        // From the region the window starts in to the last one starting inside it
        const atOrBelow = (position: number) =>
            firstIndex(boundaries.length, (i) => boundaries[i].top >= position);
        const from = Math.max(0, atOrBelow(windowTop) - 1);
        const to = atOrBelow(windowBottom + 1);

        // The last region reaches the end of the content, which moves when the content reflows
        const end = to === boundaries.length ? this.contentEnd() : undefined;
        const drawn = `${from}:${to}:${end}:${marks.join()}:${side}`;
        if (boundaries === this.drawnFrom && drawn === this.drawn) return;
        this.drawnFrom = boundaries;
        this.drawn = drawn;

        const layer = this.ensureLayer();
        layer.classList.toggle(`${LAYER_CLASS}-left`, side === 'left');
        layer.classList.toggle(`${LAYER_CLASS}-right`, side === 'right');

        const doc = layer.ownerDocument;
        const elements: HTMLElement[] = [];
        const mark = (type: string, kind: string, top: number, bottom?: number) => {
            const element = doc.createElement('div');
            element.className = `iaa-diff-${type} iaa-diff-${type}-${kind}`;
            element.style.top = `${top}px`;
            if (bottom !== undefined) element.style.height = `${bottom - top}px`;
            elements.push(element);
        };

        const tint = marks.includes('tint');
        const bars = marks.includes('bars');
        const lines = marks.includes('lines');
        for (let i = from; i < to; i++) {
            const { top, kind } = boundaries[i];
            const bottom = boundaries[i + 1]?.top ?? end!;
            const differs = kind !== 'unchanged';
            if (tint && differs) mark('tint', kind, top, bottom);
            if (bars && differs) mark('bar', kind, top, bottom);
            // The first region starts at the top of the document, which needs no line
            if (lines && i > 0) mark('line', kind, top);
        }
        layer.replaceChildren(...elements);
    }

    /**
     * Where the content ends, in the coordinates of the scroll container. Measured on the content
     * rather than as the scroll height of the container, which the marks themselves extend: marks
     * reaching an old end would keep the container from shrinking when the content gets shorter.
     * Where the content is the container itself, its scroll height is read with the layer hidden.
     */
    private contentEnd(): number {
        if (this.content === this.container) {
            const layer = this.layer;
            if (!layer) return this.container.scrollHeight;
            const display = layer.style.display;
            layer.style.display = 'none';
            const end = this.container.scrollHeight;
            layer.style.display = display;
            return end;
        }
        const containerTop = this.container.getBoundingClientRect().top + this.container.clientTop;
        return (
            this.content.getBoundingClientRect().bottom - containerTop + this.container.scrollTop
        );
    }

    destroy(): void {
        this.container.removeEventListener('scroll', this.update);
        this.resizeObserver.disconnect();
        if (this.frame !== undefined) cancelAnimationFrame(this.frame);
        this.frame = undefined;
        this.clear();
    }

    private clear(): void {
        this.drawnFrom = undefined;
        this.drawn = '';
        this.layer?.remove();
        this.layer = undefined;
    }

    private ensureLayer(): HTMLElement {
        if (!this.layer) {
            this.layer = this.container.ownerDocument.createElement('div');
            this.layer.className = LAYER_CLASS;
            this.layer.setAttribute('aria-hidden', 'true');
            this.container.appendChild(this.layer);
        }
        return this.layer;
    }
}
