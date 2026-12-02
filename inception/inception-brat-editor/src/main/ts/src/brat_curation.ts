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
import { Ajax } from './ajax/Ajax';
import { INSTANCE as Util } from './util/Util';
import { CurationMod } from './curation/CurationMod';
import { factory as diamAjaxFactory } from '@inception-project/inception-diam';
import AnnotationDetailPopOver from '@inception-project/inception-js-api/src/widget/AnnotationDetailPopOver.svelte';
import './style-vis.scss';
import { mount } from 'svelte';

declare let Wicket;

function brat(
    markupId: string,
    controllerCallbackUrl: string,
    collCallbackUrl: string,
    docCallbackUrl: string
) {
    const diamAjax = diamAjaxFactory().createAjaxClient(controllerCallbackUrl);
    Util.embedByURL(markupId, diamAjax, collCallbackUrl, docCallbackUrl, function (dispatcher) {
        // eslint-disable-next-line no-new
        new Ajax(dispatcher, markupId, controllerCallbackUrl);
        // eslint-disable-next-line no-new
        new CurationMod(dispatcher, diamAjax);

        const element = Wicket.$(markupId);

        // eslint-disable-next-line no-new
        mount(AnnotationDetailPopOver, {
            target: document.body,
            props: {
                root: element,
                ajax: diamAjax,
            },
        });

        Wicket.$(markupId).dispatcher = dispatcher;

        observeWidth(element, dispatcher);
    });
}

const RERENDER_DELAY_MS = 200;

/**
 * The visualizer lays out the rows for the width the container has at render time. Re-render it
 * when that width changes, e.g. because the window, a sidebar or the splitter between the curator's
 * editor and the annotators' panels was resized - otherwise parts of the text would end up outside
 * the visible area. Only width changes matter: re-rendering changes the height, so reacting to
 * that would loop. A trailing debounce renders once at the final width while the user is dragging.
 */
function observeWidth(element: HTMLElement, dispatcher) {
    const container = element?.parentElement;
    if (!container || typeof ResizeObserver === 'undefined') {
        return;
    }

    let renderedWidth = container.clientWidth;
    let timer: number | undefined;

    const observer = new ResizeObserver(() => {
        // Wicket replaces the markup when the panel is re-rendered - clean up after ourselves
        if (!element.isConnected) {
            clearTimeout(timer);
            observer.disconnect();
            return;
        }

        clearTimeout(timer);
        timer = window.setTimeout(() => {
            if (!element.isConnected) {
                observer.disconnect();
                return;
            }

            const width = container.clientWidth;
            if (Math.abs(width - renderedWidth) < 1) {
                return;
            }

            renderedWidth = width;
            dispatcher.post('rerender');
        }, RERENDER_DELAY_MS);
    });

    observer.observe(container);
}

export = brat;
