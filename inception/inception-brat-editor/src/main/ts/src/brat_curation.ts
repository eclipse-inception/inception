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

        mount(AnnotationDetailPopOver, {
            target: document.body,
            props: {
                root: element,
                ajax: diamAjax,
            },
        });

        Wicket.$(markupId).dispatcher = dispatcher;
    });
}

// esbuild makes the function itself the BratCuration global, which the Java side calls directly
// (BratSuggestionVisualizer). TypeScript only allows export = when compiling to CommonJS.
// @ts-expect-error TS1203
export = brat;
