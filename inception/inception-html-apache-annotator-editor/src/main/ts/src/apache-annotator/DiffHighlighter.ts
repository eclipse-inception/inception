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
import type { DiffSpan } from '@inception-project/inception-js-api';

const KINDS: DiffSpan['kind'][] = ['deleted', 'inserted'];

/** The name of the highlight for a kind, as used in {@code ::highlight()} in the stylesheet. */
export function highlightName(kind: DiffSpan['kind']): string {
    return `iaa-diff-${kind}`;
}

// The CSS Custom Highlight API, typed only as far as it is used here
type HighlightConstructor = new (...ranges: Range[]) => unknown;
type HighlightRegistry = {
    set(name: string, highlight: unknown): void;
    delete(name: string): boolean;
};

/**
 * Highlights the words in which the document differs from the one it is compared with, using the
 * CSS Custom Highlight API. The highlight is not part of the DOM: no element is inserted, so the text
 * nodes, the offsets and the annotations stay as they are. Where the browser lacks the API, nothing
 * is highlighted.
 * <p>
 * The ranges of a highlight refer to text nodes, which the editor replaces when it renders the
 * annotations, so the ranges are made again from the offsets on {@link update}.
 */
export class DiffHighlighter {
    private readonly root: Element;
    private readonly registry?: HighlightRegistry;
    private readonly Highlight?: HighlightConstructor;
    private spans: DiffSpan[] = [];

    constructor(root: Element) {
        this.root = root;
        const view = root.ownerDocument.defaultView as
            | (Window & {
                  CSS?: { highlights?: HighlightRegistry };
                  Highlight?: HighlightConstructor;
              })
            | null;
        this.registry = view?.CSS?.highlights;
        this.Highlight = view?.Highlight;
    }

    /** Highlight these spans instead of those before, or none. */
    setSpans(spans: DiffSpan[] | null): void {
        this.spans = spans ?? [];
        this.update();
    }

    /** Make the highlight again, e.g. after the text nodes were replaced. */
    update(): void {
        if (!this.registry || !this.Highlight) return;

        const byKind: Record<DiffSpan['kind'], Range[]> = { deleted: [], inserted: [] };
        spansToRanges(this.root, this.spans).forEach((range, i) => {
            if (range) byKind[this.spans[i].kind].push(range);
        });
        for (const kind of KINDS) {
            const ofKind = byKind[kind];
            if (ofKind.length) {
                this.registry.set(highlightName(kind), new this.Highlight(...ofKind));
            } else {
                this.registry.delete(highlightName(kind));
            }
        }
    }

    destroy(): void {
        this.setSpans(null);
    }
}

/**
 * Turn spans of offsets into ranges, in one walk over the text nodes, which a call to
 * {@code offsetToRange()} per span would repeat for each. Offsets count all text below
 * {@code root}, as everywhere else. The walk stops after the last span.
 *
 * @param spans in ascending order, not overlapping
 * @return a range per span, or null for a span outside the text or covering no text
 */
export function spansToRanges(root: Element, spans: DiffSpan[]): (Range | null)[] {
    const doc = root.ownerDocument;
    const walker = doc.createTreeWalker(root, NodeFilter.SHOW_TEXT);
    const result: (Range | null)[] = [];

    let node = walker.nextNode();
    let base = 0;
    const length = () => node?.nodeValue?.length ?? 0;

    for (const span of spans) {
        if (span.end <= span.start) {
            result.push(null);
            continue;
        }

        // The start lies in the first text node that ends after it
        while (node && base + length() <= span.start) {
            base += length();
            node = walker.nextNode();
        }
        if (!node) {
            result.push(null);
            continue;
        }

        const range = doc.createRange();
        range.setStart(node, span.start - base);

        // The end lies in the first text node that ends at or after it
        while (node && base + length() < span.end) {
            base += length();
            node = walker.nextNode();
        }
        if (!node) {
            result.push(null);
            continue;
        }
        range.setEnd(node, span.end - base);
        result.push(range);
    }

    return result;
}
