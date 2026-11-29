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
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import type { DiffSpan } from '@inception-project/inception-js-api';
import { DiffHighlighter, highlightName, spansToRanges } from './DiffHighlighter';

const deleted = (start: number, end: number): DiffSpan => ({ start, end, kind: 'deleted' });
const inserted = (start: number, end: number): DiffSpan => ({ start, end, kind: 'inserted' });

describe('spansToRanges', () => {
    let root: HTMLElement;

    beforeEach(() => {
        root = document.createElement('div');
        // Text nodes: "Hello " (0-6), "big" (6-9), " world" (9-15), "Second" (15-21)
        root.innerHTML = '<p>Hello <b>big</b> world</p><p>Second</p>';
        document.body.appendChild(root);
    });

    afterEach(() => root.remove());

    it('maps spans within one text node and across text nodes', () => {
        const ranges = spansToRanges(root, [deleted(0, 5), deleted(6, 9)]);
        expect(ranges.map((r) => r?.toString())).toEqual(['Hello', 'big']);

        const across = spansToRanges(root, [inserted(4, 11), inserted(13, 18)]);
        expect(across.map((r) => r?.toString())).toEqual(['o big w', 'ldSec']);
    });

    it('starts a span on a node boundary in the following node', () => {
        const [range] = spansToRanges(root, [deleted(6, 9)]);
        expect(range!.startContainer.textContent).toBe('big');
        expect(range!.startOffset).toBe(0);
    });

    it('gives null for spans outside the text or covering nothing', () => {
        const ranges = spansToRanges(root, [
            deleted(2, 2),
            deleted(19, 21),
            deleted(20, 30),
            deleted(40, 45),
        ]);
        expect(ranges.map((r) => r?.toString() ?? null)).toEqual([null, 'nd', null, null]);
    });
});

describe('DiffHighlighter', () => {
    /** A stand-in for the CSS Custom Highlight API, which jsdom lacks. */
    class FakeHighlight {
        readonly ranges: Range[];
        constructor(...ranges: Range[]) {
            this.ranges = ranges;
        }
    }

    let root: HTMLElement;
    let registry: Map<string, FakeHighlight>;
    const view = window as unknown as Record<string, unknown>;
    const originalCss = view.CSS;

    const highlighted = (kind: DiffSpan['kind']) =>
        registry.get(highlightName(kind))?.ranges.map((r) => r.toString());

    beforeEach(() => {
        root = document.createElement('div');
        root.innerHTML = '<p>The committee meets twice per year.</p>';
        document.body.appendChild(root);
        registry = new Map();
        view.CSS = { highlights: registry };
        view.Highlight = FakeHighlight;
    });

    afterEach(() => {
        root.remove();
        view.CSS = originalCss;
        delete view.Highlight;
    });

    it('registers one highlight per kind and replaces it on the next call', () => {
        const highlighter = new DiffHighlighter(root);
        highlighter.setSpans([deleted(4, 13), inserted(26, 29)]);
        expect(highlighted('deleted')).toEqual(['committee']);
        expect(highlighted('inserted')).toEqual(['per']);

        highlighter.setSpans([deleted(30, 34)]);
        expect(highlighted('deleted')).toEqual(['year']);
        expect(registry.has(highlightName('inserted'))).toBe(false);
    });

    it('makes the ranges again from the offsets after the text nodes were replaced', () => {
        const highlighter = new DiffHighlighter(root);
        highlighter.setSpans([deleted(14, 19)]);

        // As when annotations are rendered: the text is split into new nodes
        root.innerHTML = '<p>The <mark>committee</mark> meets twice per year.</p>';

        highlighter.update();
        const [range] = registry.get(highlightName('deleted'))!.ranges;
        expect(range.toString()).toBe('meets');
        expect(range.startContainer.isConnected).toBe(true);
    });

    it('removes its highlights when cleared or destroyed', () => {
        const highlighter = new DiffHighlighter(root);
        highlighter.setSpans([deleted(4, 13)]);
        highlighter.setSpans(null);
        expect(registry.size).toBe(0);

        highlighter.setSpans([inserted(4, 13)]);
        highlighter.destroy();
        expect(registry.size).toBe(0);
    });

    it('does nothing where the browser lacks the API', () => {
        view.CSS = originalCss;
        delete view.Highlight;
        const highlighter = new DiffHighlighter(root);
        expect(() => highlighter.setSpans([deleted(4, 13)])).not.toThrow();
        expect(registry.size).toBe(0);
    });
});
