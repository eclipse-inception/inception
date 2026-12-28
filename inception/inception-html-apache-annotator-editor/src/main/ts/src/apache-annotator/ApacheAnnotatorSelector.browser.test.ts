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

// Runs in a real Chromium (see vitest.config.js): a double-click makes the browser select the word
// under the pointer before the editor sees the second click, which jsdom does not do.

import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { userEvent } from 'vitest/browser';
import {
    offsetToRange,
    type DiamAjax,
    type Offsets,
    type VID,
} from '@inception-project/inception-js-api';

import type { ApacheAnnotatorEditor } from './ApacheAnnotatorEditor';
import { ApacheAnnotatorEditorFactory } from './ApacheAnnotatorEditorFactory';

const TEXT = 'Yesterday Obama met Merkel in Paris before noon on Friday.';

const SUGGESTION = 'rec:1-1';
const OTHER_SUGGESTION = 'rec:1-2';
const STACKED_SUGGESTION_1 = 'rec:1-3';
const STACKED_SUGGESTION_2 = 'rec:1-4';
const ANNOTATION = '10';
const STACKED_ANNOTATION = '11';
const ANNOTATION_STACK = ['12', '13'];
const SUGGESTED_RELATION = 'rec:2-1';

const LAYER = 1;
const RELATION_LAYER = 2;

/** Longer than any delay the editor uses to tell a click from a double-click. */
const LONG_AFTER_THE_CLICK_MS = 2000;

/** What the editor asked the server to do. */
type Request = [
    action: 'accept or select' | 'reject' | 'delete' | 'create' | 'open menu',
    what: unknown,
];

let editor: ApacheAnnotatorEditor;
let requests: Request[];

/** The server: serves the given spans and records what it is asked to do. */
function server(spans: Array<[VID, string, string]>, preferences: object): DiamAjax {
    const response = {
        window: [0, TEXT.length],
        layers: [
            { id: LAYER, name: 'Entity', type: 'span' },
            { id: RELATION_LAYER, name: 'Relation', type: 'relation' },
        ],
        spans: spans.map(([vid, word, label]) => [LAYER, vid, [offsetsOf(word)], { l: label }]),
        relations: [[RELATION_LAYER, SUGGESTED_RELATION, [[ANNOTATION], [ANNOTATION_STACK[0]]]]],
    };

    return {
        loadPreferences: async () => preferences,
        savePreferences: async () => {},
        loadAnnotations: async () => response,
        loadLazyDetails: async () => [],
        selectAnnotation: (vid: VID) => requests.push(['accept or select', vid]),
        triggerExtensionAction: (vid: VID) => requests.push(['reject', vid]),
        deleteAnnotation: (vid: VID) => requests.push(['delete', vid]),
        createSpanAnnotation: (offsets: Offsets[]) => requests.push(['create', offsets.map(trim)]),
        openContextMenu: (vid: VID) => requests.push(['open menu', vid]),
    } as unknown as DiamAjax;
}

function offsetsOf(word: string): Offsets {
    const begin = TEXT.indexOf(word);
    return [begin, begin + word.length];
}

/**
 * Leaves out whitespace around the text, as the server does when it creates an annotation. On
 * Windows, a double-click selects the space after the word as well.
 */
function trim([begin, end]: Offsets): Offsets {
    const text = TEXT.slice(begin, end);
    return [begin + text.length - text.trimStart().length, begin + text.trimEnd().length];
}

function highlight(vid: VID): HTMLElement {
    return document.querySelector(`[data-iaa-id="${vid}"]`) as HTMLElement;
}

/** The annotation of a stack whose highlight holds the text; the others are around it. */
function innermost(stack: VID[]): VID {
    return stack.find((vid) => !highlight(vid).querySelector('[data-iaa-id]'))!;
}

/** The middle of the annotated word, relative to its highlight, which also holds the label. */
function onText(vid: VID): { x: number; y: number } {
    const range = document.createRange();
    range.selectNodeContents(highlight(vid));
    const text = range.getBoundingClientRect();
    const box = highlight(vid).getBoundingClientRect();
    return { x: text.left - box.left + text.width / 2, y: text.top - box.top + text.height / 2 };
}

/** Clicks on the middle of the annotated word. */
function clickText(vid: VID, options: object = {}): Promise<void> {
    return userEvent.click(highlight(vid), { position: onText(vid), ...options });
}

/** A point on the label, which is drawn in front of the annotated word. */
function onLabel(vid: VID): { x: number; y: number } {
    return { x: 10, y: onText(vid).y };
}

/**
 * Click options for the middle of the only relation arc, to be used on the body: a position relative
 * to the arc itself would be off by its stroke width. The arc is not what is being targeted then, so
 * the check that nothing covers the target has to be skipped.
 */
function onArc(): { position: { x: number; y: number }; force: true } {
    const arc = document.querySelector('.iaa-relation-hit') as SVGPathElement;
    const middle = arc.getPointAtLength(arc.getTotalLength() / 2);
    const point = middle.matrixTransform(arc.getScreenCTM()!);
    const body = document.body.getBoundingClientRect();
    return { position: { x: point.x - body.left, y: point.y - body.top }, force: true };
}

/** Fails while the arc is missing or still drawn for an earlier layout of the text. */
function expectArcToStartAt(word: HTMLElement): void {
    const arc = document.querySelector('.iaa-relation-hit') as SVGPathElement;
    const start = arc.getPointAtLength(0).matrixTransform(arc.getScreenCTM()!);
    const box = word.getBoundingClientRect();
    expect(start.x).toBeGreaterThanOrEqual(box.left - 1);
    expect(start.x).toBeLessThanOrEqual(box.right + 1);
    expect(start.y).toBeGreaterThanOrEqual(box.top - 1);
    expect(start.y).toBeLessThanOrEqual(box.bottom + 1);
}

/** The entry for the annotation with the given label in the popup shown for stacked annotations. */
function popupEntry(label: string): HTMLElement {
    const entries = [...document.querySelectorAll<HTMLElement>('.iaa-menu-item')];
    return entries.find((e) => e.querySelector('.iaa-label')?.textContent === label)!;
}

/** The label of the annotation in the panel shown above its section. */
function panelItem(vid: VID): HTMLElement {
    return document.querySelector(
        `.iaa-annotation-panel-item[data-iaa-id="${vid}"]`
    ) as HTMLElement;
}

function popupLabels(): string[] {
    return [...document.querySelectorAll('.iaa-menu .iaa-label')].map((e) => e.textContent ?? '');
}

/**
 * Selects from the start of the first line up to the given word, which must be on that line. The
 * mouse is pressed in the margin of the page, which is not part of the document.
 */
async function dragFromMarginToStartOf(word: string): Promise<void> {
    const paragraph = document.querySelector('p')!;
    const end = offsetToRange(paragraph, ...offsetsOf(word))!.getBoundingClientRect();
    const y = end.top + end.height / 2;

    const page = document.querySelector('.i7n-wrapper')!;
    const from = page.getBoundingClientRect();
    const to = paragraph.getBoundingClientRect();
    // The editor clears the selection when the mouse is released
    let selected = '';
    window.addEventListener('mouseup', () => (selected = String(window.getSelection())), {
        capture: true,
        once: true,
    });
    await userEvent.dragAndDrop(page, paragraph, {
        sourcePosition: { x: 10, y: y - from.top },
        targetPosition: { x: end.left - to.left, y: y - to.top },
    });
    // Tells a drag that selected nothing from an editor that ignored the selection
    expect(selected.trim()).toBe(TEXT.slice(0, offsetsOf(word)[0]).trim());
}

/** All requests, including those the editor holds back while a second click may still follow. */
function allRequests(): Request[] {
    vi.advanceTimersByTime(LONG_AFTER_THE_CLICK_MS);
    return requests;
}

async function openEditor(preferences: object = {}): Promise<void> {
    requests = [];

    const content = document.createElement('div');
    const section = document.createElement('section');
    const paragraph = document.createElement('p');
    // Leaves room for the popup, which opens above the clicked word
    paragraph.style.cssText = 'margin: 150px 50px; font: 20px/2 serif;';
    paragraph.textContent = TEXT;
    section.appendChild(paragraph);
    content.appendChild(section);
    document.body.appendChild(content);

    const spans: Array<[VID, string, string]> = [
        [SUGGESTION, 'Obama', 'PER'],
        [OTHER_SUGGESTION, 'Merkel', 'PER'],
        [STACKED_SUGGESTION_1, 'Paris', 'LOC'],
        [STACKED_SUGGESTION_2, 'Paris', 'ORG'],
        [STACKED_ANNOTATION, 'Paris', 'MISC'],
        [ANNOTATION, 'noon', 'TIME'],
        [ANNOTATION_STACK[0], 'Friday', 'DATE'],
        [ANNOTATION_STACK[1], 'Friday', 'DAY'],
    ];
    const ajax = server(spans, preferences);
    editor = await new ApacheAnnotatorEditorFactory().getOrInitialize(
        content,
        { createAjaxClient: () => ajax } as any,
        { userPreferencesKey: 'test', sectionElements: ['section'] } as any
    );
    // The editor hides the outline once it has started, which rewraps the text
    await vi.waitFor(() => {
        const outline = document.querySelector('.iaa-document-navigator');
        expect(outline && getComputedStyle(outline).display).toBe('none');
    });
    editor.loadAnnotations();
    await vi.waitFor(() => expectArcToStartAt(highlight(ANNOTATION)));

    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout', 'performance'] });
}

afterEach(() => {
    vi.useRealTimers();
    editor.destroy();
    window.getSelection()?.removeAllRanges();
    document.body.replaceChildren();
    document.body.removeAttribute('style');
});

describe('clicking on suggestions', () => {
    beforeEach(() => openEditor());

    it('accepts a suggestion on a single click', async () => {
        await clickText(SUGGESTION);

        expect(allRequests()).toEqual([['accept or select', SUGGESTION]]);
    });

    it.each([
        ['text', onText],
        ['label', onLabel],
    ])('only rejects a suggestion on a double-click on its %s', async (_, position) => {
        await userEvent.dblClick(highlight(SUGGESTION), { position: position(SUGGESTION) });

        expect(allRequests()).toEqual([['reject', SUGGESTION]]);
    });

    it('does not accept the rejected suggestion when more clicks follow the double-click', async () => {
        await userEvent.tripleClick(highlight(SUGGESTION), { position: onText(SUGGESTION) });

        expect(allRequests()).toEqual([['reject', SUGGESTION]]);
    });

    it('accepts both suggestions when clicking on one right after the other', async () => {
        await clickText(SUGGESTION);
        await clickText(OTHER_SUGGESTION);

        expect(allRequests()).toEqual([
            ['accept or select', SUGGESTION],
            ['accept or select', OTHER_SUGGESTION],
        ]);
    });

    it('accepts the suggestion before creating an annotation on text selected right after', async () => {
        await clickText(SUGGESTION);
        // The first word starts at the left edge of the paragraph
        await userEvent.dblClick(document.querySelector('p')!, { position: { x: 20, y: 20 } });

        expect(allRequests()).toEqual([
            ['accept or select', SUGGESTION],
            ['create', [offsetsOf('Yesterday')]],
        ]);
    });

    it('accepts the suggestion before opening the context menu of another annotation', async () => {
        await clickText(SUGGESTION);
        await clickText(ANNOTATION, { button: 'right' });

        expect(allRequests()).toEqual([
            ['accept or select', SUGGESTION],
            ['open menu', ANNOTATION],
        ]);
    });
});

describe('clicking on a stack of annotations and suggestions', () => {
    beforeEach(() => openEditor());

    const top = () => innermost([STACKED_SUGGESTION_1, STACKED_SUGGESTION_2, STACKED_ANNOTATION]);

    it('lets the user choose on a double-click instead of acting on one of them', async () => {
        await userEvent.dblClick(highlight(top()), { position: onText(top()) });

        expect(allRequests()).toEqual([]);
        expect(popupLabels().sort()).toEqual(['LOC', 'MISC', 'ORG']);
    });

    it('keeps the popup open when a suggestion was clicked right before', async () => {
        await clickText(SUGGESTION);
        await clickText(top());

        expect(allRequests()).toEqual([['accept or select', SUGGESTION]]);
        expect(popupLabels().sort()).toEqual(['LOC', 'MISC', 'ORG']);
    });

    it('keeps the context menu choice open when a suggestion was clicked right before', async () => {
        await clickText(SUGGESTION);
        await clickText(top(), { button: 'right' });

        expect(allRequests()).toEqual([['accept or select', SUGGESTION]]);
        expect(popupLabels().sort()).toEqual(['LOC', 'MISC', 'ORG']);
    });

    it('accepts the suggestion whose popup entry is clicked', async () => {
        await clickText(top());
        await userEvent.click(popupEntry('ORG').querySelector('.iaa-label')!);

        expect(allRequests()).toEqual([['accept or select', STACKED_SUGGESTION_2]]);
    });

    it('only rejects the suggestion whose popup entry is double-clicked', async () => {
        await clickText(top());
        await userEvent.dblClick(popupEntry('ORG').querySelector('.iaa-label')!);

        expect(allRequests()).toEqual([['reject', STACKED_SUGGESTION_2]]);
    });

    it.each([
        ['rejects a suggestion', 'ORG', ['reject', STACKED_SUGGESTION_2]],
        ['deletes an annotation', 'MISC', ['delete', STACKED_ANNOTATION]],
    ])('%s through the ❌ of its popup entry', async (_, label, request) => {
        await clickText(top());
        await userEvent.click(popupEntry(label).querySelector('.iaa-btn')!);

        expect(allRequests()).toEqual([request]);
    });
});

describe('clicking on the arc of a suggested relation', () => {
    beforeEach(() => openEditor());

    it('accepts it on a single click', async () => {
        await userEvent.click(document.body, onArc());

        expect(allRequests()).toEqual([['accept or select', SUGGESTED_RELATION]]);
    });

    it('only rejects it on a double-click', async () => {
        await userEvent.dblClick(document.body, onArc());

        expect(allRequests()).toEqual([['reject', SUGGESTED_RELATION]]);
    });

    it('does not accept it when more clicks follow the double-click', async () => {
        await userEvent.tripleClick(document.body, onArc());

        expect(allRequests()).toEqual([['reject', SUGGESTED_RELATION]]);
    });
});

describe('clicking on the tip of a relation whose other end is out of view', () => {
    beforeEach(() => openEditor());

    it('accepts a suggestion clicked right before, then selects the other end', async () => {
        const spacer = document.createElement('div');
        spacer.style.height = '5000px';
        highlight(ANNOTATION_STACK[0]).before(spacer);
        editor.loadAnnotations();
        const tip = await vi.waitFor(() => {
            const element = document.querySelector('.iaa-relation-stub-tip');
            expect(element).not.toBeNull();
            return element!;
        });

        await clickText(SUGGESTION);
        await userEvent.click(tip);

        expect(allRequests()).toEqual([
            ['accept or select', SUGGESTION],
            ['accept or select', ANNOTATION_STACK[0]],
        ]);
    });
});

describe('clicking on the labels in the panel of a section', () => {
    beforeEach(() => openEditor({ showAggregatedLabels: true }));

    it('accepts a suggestion on a single click', async () => {
        await userEvent.click(panelItem(SUGGESTION));

        expect(allRequests()).toEqual([['accept or select', SUGGESTION]]);
    });

    it('only rejects a suggestion on a double-click', async () => {
        await userEvent.dblClick(panelItem(SUGGESTION));

        expect(allRequests()).toEqual([['reject', SUGGESTION]]);
    });

    it.each([
        ['click', () => userEvent.click(panelItem(ANNOTATION))],
        ['double-click', () => userEvent.dblClick(panelItem(ANNOTATION))],
    ])('only selects an annotation, and only once, on a %s', async (_, click) => {
        await click();

        expect(allRequests()).toEqual([['accept or select', ANNOTATION]]);
    });

    it('does not annotate the selected text', async () => {
        window.getSelection()!.selectAllChildren(document.querySelector('p')!);
        await userEvent.click(panelItem(ANNOTATION));

        expect(allRequests()).toEqual([['accept or select', ANNOTATION]]);
    });

    it('does not keep text selected from the margin afterwards from being annotated', async () => {
        await userEvent.click(panelItem(ANNOTATION));
        // A later word may be on the second line, depending on the fonts of the system
        await dragFromMarginToStartOf('Obama');

        expect(allRequests()).toEqual([
            ['accept or select', ANNOTATION],
            ['create', [offsetsOf('Yesterday')]],
        ]);
    });
});

describe('double-clicking where there is no suggestion', () => {
    beforeEach(() => openEditor());

    it('creates an annotation on a plain word', async () => {
        // The first word starts at the left edge of the paragraph
        await userEvent.dblClick(document.querySelector('p')!, { position: { x: 20, y: 20 } });

        expect(allRequests()).toEqual([['create', [offsetsOf('Yesterday')]]]);
    });

    it.each([
        ['an annotated word', 'noon', () => ANNOTATION],
        ['a word with several annotations', 'Friday', () => innermost(ANNOTATION_STACK)],
    ])('creates an annotation on %s', async (_, word, vid) => {
        await userEvent.dblClick(highlight(vid()), { position: onText(vid()) });

        expect(allRequests()).toContainEqual(['create', [offsetsOf(word)]]);
    });
});

describe('deleting with the keyboard', () => {
    beforeEach(() => openEditor({ keyboardCursorEnabled: true }));

    it.each([
        ['rejects a suggestion', 'Obama', ['reject', SUGGESTION]],
        ['deletes an annotation', 'noon', ['delete', ANNOTATION]],
    ])('%s at the caret', async (_, word, request) => {
        editor.scrollTo({ offset: offsetsOf(word)[0] + 1 });
        await userEvent.keyboard('{Backspace}');

        expect(allRequests()).toEqual([request]);
    });

    it('only rejects a suggestion that was clicked right before', async () => {
        await clickText(SUGGESTION);
        await userEvent.keyboard('{Backspace}');

        expect(allRequests()).toEqual([['reject', SUGGESTION]]);
    });

    it('keeps the popup open when a suggestion was clicked right before', async () => {
        await clickText(SUGGESTION);
        editor.scrollTo({ offset: offsetsOf('Friday')[0] + 1 });
        await userEvent.keyboard('{Backspace}');

        expect(allRequests()).toEqual([['accept or select', SUGGESTION]]);
        expect(popupLabels().sort()).toEqual(['DATE', 'DAY']);
    });
});
