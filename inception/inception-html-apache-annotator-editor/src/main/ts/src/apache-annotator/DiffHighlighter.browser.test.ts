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

// Runs in a real Chromium (see vitest.config.js), against the browser's own highlight registry
// rather than a stand-in for it.

import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import type { DiffSpan } from '@inception-project/inception-js-api';
import { DiffHighlighter, highlightName } from './DiffHighlighter';

type Registry = Map<string, Set<Range>>;
const registry = () => (CSS as unknown as { highlights: Registry }).highlights;

/** The text of each range of the highlight of a kind, or undefined if there is none. */
const highlighted = (kind: DiffSpan['kind']) => {
    const highlight = registry().get(highlightName(kind));
    return highlight ? [...highlight].map((range) => range.toString()) : undefined;
};

describe('DiffHighlighter in a real browser', () => {
    let root: HTMLElement;
    let highlighter: DiffHighlighter;

    beforeEach(() => {
        root = document.createElement('div');
        // Text nodes: "Hello " (0-6), "big" (6-9), " world" (9-15)
        root.innerHTML = '<p>Hello <b>big</b> world</p>';
        document.body.appendChild(root);
        highlighter = new DiffHighlighter(root);
    });

    afterEach(() => {
        highlighter.destroy();
        root.remove();
    });

    it('registers a highlight per kind with the ranges of its spans', () => {
        highlighter.setSpans([
            { start: 0, end: 5, kind: 'deleted' },
            { start: 6, end: 9, kind: 'inserted' },
            { start: 10, end: 15, kind: 'deleted' },
        ]);
        expect(highlighted('deleted')).toEqual(['Hello', 'world']);
        expect(highlighted('inserted')).toEqual(['big']);
    });

    it('drops the highlight of a kind that has no spans any more', () => {
        highlighter.setSpans([
            { start: 0, end: 5, kind: 'deleted' },
            { start: 6, end: 9, kind: 'inserted' },
        ]);
        highlighter.setSpans([{ start: 6, end: 9, kind: 'inserted' }]);
        expect(highlighted('deleted')).toBeUndefined();
        expect(highlighted('inserted')).toEqual(['big']);
    });

    it('makes the ranges again for text nodes that were replaced', () => {
        highlighter.setSpans([{ start: 6, end: 9, kind: 'inserted' }]);
        // The editor renders the annotations, replacing the text nodes
        root.innerHTML = '<p><span>Hello </span>big world</p>';
        highlighter.update();
        expect(highlighted('inserted')).toEqual(['big']);
        const [range] = registry().get(highlightName('inserted'))!;
        expect(root.contains(range.startContainer)).toBe(true);
    });

    it('removes its highlights when cleared or destroyed', () => {
        highlighter.setSpans([{ start: 0, end: 5, kind: 'deleted' }]);
        highlighter.setSpans(null);
        expect(highlighted('deleted')).toBeUndefined();

        highlighter.setSpans([{ start: 0, end: 5, kind: 'deleted' }]);
        highlighter.destroy();
        expect(highlighted('deleted')).toBeUndefined();
    });
});
