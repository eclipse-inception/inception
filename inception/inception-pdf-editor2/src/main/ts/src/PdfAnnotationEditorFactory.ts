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
import type {
    AnnotationEditorFactory,
    AnnotationEditorProperties,
    DiamClientFactory,
} from '@inception-project/inception-js-api';
import { PdfAnnotationEditor } from './PdfAnnotationEditor';

const PROP_EDITOR = '__editor__';

export class PdfAnnotationEditorFactory implements AnnotationEditorFactory {
    public async getOrInitialize(
        element: Node,
        diam: DiamClientFactory,
        props: AnnotationEditorProperties
    ): Promise<PdfAnnotationEditor> {
        if (element[PROP_EDITOR] != null) {
            return element[PROP_EDITOR];
        }

        const ajax = diam.createAjaxClient(props.diamAjaxCallbackUrl);

        const targetElement = element as Element;
        const editor = new PdfAnnotationEditor(targetElement, ajax);
        await editor.init();
        element[PROP_EDITOR] = editor;
        return editor;
    }

    public destroy(element: Node) {
        if (element[PROP_EDITOR] != null) {
            element[PROP_EDITOR].destroy();
            console.log('Destroyed editor');
        }
    }
}
