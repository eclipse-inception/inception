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

// Runs in a real Chromium (see vitest.config.js): seclusion depends on what the scroll container
// clips, which jsdom cannot lay out.

import { describe, it, expect, afterEach } from 'vitest';

import { trackSectionSeclusion } from './SectionMaterialization';

const VIEWPORT_HEIGHT = 400;
const SECTION_HEIGHT = 100;
const SECTIONS = 40;
const MARGIN = 250;

let wrapper: HTMLElement | undefined;
let observer: IntersectionObserver | undefined;

afterEach(() => {
    observer?.disconnect();
    wrapper?.remove();
});

/**
 * A scrolling editor wrapper around a capture root, the way a TEI document is laid out: the
 * capture root is as tall as its content and does not clip, only the wrapper around it scrolls.
 */
function captureRootInScrollingWrapper(): { wrapper: HTMLElement; captureRoot: HTMLElement } {
    wrapper = document.createElement('div');
    wrapper.classList.add('i7n-wrapper');
    wrapper.style.height = `${VIEWPORT_HEIGHT}px`;
    wrapper.style.overflow = 'auto';

    const captureRoot = document.createElement('div');
    captureRoot.setAttribute('data-capture-root', '');
    for (let i = 0; i < SECTIONS; i++) {
        const p = document.createElement('p');
        p.style.height = `${SECTION_HEIGHT}px`;
        p.style.margin = '0';
        p.textContent = `Section ${i}`;
        captureRoot.appendChild(p);
    }

    wrapper.appendChild(captureRoot);
    document.body.appendChild(wrapper);
    return { wrapper, captureRoot };
}

function secludedSections(root: Element): number[] {
    return [...root.querySelectorAll('p')].flatMap((p, i) =>
        p.classList.contains('iaa-secluded') ? [i] : []
    );
}

describe('trackSectionSeclusion', () => {
    it('secludes the sections of a capture root that lie outside the editor wrapper scrolling it', async () => {
        const { wrapper, captureRoot } = captureRootInScrollingWrapper();

        observer = trackSectionSeclusion(captureRoot, 'p', MARGIN);

        // The 400px viewport plus the margin reaches down to 650px: sections 0-6
        const expected = Array.from({ length: SECTIONS - 7 }, (_, i) => i + 7);
        await expect.poll(() => secludedSections(captureRoot)).toEqual(expected);

        // Scrolled to the middle: 1600-2000px visible, 1350-2250px within the margin: sections 13-22
        wrapper.scrollTop = 1600;
        const expectedAfterScroll = Array.from({ length: SECTIONS }, (_, i) => i).filter(
            (i) => i < 13 || i > 22
        );
        await expect.poll(() => secludedSections(captureRoot)).toEqual(expectedAfterScroll);
    });
});
