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

// Runs in a real Chromium (see vitest.config.js): the editor needs an IntersectionObserver and real
// layout to start, which jsdom does not have.

import { afterEach, expect, it, vi } from 'vitest';
import type { DiamAjax } from '@inception-project/inception-js-api';

import { ApacheAnnotatorEditorFactory } from './ApacheAnnotatorEditorFactory';

const TEXT = 'Anna went home.';
const LAYER = 1;

afterEach(() => {
    document.body.replaceChildren();
    document.body.removeAttribute('style');
});

it('removes the highlights when closing a document without section elements', async () => {
    const content = document.createElement('div');
    content.textContent = TEXT;
    document.body.appendChild(content);

    const ajax = {
        loadPreferences: async () => ({}),
        loadAnnotations: async () => ({
            window: [0, TEXT.length],
            layers: [{ id: LAYER, name: 'Entity', type: 'span' }],
            spans: [[LAYER, '1', [[0, 'Anna'.length]], { l: 'PER' }]],
        }),
    } as unknown as DiamAjax;
    const editor = await new ApacheAnnotatorEditorFactory().getOrInitialize(
        content,
        { createAjaxClient: () => ajax } as any,
        { userPreferencesKey: 'test', sectionElements: [] } as any
    );
    editor.loadAnnotations();
    await vi.waitFor(() => expect(content.querySelector('.iaa-highlighted')).not.toBeNull(), 3000);

    editor.destroy();

    expect(content.querySelector('.iaa-highlighted')).toBeNull();
});
