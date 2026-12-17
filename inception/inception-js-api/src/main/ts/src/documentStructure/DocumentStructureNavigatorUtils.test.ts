/*
 * Copyright (c) Contributors to the Eclipse Foundation
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information regarding copyright ownership.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 */
import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import {
    type TocLevel,
    generateTOC,
    generateTOCIndex,
    generateTOCKeyIndex,
} from './DocumentStructureNavigatorUtils';

let container: HTMLElement;

beforeEach(() => {
    container = document.createElement('div');
    document.body.appendChild(container);
});

afterEach(() => {
    while (document.body.firstChild) {
        document.body.removeChild(document.body.firstChild);
    }
});

/**
 * Build a synthetic section subtree using a custom element name. We avoid
 * `<section>` to stay clear of HTML's section-content semantics and any
 * special parser handling.
 */
function sec(title: string | undefined, ...children: Node[]): HTMLElement {
    const e = document.createElement('test-sec');
    if (title !== undefined) e.setAttribute('data-title', title);
    for (const c of children) e.appendChild(c);
    return e;
}

/** Default extractor used by the suite. */
function extractTitle(el: Element): string | undefined {
    return el.getAttribute('data-title') ?? undefined;
}

/** Structural-key extractor used by the key-related tests. */
function extractKey(el: Element): string | undefined {
    return el.getAttribute('data-key') ?? undefined;
}

/** Build a section carrying both a title and a structural key. */
function keyedSec(title: string, key: string | undefined, ...children: Node[]): HTMLElement {
    const e = sec(title, ...children);
    if (key !== undefined) e.setAttribute('data-key', key);
    return e;
}

/**
 * Render the TOC as an indented title list for compact assertions.
 */
function outline(toc: TocLevel, depth = 0): string[] {
    const lines: string[] = [];
    for (const child of toc.children) {
        lines.push(`${'  '.repeat(depth)}${child.title ?? '(untitled)'}`);
        lines.push(...outline(child, depth + 1));
    }
    return lines;
}

describe('generateTOC', () => {
    it('returns an empty root TOC for an empty container', () => {
        const toc = generateTOC(container, 'test-sec', extractTitle);
        expect(toc.element).toBe(container);
        expect(toc.children).toEqual([]);
    });

    it('produces no children when sections lack titles', () => {
        container.appendChild(sec(undefined));
        container.appendChild(sec(undefined));
        const toc = generateTOC(container, 'test-sec', extractTitle);
        expect(toc.children).toEqual([]);
    });

    it('treats sibling top-level sections as direct children of the root', () => {
        container.appendChild(sec('A'));
        container.appendChild(sec('B'));
        const toc = generateTOC(container, 'test-sec', extractTitle);
        expect(outline(toc)).toEqual(['A', 'B']);
    });

    it('nests sections by DOM containment', () => {
        container.appendChild(sec('A', sec('A.1'), sec('A.2', sec('A.2.a'))));
        container.appendChild(sec('B'));
        const toc = generateTOC(container, 'test-sec', extractTitle);
        expect(outline(toc)).toEqual(['A', '  A.1', '  A.2', '    A.2.a', 'B']);
    });

    it('returns to the right ancestor when stepping out of a deep section', () => {
        container.appendChild(
            sec('A', sec('A.1', sec('A.1.a'))) // deep
        );
        container.appendChild(sec('B')); // sibling of A
        const toc = generateTOC(container, 'test-sec', extractTitle);
        expect(outline(toc)).toEqual(['A', '  A.1', '    A.1.a', 'B']);
        // B must be a child of the root, not of A or A.1
        const a = toc.children[0];
        const b = toc.children[1];
        expect(b.parent).toBe(toc);
        expect(b.parent).not.toBe(a);
    });

    it('skips untitled sections but threads their titled descendants up to the nearest titled ancestor', () => {
        // Outer 'A' has an untitled child wrapper that contains a titled grand-child.
        // The grand-child should appear as a direct child of A in the TOC.
        container.appendChild(sec('A', sec(undefined, sec('A.X'))));
        const toc = generateTOC(container, 'test-sec', extractTitle);
        expect(outline(toc)).toEqual(['A', '  A.X']);
        expect(toc.children[0].children[0].parent).toBe(toc.children[0]);
    });

    it('populates element / title / parent / children consistently on each level', () => {
        const outer = sec('A', sec('A.1'));
        container.appendChild(outer);
        const toc = generateTOC(container, 'test-sec', extractTitle);

        const a = toc.children[0];
        expect(a.title).toBe('A');
        expect(a.element).toBe(outer);
        expect(a.parent).toBe(toc);
        expect(a.children.length).toBe(1);

        const a1 = a.children[0];
        expect(a1.title).toBe('A.1');
        expect(a1.parent).toBe(a);
        expect(a1.children).toEqual([]);
    });

    it('only matches elements with the given selector', () => {
        container.appendChild(sec('match'));
        const other = document.createElement('not-a-sec');
        other.setAttribute('data-title', 'ignore');
        container.appendChild(other);
        const toc = generateTOC(container, 'test-sec', extractTitle);
        expect(outline(toc)).toEqual(['match']);
    });

    it('populates key from extractKey when supplied', () => {
        container.appendChild(keyedSec('A', 'k-a', keyedSec('A.1', 'k-a-1')));
        const toc = generateTOC(container, 'test-sec', extractTitle, extractKey);
        const a = toc.children[0];
        expect(a.key).toBe('k-a');
        expect(a.children[0].key).toBe('k-a-1');
    });

    it('leaves key undefined when extractKey is omitted', () => {
        container.appendChild(keyedSec('A', 'k-a'));
        const toc = generateTOC(container, 'test-sec', extractTitle);
        expect(toc.children[0].key).toBeUndefined();
    });

    it('leaves key undefined for a section extractKey returns undefined for', () => {
        // Titled section, but no key -- must still appear in the outline.
        container.appendChild(keyedSec('A', undefined));
        const toc = generateTOC(container, 'test-sec', extractTitle, extractKey);
        expect(toc.children[0].title).toBe('A');
        expect(toc.children[0].key).toBeUndefined();
    });
});

describe('generateTOCIndex', () => {
    it('returns an empty map for an empty TOC', () => {
        const toc = generateTOC(container, 'test-sec', extractTitle);
        expect(generateTOCIndex(toc)).toEqual({});
    });

    it('indexes every titled section by its element id', () => {
        const a = sec('A');
        a.id = 'a';
        const a1 = sec('A.1');
        a1.id = 'a-1';
        a.appendChild(a1);
        const b = sec('B');
        b.id = 'b';
        container.appendChild(a);
        container.appendChild(b);

        const toc = generateTOC(container, 'test-sec', extractTitle);
        const idx = generateTOCIndex(toc);

        expect(Object.keys(idx).sort()).toEqual(['a', 'a-1', 'b']);
        expect(idx['a'].title).toBe('A');
        expect(idx['a-1'].title).toBe('A.1');
        expect(idx['b'].title).toBe('B');
    });

    it('skips sections that have no id', () => {
        const a = sec('A'); // no id
        const a1 = sec('A.1');
        a1.id = 'a-1';
        a.appendChild(a1);
        container.appendChild(a);

        const idx = generateTOCIndex(generateTOC(container, 'test-sec', extractTitle));
        expect(Object.keys(idx)).toEqual(['a-1']);
    });
});

describe('generateTOCKeyIndex', () => {
    it('returns an empty map for an empty TOC', () => {
        const toc = generateTOC(container, 'test-sec', extractTitle, extractKey);
        expect(generateTOCKeyIndex(toc)).toEqual({});
    });

    it('indexes every keyed section by its structural key', () => {
        container.appendChild(keyedSec('A', 'k-a', keyedSec('A.1', 'k-a-1')));
        container.appendChild(keyedSec('B', 'k-b'));

        const idx = generateTOCKeyIndex(
            generateTOC(container, 'test-sec', extractTitle, extractKey)
        );

        expect(Object.keys(idx).sort()).toEqual(['k-a', 'k-a-1', 'k-b']);
        expect(idx['k-a'].title).toBe('A');
        expect(idx['k-a-1'].title).toBe('A.1');
        expect(idx['k-b'].title).toBe('B');
    });

    it('skips sections that have no key (so a lookup miss means "no matching key")', () => {
        // A has a title but no key; A.1 is keyed. Only A.1 is indexed.
        container.appendChild(keyedSec('A', undefined, keyedSec('A.1', 'k-a-1')));

        const idx = generateTOCKeyIndex(
            generateTOC(container, 'test-sec', extractTitle, extractKey)
        );
        expect(Object.keys(idx)).toEqual(['k-a-1']);
    });

    it('keeps the first section in document order when two share a key', () => {
        // A weaker positional fallback key could collide; the first wins.
        const first = keyedSec('First', 'dup');
        const second = keyedSec('Second', 'dup');
        container.appendChild(first);
        container.appendChild(second);

        const idx = generateTOCKeyIndex(
            generateTOC(container, 'test-sec', extractTitle, extractKey)
        );
        expect(Object.keys(idx)).toEqual(['dup']);
        expect(idx['dup'].title).toBe('First');
    });
});
