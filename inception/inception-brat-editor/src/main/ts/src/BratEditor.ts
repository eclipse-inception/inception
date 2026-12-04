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
import type {
    AnnotationEditor,
    AnnotationEditorProperties,
    DiamAjax,
    Offsets,
    ViewportScrollPosition,
    ViewportScrollTarget,
    ViewportSyncPeer,
} from '@inception-project/inception-js-api';
import AnnotationDetailPopOver from '@inception-project/inception-js-api/src/widget/AnnotationDetailPopOver.svelte';
import { Ajax } from './ajax/Ajax';
import { AnnotatorUI } from './annotator_ui/AnnotatorUI';
import { Dispatcher } from './dispatcher/Dispatcher';
import type { Message } from './dispatcher/Dispatcher';
import { Visualizer } from './visualizer/Visualizer';
import { VisualizerUI } from './visualizer_ui/VisualizerUI';
import './style-vis.scss';
import { ResizeManager } from './annotator_ui/ResizeManager';
import { mount, unmount } from 'svelte';
import type { SegmenterAdapter } from './visualizer/SegmenterAnalysis';

export class BratEditor implements AnnotationEditor {
    dispatcher: Dispatcher;
    ajax: Ajax;
    visualizer: Visualizer;
    visualizerUI: VisualizerUI;
    annotatorUI: AnnotatorUI;
    resizer: ResizeManager;
    resizeObserver: ResizeObserver;
    popover: ReturnType<typeof mount>;
    private viewportSyncHub?: ViewportSyncPeer;
    private viewportSyncId?: string;

    public constructor(element: Element, ajax: DiamAjax, props: AnnotationEditorProperties) {
        const markupId = element.getAttribute('id');

        this.dispatcher = new Dispatcher();
        this.ajax = new Ajax(this.dispatcher, markupId, props.diamAjaxCallbackUrl);

        // Initialize platform `Intl.Segmenter` adapter per-editor and inject
        // it into the Visualizer instance. This keeps adapter lifecycle with
        // the editor and avoids global/static state.
        let segmenterAdapter: SegmenterAdapter | undefined;
        try {
            if (typeof Intl !== 'undefined' && Intl.Segmenter) {
                const seg = new Intl.Segmenter(undefined, { granularity: 'grapheme' });
                segmenterAdapter = {
                    analyzeText(text: string) {
                        const clusterStarts: number[] = [];
                        for (const s of seg.segment(text)) {
                            clusterStarts.push(s.index);
                        }
                        return { clusterStarts };
                    },
                };
                console.info(
                    'Using platform Intl.Segmenter API for grapheme cluster segmentation.'
                );
            }
        } catch (e) {
            console.warn(
                'Error initializing Intl.Segmenter:',
                e && (e as any).message ? (e as any).message : e
            );
        }

        this.visualizer = new Visualizer(this.dispatcher, markupId, segmenterAdapter);
        this.visualizerUI = new VisualizerUI(this.dispatcher, ajax);
        this.annotatorUI = new AnnotatorUI(this.dispatcher, this.visualizer, ajax);
        this.dispatcher.post('init');

        // Ensure that the visualizer is resized when the container element size changes, e.g. when
        // the sidebars are opened or closed.
        if (element.parentElement) {
            this.resizeObserver = new ResizeObserver(() => {
                // console.log(`resize: ${element.id} ${element.clientWidth} ${element.clientHeight}`)
                this.dispatcher.post('resize');
            });
            this.resizeObserver.observe(element.parentElement);
        }

        this.resizer = new ResizeManager(this.dispatcher, this.visualizer, ajax);

        this.popover = mount(AnnotationDetailPopOver, {
            target: document.body,
            props: {
                root: element,
                ajax,
            },
        });
    }

    post(command: Message, data: any): void {
        console.log(`post: ${command}`, data);
        this.dispatcher.post(command, data);
    }

    loadAnnotations(): void {
        console.log('loadAnnotations');
        this.dispatcher.post('loadAnnotations', []);
    }

    scrollTo(args: { offset: number; position?: string; pingRanges?: Offsets[] }): void {
        this.visualizer.scrollTo(args);
    }

    getViewportScrollPosition(): ViewportScrollPosition | null {
        return this.visualizer.getViewportScrollPosition();
    }

    scrollToViewportPosition(pos: ViewportScrollTarget): void {
        this.visualizer.scrollToViewportPosition(pos);
    }

    connectViewportSync(aHub: ViewportSyncPeer, aId: string): void {
        this.viewportSyncHub = aHub;
        this.viewportSyncId = aId;
        // Brat builds its `.scrolling` wrapper synchronously with the visualizer, so the container
        // is available immediately - register right away with it as the scope.
        aHub.register(aId, this, this.visualizer.getScrollContainer() ?? undefined);
    }

    disconnectViewportSync(): void {
        if (this.viewportSyncHub && this.viewportSyncId) {
            this.viewportSyncHub.unregister(this.viewportSyncId);
        }
        this.viewportSyncHub = undefined;
        this.viewportSyncId = undefined;
    }

    destroy(): void {
        console.log('Destroying BratEditor');
        this.disconnectViewportSync();
        if (this.popover) {
            unmount(this.popover);
        }
        if (this.resizeObserver) {
            this.resizeObserver.disconnect();
        }
    }
}
