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
import './SectionAnnotationVisualizer.scss';
import { AnnotatedText, bgToFgColor, Span, type VID } from '@inception-project/inception-js-api';
import { isSuggestion, nodeToElement, type SelectAnnotation } from './Utilities';

export class SectionAnnotationVisualizer {
    private sectionSelector: string;
    private selectAnnotation: SelectAnnotation;
    private root: Element;
    private suspended = false;
    private lastFingerprint: string | undefined = undefined;

    public constructor(root: Element, sectionSelector: string, selectAnnotation: SelectAnnotation) {
        this.root = root;
        this.sectionSelector = sectionSelector;
        this.selectAnnotation = selectAnnotation;

        if (this.sectionSelector) {
            const root = this.root.closest('.i7n-wrapper') || this.root;
            // on scrolling the window, we need to ensure that the panels stay visible
            root.addEventListener('scroll', () => {
                if (!this.suspended) {
                    this.ensurePanelVisibility('scroll');
                }
            });
        }
    }

    public suspend() {
        this.suspended = true;
    }

    public resume() {
        this.suspended = false;
        this.ensurePanelVisibility('resume');
    }

    public destroy() {
        this.clear();
    }

    render(doc: AnnotatedText, opts?: { allowSkip?: boolean }) {
        if (!this.sectionSelector) return;

        // Default behaviour is always rebuild — safe for any caller that may
        // have changed annotation properties (label, color, score, …) without
        // changing the VID set. The tracker callback opts in to `allowSkip`
        // because during scrolling only the VID set can change.
        const fingerprint = this.computeFingerprint(doc);
        if (opts?.allowSkip && fingerprint === this.lastFingerprint) {
            this.ensurePanelVisibility('render-skipped');
            return;
        }

        this.clear();
        this.renderSectionGroups(doc);
        this.ensurePanelVisibility('render');
        this.lastFingerprint = fingerprint;
    }

    private computeFingerprint(doc: AnnotatedText): string {
        if (!doc.spans) return '';
        return Array.from(doc.spans.keys()).sort().join(',');
    }

    clear() {
        if (this.sectionSelector) {
            this.lastFingerprint = undefined;
            this.root.parentElement
                ?.querySelectorAll('.iaa-visible-annotations-panel')
                .forEach((e) => e.remove());
            this.root
                .querySelectorAll('.iaa-visible-annotations-panel-spacer')
                .forEach((e) => e.remove());
        }
    }

    private ensurePanelVisibility(reason: string) {
        performance.mark('start-ensure-panel-visibility');

        performance.mark('start-ensure-panel-visibility-init');
        const panels = Array.from(
            this.root.parentNode?.querySelectorAll('.iaa-visible-annotations-panel') || []
        );
        const root = this.root.closest('.i7n-wrapper') || this.root;
        // const rootRect = root.getBoundingClientRect()
        // const scrollY = (root.scrollTop || 0) - rootRect.top
        const scrollY = getScrollY(root);
        let rootTop = getTop(root);
        let lastSectionPanelBottom = rootTop;
        performance.mark('end-ensure-panel-visibility-init');
        performance.measure(
            'SectionAnnotationVisualizer.ensurePanelVisibility.init',
            'start-ensure-panel-visibility-init',
            'end-ensure-panel-visibility-init'
        );

        performance.mark('start-get-section-spacers');
        const sectionSpacersMap = new Map();
        const spacerRectMap = new Map();
        const sectionRectMap = new Map();
        const spacers = this.root.querySelectorAll('.iaa-visible-annotations-panel-spacer');
        spacers.forEach((spacer) => {
            const sectionId = spacer.getAttribute('data-iaa-applies-to');
            if (sectionId) {
                var section = this.root.ownerDocument.getElementById(sectionId);
                if (section) {
                    sectionSpacersMap.set(sectionId, spacer);
                    spacerRectMap.set(sectionId, spacer.getBoundingClientRect());
                    sectionRectMap.set(sectionId, section.getBoundingClientRect());
                }
            }
        });
        performance.mark('end-get-section-spacers');
        performance.measure(
            'SectionAnnotationVisualizer.getSectionSpacers',
            'start-get-section-spacers',
            'end-get-section-spacers'
        );

        performance.mark('start-render-section-panels');
        for (const panel of panels as HTMLElement[]) {
            const sectionId = panel.getAttribute('data-iaa-applies-to');
            if (!sectionId) {
                console.warn(`Panel has no 'data-iaa-applies-to' attribute`, panel);
                continue;
            }

            const spacer = sectionSpacersMap.get(sectionId);
            if (!spacer) {
                console.warn(`No spacer found for section [${sectionId}]`);
                continue;
            }

            const section = this.root.ownerDocument.getElementById(sectionId);
            if (!section) {
                console.warn(`Cannot find element for section [${sectionId}]`);
                continue;
            }

            performance.mark(`start-render-section-panel-${sectionId}`);
            try {
                // Fit the panels to the spacers
                const sectionRect = sectionRectMap.get(sectionId);
                const spacerRect = spacerRectMap.get(sectionId); // Dimensions same as panel

                const sectionLeavingViewport = sectionRect.bottom - spacerRect.height < rootTop;
                // console.log(`Leaving viewport = ${sectionLeavingViewport}`)

                panel.style.margin = '0px';
                panel.style.padding = '0px';
                // panel.style.width = `${spacerRect.width}px`

                if (sectionLeavingViewport) {
                    const hiddenUnderHigherLevelPanel =
                        lastSectionPanelBottom &&
                        sectionRect.bottom + rootTop - spacerRect.height < lastSectionPanelBottom;
                    if (hiddenUnderHigherLevelPanel) {
                        // If there is already a higher-level panel stacked then we snap the panel back to its
                        // spacer immediately
                        panel.setAttribute('data-iaa-state', 'leaving-stacking');
                        panel.style.position = 'fixed';
                        panel.style.top = `${spacerRect.top}px`;
                    } else {
                        // Otherwise, we move the panel along with the bottom of the section
                        panel.setAttribute('data-iaa-state', 'leaving');
                        panel.style.position = 'fixed';
                        panel.style.top = `${sectionRect.bottom - spacerRect.height}px`;
                    }
                    continue;
                }

                const shouldKeepPanelVisibleAtTop =
                    spacerRect.top < lastSectionPanelBottom &&
                    !(sectionRect.bottom < lastSectionPanelBottom);
                if (shouldKeepPanelVisibleAtTop) {
                    // Keep the panel at the top of the viewport if the spacer is above the viewport
                    // and the section is still visible
                    panel.setAttribute('data-iaa-state', 'sticking-top');
                    panel.style.position = 'fixed';
                    panel.style.top = `${lastSectionPanelBottom}px`;
                    lastSectionPanelBottom += spacerRect.height;
                    continue;
                }

                // Otherwise, keep the panel at the same position as the spacer
                panel.setAttribute('data-iaa-state', 'tracking-spacer');
                panel.style.position = 'absolute';
                panel.style.top = `${spacerRect.top + scrollY}px`;
            } finally {
                performance.mark(`end-render-section-panel-${sectionId}`);
                performance.measure(
                    `SectionAnnotationVisualizer.renderSectionPanel-${sectionId}`,
                    `start-render-section-panel-${sectionId}`,
                    `end-render-section-panel-${sectionId}`
                );
            }
        }
        performance.mark('end-render-section-panels');
        performance.measure(
            'SectionAnnotationVisualizer.renderSectionPanels',
            'start-render-section-panels',
            'end-render-section-panels'
        );

        if (root instanceof HTMLElement) {
            root.style.scrollPaddingTop = `${lastSectionPanelBottom - rootTop}px`;
        }

        performance.mark('end-ensure-panel-visibility');
        performance.measure(
            `SectionAnnotationVisualizer.ensurePanelVisibility (${reason})`,
            'start-ensure-panel-visibility',
            'end-ensure-panel-visibility'
        );
    }

    private renderSectionGroups(doc: AnnotatedText) {
        const selectedAnnotationVids = doc.markedAnnotations.get('focus') || [];

        // find all currently visible marked elements
        const highlights = this.root.querySelectorAll(`[data-iaa-id]`);

        // Find all the spans that belong to the same annotation (VID)
        const highlightsByVid = this.groupHighlightsByVid(highlights);

        // Establish the section for each annotation
        const sectionElements = new Map<VID, Element>();
        for (const [vid, spans] of highlightsByVid) {
            const sectionElement = this.findCommonAncestor(spans, this.sectionSelector);
            sectionElements.set(vid, sectionElement);
        }

        // Create an annotation panel for each section
        performance.mark('start-create-annotation-panels');
        const annotationPanelsBySectionElement = new Map<Element, HTMLElement>();
        const annotationPanelsByVid = new Map<VID, Element>();
        for (const [vid, sectionElement] of sectionElements) {
            let panel = annotationPanelsBySectionElement.get(sectionElement);
            if (!panel) {
                if (!sectionElement.id) {
                    console.warn(
                        `Cannot create section panel for section without ID`,
                        sectionElement
                    );
                    continue;
                }

                panel = this.createAnnotationPanel();
                panel.setAttribute('data-iaa-applies-to', sectionElement.id);
                this.addAnnotationPanel(panel);
                annotationPanelsBySectionElement.set(sectionElement, panel);
            }

            annotationPanelsByVid.set(vid, panel);
        }
        performance.mark('end-create-annotation-panels');
        performance.measure(
            'SectionAnnotationVisualizer.createAnnotationPanels',
            'start-create-annotation-panels',
            'end-create-annotation-panels'
        );

        // Render the section panels
        performance.mark('start-render-section-panels');
        for (const vid of highlightsByVid.keys()) {
            const panel = annotationPanelsByVid.get(vid);
            if (!panel) continue;

            let span = doc.spans.get(vid);
            if (span) {
                panel.appendChild(this.createAnnotationPanelItem(span, selectedAnnotationVids));
            }
        }
        performance.mark('end-render-section-panels');
        performance.measure(
            'SectionAnnotationVisualizer.renderSectionPanels',
            'start-render-section-panels',
            'end-render-section-panels'
        );

        // Prepare the spacers without changing the DOM so layout due to getBoundingClientRect() is not
        // triggered repeatedly
        performance.mark('start-create-spacers');
        const toProcess: { panel: HTMLElement; spacer: HTMLElement; section: HTMLElement }[] = [];
        const panels = Array.from(
            this.root.parentNode?.querySelectorAll('.iaa-visible-annotations-panel') || []
        );
        for (const panel of panels as HTMLElement[]) {
            const appliesTo = panel.getAttribute('data-iaa-applies-to');
            if (!appliesTo) continue;

            const section = document.getElementById(appliesTo) as HTMLElement;
            if (!section) continue;

            performance.mark(`start-create-spacer-${appliesTo}`);
            // The spacer reserves space for the panel in the document layout. The actual panel
            // will then float over the spacer when possible but be adjusted such that it remains
            // visible even if the spacer starts moving out of the screen
            const spacer = document.createElement('div');
            spacer.setAttribute('data-iaa-applies-to', section.id);
            spacer.classList.add('iaa-visible-annotations-panel-spacer');
            spacer.style.height = `${panel.getBoundingClientRect().height}px`;
            toProcess.push({ panel, spacer, section });
            performance.mark(`end-create-spacer-${appliesTo}`);
            performance.measure(
                `SectionAnnotationVisualizer.createSpacer-${appliesTo}`,
                `start-create-spacer-${appliesTo}`,
                `end-create-spacer-${appliesTo}`
            );
        }
        performance.mark('end-create-spacers');
        performance.measure(
            'SectionAnnotationVisualizer.createSpacers',
            'start-create-spacers',
            'end-create-spacers'
        );

        // Add the spacers to the DOM all at once without triggering a re-layout in between
        performance.mark('start-insert-spacers');
        for (const parts of toProcess) {
            const section = parts.section;
            section.parentElement?.insertBefore(parts.spacer, section);
        }
        performance.mark('end-insert-spacers');
        performance.measure(
            'SectionAnnotationVisualizer.insertSpacers',
            'start-insert-spacers',
            'end-insert-spacers'
        );
    }

    private groupHighlightsByVid(spans: NodeListOf<Element>) {
        const spansByVid = new Map<VID, Array<Element>>();
        for (const span of spans) {
            const vid = span.getAttribute('data-iaa-id');
            if (!vid) continue;

            let sectionGroup = spansByVid.get(vid);
            if (!sectionGroup) {
                sectionGroup = [];
                spansByVid.set(vid, sectionGroup);
            }
            sectionGroup.push(span);
        }
        return spansByVid;
    }

    private findCommonAncestor(sectionGroup: Element[], selector?: string): Element {
        const range = document.createRange();
        range.setStartBefore(sectionGroup[0]);
        range.setEndAfter(sectionGroup[sectionGroup.length - 1]);
        const parent = range.commonAncestorContainer as Element;

        if (!selector || parent.matches(selector)) {
            return parent;
        }

        return parent.closest(selector) || parent;
    }

    private createAnnotationPanel(): HTMLElement {
        const panel = document.createElement('ul');
        panel.classList.add('iaa-visible-annotations-panel');
        return panel;
    }

    private createAnnotationPanelItem(ann: Span, selectedAnnotationVids: VID[]): Element {
        const e = document.createElement('li');
        e.setAttribute('data-iaa-id', `${ann.vid}`);
        e.classList.add('iaa-annotation-panel-item');
        if (selectedAnnotationVids.includes(ann.vid)) {
            e.classList.add('iaa-focussed');
        }
        if (ann.comments?.find((c) => c.type === 'error')) {
            e.classList.add('iaa-marker-error');
        }
        e.textContent = ann.label || `[${ann.layer.name}]` || 'No label';
        if (ann.score && !ann.hideScore) {
            e.textContent += ` [${ann.score.toFixed(2)}]`;
        }
        e.style.color = bgToFgColor(ann.color || '#000000');
        e.style.backgroundColor = `${ann.color}`;
        e.addEventListener('click', (event) => this.onClick(event));
        e.addEventListener('mouseenter', (event) => this.addAnnotationHighlight(event));
        e.addEventListener('mouseleave', (event) => this.removeAnnotationHighight(event));
        return e;
    }

    private onClick(event: MouseEvent) {
        if (!(event.target instanceof Element)) return;

        const vid = event.target.getAttribute('data-iaa-id');
        if (!vid) return;

        // Only suggestions have a double-click action. The first click has already selected the annotation.
        if (event.detail > 1 && !isSuggestion(vid)) return;

        this.selectAnnotation(vid, { scrollTo: true });
    }

    private addAnnotationHighlight(event: MouseEvent) {
        if (!(event.target instanceof Element)) return;

        const vid = event.target.getAttribute('data-iaa-id');
        if (!vid) return;

        this.root.querySelectorAll(`[data-iaa-id="${vid}"]`).forEach((e) => {
            e.classList.add('iaa-hover');
        });
    }

    private removeAnnotationHighight(event: MouseEvent) {
        if (!(event.target instanceof Element)) return;

        this.root.querySelectorAll(`.iaa-hover`).forEach((e) => {
            e.classList.remove('iaa-hover');
        });
    }

    private addAnnotationPanel(panel: Element) {
        if (this.root) {
            this.root.appendChild(panel);
        } else {
            console.error(
                'Parent element of root element not found - cannot add visible annotations panel'
            );
        }
    }
}

/** Whether the node is part of a panel that lists the annotations of a section. */
export function isInSectionPanel(node: Node): boolean {
    return !!nodeToElement(node)?.closest('.iaa-visible-annotations-panel');
}

export function getTop(root) {
    if (root instanceof HTMLElement) {
        return root.offsetTop || 0;
    } else {
        const rootRect = root.getBoundingClientRect();
        return rootRect.top;
    }
}

export function getScrollY(root) {
    return (root.scrollTop || 0) - getTop(root);
}
