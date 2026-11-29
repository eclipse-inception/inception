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
import type { DiffMark } from '@inception-project/inception-js-api';
import { DiffMarkLayer } from './DiffMarkLayer';
import type { DiffBoundary } from './ApacheAnnotatorSyncController';

/** jsdom has no ResizeObserver: this one reports a change of size when the test calls {@link resize}. */
class FakeResizeObserver {
    static readonly instances = new Set<FakeResizeObserver>();
    private readonly targets = new Set<Element>();

    constructor(private readonly callback: ResizeObserverCallback) {
        FakeResizeObserver.instances.add(this);
    }

    observe(target: Element) {
        this.targets.add(target);
    }

    unobserve(target: Element) {
        this.targets.delete(target);
    }

    disconnect() {
        this.targets.clear();
        FakeResizeObserver.instances.delete(this);
    }

    static resize(target: Element) {
        for (const observer of FakeResizeObserver.instances) {
            if (observer.targets.has(target)) {
                observer.callback([], observer as unknown as ResizeObserver);
            }
        }
    }
}

describe('DiffMarkLayer', () => {
    const CLIENT_HEIGHT = 500;
    const SCROLL_HEIGHT = 2_000_000;

    let container: HTMLElement;
    let content: HTMLElement;
    let boundaries: DiffBoundary[] | undefined;
    let layer: DiffMarkLayer;

    beforeEach(() => {
        vi.stubGlobal('ResizeObserver', FakeResizeObserver);
        // jsdom has no layout: the viewport and content heights are stubbed, scrollTop can be set
        container = document.createElement('div');
        content = document.createElement('div');
        container.appendChild(content);
        document.body.appendChild(container);
        Object.defineProperty(container, 'clientHeight', { value: CLIENT_HEIGHT });
        Object.defineProperty(container, 'scrollHeight', { value: SCROLL_HEIGHT });
        content.getBoundingClientRect = () =>
            DOMRect.fromRect({ y: -container.scrollTop, height: SCROLL_HEIGHT });
        layer = new DiffMarkLayer(container, content, () => boundaries);
    });

    afterEach(() => {
        layer.destroy();
        container.remove();
        vi.unstubAllGlobals();
    });

    /** A long document: a region every 100 px from the top, alternating between two kinds. */
    function every100px(count: number): DiffBoundary[] {
        return Array.from({ length: count }, (_, i) => ({
            top: i * 100,
            kind: i % 2 ? 'unchanged' : 'changed',
        }));
    }

    function show(...marks: DiffMark[]) {
        layer.setDisplay({ marks, side: 'left' });
        layer.render();
    }

    /** The marks of a type: their kind, top and (for bars and tints) bottom. */
    const marks = (type: string) =>
        Array.from(container.querySelectorAll<HTMLElement>(`.iaa-diff-${type}`)).map((mark) => {
            const kind = mark.className.replace(`iaa-diff-${type} iaa-diff-${type}-`, '');
            const top = parseInt(mark.style.top);
            return mark.style.height ? [kind, top, top + parseInt(mark.style.height)] : [kind, top];
        });
    const tops = (type: string) => marks(type).map((mark) => mark[1]);

    describe('lines', () => {
        it('marks only the regions in and around the viewport', () => {
            boundaries = every100px(20_000);
            container.scrollTop = 50_000;
            show('lines');

            // Half a viewport (250 px) of margin above and below the 500 px viewport; the region
            // the margin starts in starts above it
            expect(tops('line')).toEqual([
                49_700, 49_800, 49_900, 50_000, 50_100, 50_200, 50_300, 50_400, 50_500, 50_600,
                50_700,
            ]);
        });

        it('follows the viewport as it scrolls', () => {
            boundaries = every100px(20_000);
            container.scrollTop = 0;
            show('lines');
            // None for the first region, which starts at the top of the document
            expect(tops('line')).toEqual([100, 200, 300, 400, 500, 600, 700]);

            container.scrollTop = 1_500_000;
            layer.render();
            expect(tops('line')[0]).toBe(1_499_700);
            expect(tops('line')).toHaveLength(11);
        });

        it('marks each region start with its kind', () => {
            boundaries = [
                { top: 0, kind: 'unchanged' },
                { top: 100, kind: 'changed' },
                { top: 200, kind: 'deleted' },
                { top: 300, kind: 'inserted' },
                { top: 400, kind: 'unchanged' },
            ];
            show('lines');

            expect(marks('line')).toEqual([
                ['changed', 100],
                ['deleted', 200],
                ['inserted', 300],
                ['unchanged', 400],
            ]);
        });
    });

    describe('bars and tint', () => {
        beforeEach(() => {
            boundaries = [
                { top: 0, kind: 'unchanged' },
                { top: 100, kind: 'changed' },
                { top: 200, kind: 'deleted' },
                { top: 300, kind: 'unchanged' },
                { top: 400, kind: 'inserted' },
            ];
        });

        it('puts a bar along each region that differs, to where the next one starts', () => {
            show('bars');
            expect(marks('bar')).toEqual([
                ['changed', 100, 200],
                ['deleted', 200, 300],
                // The last region reaches the end of the content
                ['inserted', 400, SCROLL_HEIGHT],
            ]);
        });

        it('tints each region that differs', () => {
            show('tint');
            expect(marks('tint')).toEqual([
                ['changed', 100, 200],
                ['deleted', 200, 300],
                ['inserted', 400, SCROLL_HEIGHT],
            ]);
        });

        it('combines the marks', () => {
            show('lines', 'bars', 'tint');
            expect(marks('line')).toHaveLength(4);
            expect(marks('bar')).toHaveLength(3);
            expect(marks('tint')).toHaveLength(3);
        });

        it('tells the styles which side faces the other editor', () => {
            layer.setDisplay({ marks: ['bars'], side: 'right' });
            layer.render();
            const classes = container.querySelector('.iaa-diff-marks')!.classList;
            expect(classes.contains('iaa-diff-marks-right')).toBe(true);
            expect(classes.contains('iaa-diff-marks-left')).toBe(false);
        });

        it('redraws when the display changes', () => {
            show('bars');
            expect(marks('tint')).toEqual([]);
            show('tint');
            expect(marks('bar')).toEqual([]);
            expect(marks('tint')).toHaveLength(3);
        });

        it('ends the last region where the content ends, not at the scroll height', () => {
            // The scroll height stays where the marks drawn before reach
            content.getBoundingClientRect = () => DOMRect.fromRect({ y: 0, height: 1_000 });
            show('bars');
            expect(marks('bar').at(-1)).toEqual(['inserted', 400, 1_000]);

            // The content gets shorter, e.g. after a reflow
            content.getBoundingClientRect = () => DOMRect.fromRect({ y: 0, height: 800 });
            layer.render();
            expect(marks('bar').at(-1)).toEqual(['inserted', 400, 800]);
        });

        it('redraws on the frame after the content changes size', async () => {
            content.getBoundingClientRect = () => DOMRect.fromRect({ y: 0, height: 1_000 });
            show('bars');
            // The frame setDisplay asked for would redraw anyway
            await new Promise(requestAnimationFrame);
            expect(marks('bar').at(-1)).toEqual(['inserted', 400, 1_000]);

            // The content gets shorter, e.g. after a reflow, and nothing calls render
            content.getBoundingClientRect = () => DOMRect.fromRect({ y: 0, height: 800 });
            FakeResizeObserver.resize(content);
            await vi.waitFor(() => expect(marks('bar').at(-1)).toEqual(['inserted', 400, 800]));
        });

        it('ends the last region where the content ends when the content scrolls itself', () => {
            // The document root is its own scroll container: while the marks are shown, the
            // scroll height stays where the marks drawn before reach
            const root = document.createElement('div');
            document.body.appendChild(root);
            let contentHeight = 1_000;
            Object.defineProperty(root, 'clientHeight', { value: CLIENT_HEIGHT });
            Object.defineProperty(root, 'scrollHeight', {
                get: () => {
                    const shown = root.querySelector<HTMLElement>('.iaa-diff-marks');
                    return shown && shown.style.display !== 'none'
                        ? Math.max(contentHeight, 1_000)
                        : contentHeight;
                },
            });
            const selfLayer = new DiffMarkLayer(root, root, () => boundaries);
            const lastBar = () => {
                const bar = Array.from(root.querySelectorAll<HTMLElement>('.iaa-diff-bar')).at(-1)!;
                const top = parseInt(bar.style.top);
                return [top, top + parseInt(bar.style.height)];
            };

            try {
                selfLayer.setDisplay({ marks: ['bars'], side: 'left' });
                selfLayer.render();
                expect(lastBar()).toEqual([400, 1_000]);

                // The content gets shorter, e.g. after a reflow
                contentHeight = 800;
                selfLayer.render();
                expect(lastBar()).toEqual([400, 800]);
                // The layer is shown again after the measurement
                expect(root.querySelector<HTMLElement>('.iaa-diff-marks')!.style.display).toBe('');
            } finally {
                selfLayer.destroy();
                root.remove();
            }
        });

        it('ends the last region where the content ends when scrolled near the end', () => {
            // The container sits below the top of the page and has a border
            container.getBoundingClientRect = () => DOMRect.fromRect({ y: 40, height: 500 });
            Object.defineProperty(container, 'clientTop', { value: 2 });
            content.getBoundingClientRect = () =>
                DOMRect.fromRect({ y: 42 - container.scrollTop, height: 3_000 });
            boundaries = [
                { top: 0, kind: 'unchanged' },
                { top: 2_600, kind: 'changed' },
                { top: 2_800, kind: 'inserted' },
            ];
            container.scrollTop = 2_500;
            show('bars');
            expect(marks('bar')).toEqual([
                ['changed', 2_600, 2_800],
                ['inserted', 2_800, 3_000],
            ]);
        });
    });

    it('adds nothing to the content and leaves the container once there is nothing to mark', () => {
        boundaries = every100px(5);
        show('lines', 'bars', 'tint');
        expect(content.childNodes).toHaveLength(0);
        expect(container.querySelector('.iaa-diff-marks')).not.toBeNull();

        boundaries = undefined;
        layer.render();
        expect(container.querySelector('.iaa-diff-marks')).toBeNull();
    });

    it('leaves the container when no marks are wanted', () => {
        boundaries = every100px(5);
        show();
        expect(container.querySelector('.iaa-diff-marks')).toBeNull();
    });

    it('redraws when the boundaries are replaced, even in the same range', () => {
        boundaries = every100px(5);
        show('lines');
        expect(tops('line')).toEqual([100, 200, 300, 400]);

        boundaries = every100px(5).map((b) => ({ ...b, top: b.top + 10 }));
        layer.render();
        expect(tops('line')).toEqual([110, 210, 310, 410]);
    });
});
