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
    DocumentStructureFactory,
    DocumentStructureStrategy,
} from '@inception-project/inception-js-api';
import { NoopDocumentStructure } from '@inception-project/inception-js-api';
import { ApacheAnnotatorEditor } from './ApacheAnnotatorEditor';

const PROP_EDITOR = '__editor__';

export class ApacheAnnotatorEditorFactory implements AnnotationEditorFactory {
    public async getOrInitialize(
        element: Node,
        diam: DiamClientFactory,
        props: AnnotationEditorProperties
    ): Promise<ApacheAnnotatorEditor> {
        if (element[PROP_EDITOR] != null) {
            return element[PROP_EDITOR];
        }

        const ajax = diam.createAjaxClient(props.diamAjaxCallbackUrl);

        let targetElement: Element | null = null;

        if ((element as any).querySelector) {
            targetElement = (element as any).querySelector('[data-capture-root]');
        }

        if (!targetElement && element instanceof HTMLDocument) {
            targetElement = element.body;
        }

        if (!targetElement) {
            targetElement = element as Element;
        }

        // If the target element is the body of a HTML document and the body has only one child, then
        // we use the child as the target element. This is to support the case where the body is
        // used as a container for the additional editor functionality.
        const body = documentOf(element)?.body;
        if (body) {
            // Add a (scrolling) wrapper in the body
            const wrapper = body.ownerDocument.createElement('div');
            wrapper.classList.add('i7n-wrapper');
            wrapper.style.overflow = 'auto';

            if (body === targetElement) {
                Array.from(targetElement.childNodes).forEach((child) => wrapper.appendChild(child));
                targetElement = wrapper;
            } else {
                Array.from(body.childNodes).forEach((child) => wrapper.appendChild(child));
            }

            body.appendChild(wrapper);

            // Configure a "full screen" flex layout on the body
            body.style.display = 'flex';
            body.style.flexDirection = 'column';
            body.style.height = '100vh';
            body.style.width = '100vw';
            body.style.overflow = 'hidden';
        }

        const sectionElementLocalNames = new Set<string>(props.sectionElements || []);
        const protectedElements = new Set<string>(props.protectedElements || []);
        const documentStructure = resolveDocumentStructure(element, props);

        element[PROP_EDITOR] = new ApacheAnnotatorEditor(
            targetElement,
            ajax,
            props.userPreferencesKey,
            protectedElements,
            sectionElementLocalNames,
            documentStructure
        );
        return element[PROP_EDITOR];
    }

    public destroy(element: Node) {
        if (element[PROP_EDITOR] != null) {
            element[PROP_EDITOR].destroy();
            console.log('Destroyed editor');
        }
    }
}

/**
 * Evaluate the format-supplied document-structure factory expression in the
 * iframe's window context (mirrors how props.editorFactory is evaluated) and
 * call it to produce the strategy. Falls back to {@link NoopDocumentStructure}
 * if no expression was provided or the eval fails.
 *
 * Note: this only governs the table-of-contents outline. Making section
 * elements pinnable across browsers is a separate, unconditional step
 * (normalizeSectionsForPinning in the editor), independent of which strategy
 * is chosen here.
 */
function resolveDocumentStructure(
    element: Node,
    props: AnnotationEditorProperties
): DocumentStructureStrategy {
    const expr = props.documentStructureFactory;
    if (!expr) return new NoopDocumentStructure();
    const win = documentOf(element)?.defaultView ?? window;
    try {
        const factory = (win as any).eval(expr) as DocumentStructureFactory;
        return factory.create();
    } catch (e) {
        console.warn(
            `[ApacheAnnotatorEditorFactory] Failed to resolve documentStructureFactory '${expr}', falling back to noop:`,
            e
        );
        return new NoopDocumentStructure();
    }
}

/**
 * The document a node belongs to. A Document has no owner document, so it is
 * returned as-is. Checks nodeType rather than instanceof so that a document
 * from another frame is recognised too.
 */
function documentOf(node: Node): Document | null {
    return node.nodeType === Node.DOCUMENT_NODE ? (node as Document) : node.ownerDocument;
}
