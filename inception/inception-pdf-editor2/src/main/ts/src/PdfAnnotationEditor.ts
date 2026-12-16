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
import AbstractAnnotation from './pdfanno/core/src/model/AbstractAnnotation';
import type {
    AnnotationEditor,
    DiamAjax,
    Offsets,
    ViewportScrollPosition,
    ViewportScrollTarget,
    ViewportSyncPeer,
} from '@inception-project/inception-js-api';
import './PdfAnnotationEditor.scss';
import {
    initPdfAnno,
    getAnnotations as doLoadAnnotations,
    scrollTo,
    getViewportScrollPosition,
    scrollToViewportPosition,
    getScrollContainer,
    destroy as destroyPdfAnno,
} from './pdfanno/pdfanno';

export class PdfAnnotationEditor implements AnnotationEditor {
    private ajax: DiamAjax;
    private root: Element;
    private viewportSyncHub?: ViewportSyncPeer;
    private viewportSyncId?: string;

    public constructor(element: Element, ajax: DiamAjax) {
        this.ajax = ajax;
        this.root = element;

        // Prevent right-click from triggering a selection event
        this.root.addEventListener('mousedown', (e) => this.cancelRightClick(e), { capture: true });
        this.root.addEventListener('mouseup', (e) => this.cancelRightClick(e), { capture: true });
        this.root.addEventListener('mouseclick', (e) => this.cancelRightClick(e), {
            capture: true,
        });

        this.root.addEventListener('annotationSelected', (ev) => this.onAnnotationSelected(ev));
        this.root.addEventListener('createSpanAnnotation', (ev) => this.onCreateSpanAnnotation(ev));
        this.root.addEventListener('createRelationAnnotation', (ev) =>
            this.onCreateRelationAnnotation(ev)
        );
        this.root.addEventListener('doubleClickAnnotation', (ev) =>
            this.onDoubleClickAnnotation(ev)
        );
        this.root.addEventListener('openContextMenu', (ev) => this.onOpenContextMenu(ev));
    }

    async init(): Promise<void> {
        return initPdfAnno(this.ajax).then(() =>
            console.info('PdfAnnotationEditor reporting for duty!')
        );
    }

    loadAnnotations(): void {
        doLoadAnnotations();
    }

    scrollTo(args: { offset: number; position?: string; pingRanges?: Offsets[] }): void {
        // console.log(`SCROLLING! ${args.offset} ${args.position}`)
        scrollTo(args);
    }

    getViewportScrollPosition(): ViewportScrollPosition | null {
        return getViewportScrollPosition();
    }

    scrollToViewportPosition(pos: ViewportScrollTarget): void {
        scrollToViewportPosition(pos);
    }

    connectViewportSync(aHub: ViewportSyncPeer, aId: string): void {
        this.viewportSyncHub = aHub;
        this.viewportSyncId = aId;
        // PDF.js has built its viewport container by now: the factory awaits init() before the
        // editor is handed to ExternalEditorFactory, which only then calls this method.
        aHub.register(aId, this, getScrollContainer() ?? undefined);
    }

    disconnectViewportSync(): void {
        if (this.viewportSyncHub && this.viewportSyncId) {
            this.viewportSyncHub.unregister(this.viewportSyncId);
        }
        this.viewportSyncHub = undefined;
        this.viewportSyncId = undefined;
    }

    private cancelRightClick(e: Event): void {
        if (e instanceof MouseEvent) {
            if (e.button === 2) {
                console.log('cancelled');
                e.preventDefault();
                e.stopPropagation();
            }
        }
    }

    onOpenContextMenu(ev: Event) {
        if (ev instanceof CustomEvent) {
            const ann = ev.detail.ann as AbstractAnnotation;
            const oev = ev.detail.originalEvent;

            if (!(oev instanceof MouseEvent) || !(oev.target instanceof Node)) return;

            if (ann.vid) this.ajax.openContextMenu(ann.vid, oev);
        }
    }

    onAnnotationSelected(ev: Event) {
        if (ev instanceof CustomEvent) {
            const ann = ev.detail as AbstractAnnotation;
            if (ann.vid) {
                this.ajax.selectAnnotation(ann.vid);
            }
        }
    }

    onCreateSpanAnnotation(ev: Event) {
        if (ev instanceof CustomEvent) {
            const { begin, end } = ev.detail;
            this.ajax.createSpanAnnotation([[begin, end]]);
        }
    }

    onDoubleClickAnnotation(ev: Event) {
        if (ev instanceof CustomEvent) {
            const ann = ev.detail as AbstractAnnotation;
            if (ann.vid) {
                this.ajax.triggerExtensionAction(ann.vid);
            }
        }
    }

    onCreateRelationAnnotation(ev: Event) {
        if (ev instanceof CustomEvent) {
            const { origin, target, originalEvent } = ev.detail;
            this.ajax.createRelationAnnotation(origin, target, originalEvent);
        }
    }

    destroy(): void {
        this.disconnectViewportSync();
        destroyPdfAnno();
    }
}
