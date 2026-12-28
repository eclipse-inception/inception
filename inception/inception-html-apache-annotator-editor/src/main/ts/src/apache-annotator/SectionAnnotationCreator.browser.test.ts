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

// Runs in a real Chromium (see vitest.config.js): where the controls belong depends on the layout
// of the text, which jsdom does not do.

import { afterEach, expect, it, vi } from 'vitest';
import type { DiamAjax } from '@inception-project/inception-js-api';

import type { ApacheAnnotatorEditor } from './ApacheAnnotatorEditor';
import { ApacheAnnotatorEditorFactory } from './ApacheAnnotatorEditorFactory';

const LAYER = 1;
const PARAGRAPHS = ['Anna went home.', 'Bert stayed.', 'Carla was late.', 'Dora slept.'];

let editor: ApacheAnnotatorEditor;

afterEach(() => {
    editor.destroy();
    document.body.replaceChildren();
    document.body.removeAttribute('style');
});

/** Opens a document in which the first word of every paragraph is annotated. */
async function openEditor(preferences: object): Promise<void> {
    for (const text of PARAGRAPHS) {
        const paragraph = document.createElement('p');
        paragraph.style.margin = '300px 0';
        paragraph.textContent = text;
        document.body.appendChild(paragraph);
    }

    let begin = 0;
    const spans = PARAGRAPHS.map((text, i) => {
        const word = [begin, begin + text.indexOf(' ')];
        begin += text.length;
        return [LAYER, `${i + 1}`, [word], { l: 'PER' }];
    });
    const ajax = {
        loadPreferences: async () => preferences,
        savePreferences: async () => {},
        loadAnnotations: async () => ({
            window: [0, begin],
            layers: [{ id: LAYER, name: 'Entity', type: 'span' }],
            spans,
        }),
    } as unknown as DiamAjax;

    editor = await new ApacheAnnotatorEditorFactory().getOrInitialize(
        document.body,
        { createAjaxClient: () => ajax } as any,
        { userPreferencesKey: 'test', sectionElements: ['p'] } as any
    );
}

/** How far each control is below the top of the section it belongs to. */
function distancesFromSections(): number[] {
    return [...document.querySelectorAll<HTMLElement>('.iaa-section-control')].map((control) => {
        const section = document.getElementById(control.getAttribute('data-iaa-applies-to')!)!;
        return Math.round(
            control.getBoundingClientRect().top - section.getBoundingClientRect().top
        );
    });
}

async function expectControlsAtTheirSections(): Promise<void> {
    await vi.waitFor(() => {
        const distances = distancesFromSections();
        expect(distances).not.toEqual([]);
        expect(distances.filter((distance) => distance !== 0)).toEqual([]);
    }, 3000);
}

/** What the server does when a document is opened at its last paragraph. */
async function scrollToLastParagraph(): Promise<void> {
    editor.scrollTo({ offset: PARAGRAPHS.slice(0, -1).join('').length });
    editor.loadAnnotations();
    await vi.waitFor(() =>
        expect(document.querySelector('.i7n-wrapper')!.scrollTop).toBeGreaterThan(0)
    );
}

it('keeps the controls at their sections when label panels appear while opening a document', async () => {
    await openEditor({ showAggregatedLabels: true });
    await scrollToLastParagraph();
    await vi.waitFor(() =>
        expect(document.querySelector('.iaa-visible-annotations-panel')).not.toBeNull()
    );

    await expectControlsAtTheirSections();
});
