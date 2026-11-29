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
/**
 * A stretch of a document's text that takes part in a comparison with another document: a leaf block
 * (paragraph, heading, list item, table row), or text between leaf blocks. Together the units of a
 * document cover all of its visible text exactly once.
 */
export type DiffUnit = {
    start: number;
    end: number;
    text: string;
};

/**
 * CSS {@code display} values whose boxes own a distinct block in the flow.
 */
export const BLOCK_DISPLAY_CATEGORIES: ReadonlySet<string> = new Set([
    'block',
    'flex',
    'grid',
    'table',
    'table-row',
    'list-item',
]);

const NON_CONTENT_SELECTOR = 'svg, script, style, noscript';

function isIgnored(element: Element, ignoreSelector?: string): boolean {
    if (element.matches(NON_CONTENT_SELECTOR)) return true;
    return !!ignoreSelector && element.matches(ignoreSelector);
}

/**
 * Split the text below {@code root} into {@link DiffUnit}s. Runs as a single walk over the DOM,
 * because computing the offsets per element would be quadratic in the size of the document. Offsets
 * count all text nodes, ignored ones included, so that they mean the same as everywhere else.
 * <p>
 * Text that is not displayed ({@code display: none}) is ignored as well. A caller that hides text
 * the reader can still bring into view, e.g. to save on layout, must show it while this runs.
 */
export function enumerateDiffUnits(root: Element, ignoreSelector?: string): DiffUnit[] {
    const chunks: string[] = [];
    const leaves: { start: number; end: number }[] = [];
    let offset = 0;
    const view = root.ownerDocument.defaultView!;

    const visit = (node: Node, ignored: boolean): boolean => {
        if (node.nodeType === Node.TEXT_NODE || node.nodeType === Node.CDATA_SECTION_NODE) {
            const text = node.nodeValue ?? '';
            chunks.push(ignored ? ' '.repeat(text.length) : text);
            offset += text.length;
            return false;
        }

        if (node.nodeType !== Node.ELEMENT_NODE) return false;

        const element = node as Element;
        const display =
            ignored || element === root
                ? undefined
                : view.getComputedStyle(element).display;
        const ignoredHere = ignored || display === 'none' || isIgnored(element, ignoreSelector);
        const start = offset;
        let containsBlock = false;
        for (let child = element.firstChild; child; child = child.nextSibling) {
            containsBlock = visit(child, ignoredHere) || containsBlock;
        }

        if (ignoredHere || element === root) return containsBlock;

        const isBlock = offset > start && BLOCK_DISPLAY_CATEGORIES.has(display!);
        if (isBlock && !containsBlock) leaves.push({ start, end: offset });
        return containsBlock || isBlock;
    };

    visit(root, false);

    const text = chunks.join('');
    const units: DiffUnit[] = [];
    const addUnit = (start: number, end: number) => {
        const unitText = text.substring(start, end);
        if (unitText.trim()) units.push({ start, end, text: unitText });
    };

    let position = 0;
    for (const leaf of leaves) {
        addUnit(position, leaf.start);
        addUnit(leaf.start, leaf.end);
        position = leaf.end;
    }
    addUnit(position, text.length);

    return units;
}

/**
 * Measure where the text at the given offsets begins on screen. This is read-only on the DOM. Offsets
 * often point at whitespace between blocks, which has no box, so the measurement is taken at the first
 * rendered character at or after each offset.
 *
 * @param offsets the offsets in ascending order.
 * @return the top of each offset in client coordinates, or null if no text is rendered after it.
 */
export function measureOffsetTops(
    root: Element,
    offsets: number[],
    ignoreSelector?: string
): (number | null)[] {
    const doc = root.ownerDocument;
    const walker = doc.createTreeWalker(root, NodeFilter.SHOW_TEXT);
    // A second cursor, so looking for the first rendered character does not move the walk
    const probe = doc.createTreeWalker(root, NodeFilter.SHOW_TEXT);
    const range = doc.createRange();
    const isRendered = (node: Node) => {
        const parent = node.parentElement;
        if (!parent) return false;
        if (parent.closest(NON_CONTENT_SELECTOR)) return false;
        return !ignoreSelector || !parent.closest(ignoreSelector);
    };

    let node = walker.nextNode();
    let base = 0;

    return offsets.map((offset) => {
        while (node && base + (node.nodeValue?.length ?? 0) <= offset) {
            base += node.nodeValue?.length ?? 0;
            node = walker.nextNode();
        }

        let current = node;
        if (current) probe.currentNode = current;
        let from = offset - base;
        while (current) {
            const text = current.nodeValue ?? '';
            if (isRendered(current)) {
                for (let i = Math.max(0, from); i < text.length; i++) {
                    if (/\s/.test(text[i])) continue;
                    range.setStart(current, i);
                    range.setEnd(current, i + 1);
                    const rect = range.getClientRects()[0];
                    if (rect && rect.height > 0) return rect.top;
                }
            }
            current = probe.nextNode();
            from = 0;
        }
        return null;
    });
}
