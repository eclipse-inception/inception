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
    DiamAjax,
    DiamSelectAnnotationOptions,
    VID,
} from '@inception-project/inception-js-api';
import {
    getInlineLabelClientRect,
    highlights,
    isPointInRect,
    isSuggestion,
    rangeClientRect,
} from './Utilities';
import { NO_LABEL } from './ApacheAnnotatorVisualizer.svelte';
import { createPopper, type Instance } from '@popperjs/core';

/**
 * How long to wait for a second click on a suggestion before accepting it.
 */
const DOUBLE_CLICK_DELAY_MS = 300;

/**
 * How the overlapping-annotation popup behaves:
 * - `mouse`: opened by clicking a stack of annotations. Each entry can be selected
 *   (click the label) or deleted (click the ❌), so both affordances are shown. For
 *   suggestions, this means accepting and rejecting. Double-clicking the label of a
 *   suggestion rejects it as well.
 * - `keyboard-select`: opened via the keyboard to pick an annotation to select. Only
 *   selection is offered (no ❌); activating an entry selects it.
 * - `keyboard-delete`: opened via the keyboard to pick an annotation to delete.
 *   Activating an entry deletes it and the entry is styled as destructive.
 * - `relation-target`: opened by a relation-creation drag that ended on a stack of
 *   several spans. Activating an entry resolves the
 *   pending pick callback with the chosen vid instead of selecting/deleting; dismissing
 *   the popup cancels the relation. No ❌ buttons.
 */
type PopupMode = 'mouse' | 'keyboard-select' | 'keyboard-delete' | 'relation-target' | 'context-menu';

export class ApacheAnnotatorSelector {
    private ajax: DiamAjax;
    private root: Element;

    private popup: Instance | undefined;
    private popupContent: HTMLElement | undefined;
    private popupAnchor: HTMLElement | undefined;

    // Keyboard navigation state for the overlapping-annotation popup
    private menuItems: HTMLElement[] = [];
    private activeIndex: number = -1;
    private focusFallback: HTMLElement | undefined;
    private popupKeydownHandler: ((e: KeyboardEvent) => void) | undefined;
    private popupMode: PopupMode = 'mouse';
    // In 'relation-target' mode, the drag controller's callback to resolve with the
    // chosen target vid. Cleared (without being called) when the popup is dismissed,
    // which the controller treats as a cancel.
    private pendingTargetPick: ((vid: VID) => void) | undefined;

    // The suggestion that was clicked and will be accepted unless a second click follows
    private pendingAccept:
        { vid: VID; options?: DiamSelectAnnotationOptions; timer: number } | undefined;

    // The suggestion that was just rejected by a double-click. It stays rendered until the server
    // has responded, so further clicks of the same sequence can still hit it.
    private justRejected: { vid: VID; until: number } | undefined;

    public constructor(element: Element, ajax: DiamAjax) {
        this.ajax = ajax;
        this.root = element;

        this.root.addEventListener('mousedown', (e) => this.onMouseDown(e));
    }

    /**
     * Select the annotation(s) at the given caret range. Intended for keyboard-driven
     * selection. If a single annotation covers the caret it is selected directly;
     * if multiple annotations overlap, a keyboard-navigable popup is shown so the user
     * can pick one. Returns true if there was at least one annotation at the caret.
     *
     * @param range a (typically collapsed) caret range inside the document
     * @param focusFallback element to return focus to if the popup is dismissed via Escape
     */
    public selectAtCaret(range: Range, focusFallback?: HTMLElement): boolean {
        return this.actionAtCaret(range, 'keyboard-select', focusFallback);
    }

    /**
     * Delete the annotation(s) at the given caret range. Intended for keyboard-driven
     * deletion. If a single annotation covers the caret it is deleted directly; if
     * multiple annotations overlap, a keyboard-navigable popup is shown so the user can
     * pick which one to delete. Returns true if there was at least one annotation at the
     * caret.
     *
     * @param range a (typically collapsed) caret range inside the document
     * @param focusFallback element to return focus to after deleting or when the popup is
     *     dismissed via Escape
     */
    public deleteAtCaret(range: Range, focusFallback?: HTMLElement): boolean {
        return this.actionAtCaret(range, 'keyboard-delete', focusFallback);
    }

    private actionAtCaret(
        range: Range,
        mode: 'keyboard-select' | 'keyboard-delete',
        focusFallback?: HTMLElement
    ): boolean {
        this.destroyPopup();

        const hls = highlights(range.startContainer);
        if (hls.length === 0) return false;

        if (hls.length === 1) {
            const vid = hls[0].getAttribute('data-iaa-id');
            if (!vid) return false;
            this.settlePendingAccept(vid);
            if (mode === 'keyboard-delete') {
                this.deleteOrReject(vid);
                focusFallback?.focus();
            } else {
                this.ajax.selectAnnotation(vid);
            }
            return true;
        }

        const rect = rangeClientRect(range);
        if (!rect) return false;

        this.focusFallback = focusFallback;
        this.createPopup(rect.left, rect.bottom, hls, true, mode);
        return true;
    }

    /**
     * Ask the user which of several overlapping spans is a relation's target. The popup
     * opens at the drop point; `onPick` fires with the chosen vid, or not at all if the
     * popup is dismissed (which the caller treats as a cancel). `hls` must already be deduplicated by vid.
     */
    public pickRelationTarget(
        clientX: number,
        clientY: number,
        hls: HTMLElement[],
        onPick: (vid: VID) => void
    ): void {
        this.destroyPopup();
        if (hls.length === 0) return;
        this.pendingTargetPick = onPick;
        this.createPopup(clientX, clientY, hls, true, 'relation-target');
    }

    public pickContextMenuTarget(
        clientX: number,
        clientY: number,
        hls: HTMLElement[],
        onPick: (vid: VID) => void
    ): void {
        this.destroyPopup();
        if (hls.length === 0) return;
        this.pendingTargetPick = onPick;
        this.createPopup(clientX, clientY, hls, false, 'context-menu');
    }

    private onMouseDown(event: Event): void {
        if (!this.isVisible()) {
            return;
        }

        if (event.target instanceof Node && this.popupContent?.contains(event.target as Node)) {
            return;
        }

        this.destroyPopup();
    }

    private destroyPopup() {
        if (!this.popup) return;

        if (this.popupContent && this.popupKeydownHandler) {
            this.popupContent.removeEventListener('keydown', this.popupKeydownHandler);
        }
        this.popup.destroy();
        this.popupContent?.remove();
        this.popupAnchor?.remove();
        this.popup = undefined;
        this.popupContent = undefined;
        this.popupAnchor = undefined;
        this.popupKeydownHandler = undefined;
        this.menuItems = [];
        this.activeIndex = -1;
        this.focusFallback = undefined;
        this.popupMode = 'mouse';
        this.pendingTargetPick = undefined;
    }

    public isVisible(): boolean {
        return this.popup !== undefined;
    }

    public showSelector(event: Event): void {
        const mouseEvent = event as MouseEvent;

        this.destroyPopup();

        const hls = event.target instanceof Node ? highlights(event.target) : [];
        if (hls.length === 0) return;

        if (
            hls.length === 1 ||
            isPointInRect(
                { x: mouseEvent.clientX, y: mouseEvent.clientY },
                getInlineLabelClientRect(hls[0])
            )
        ) {
            // No need to show selector if there is only a single annotation or if the user clicked on the
            // inline label
            const vid = hls[0].getAttribute('data-iaa-id');
            if (!vid) return;
            this.selectAnnotationOrAcceptSuggestion(vid);
            return;
        }

        this.createPopup(mouseEvent.clientX, mouseEvent.clientY, hls, false, 'mouse');
    }

    /**
     * Annotations are selected right away. A suggestion is accepted once no second click on it has
     * followed. If this is the second click, the suggestion is rejected instead. Any clicks that follow
     * right after that are ignored.
     */
    public selectAnnotationOrAcceptSuggestion(
        vid: VID,
        options?: DiamSelectAnnotationOptions
    ): void {
        if (this.pendingAccept?.vid === vid) {
            this.cancelPendingAccept();
            this.ignoreFurtherClicks(vid);
            this.rejectSuggestion(vid);
            return;
        }

        if (this.justRejected?.vid === vid && performance.now() < this.justRejected.until) {
            this.ignoreFurtherClicks(vid);
            return;
        }

        // The user has moved on, so there will be no second click on the previous suggestion
        this.acceptPendingSuggestion();

        if (isSuggestion(vid)) {
            this.scheduleAcceptSuggestion(vid, options);
        } else {
            this.selectAnnotation(vid, options);
        }
    }

    private scheduleAcceptSuggestion(vid: VID, options?: DiamSelectAnnotationOptions): void {
        const timer = window.setTimeout(
            () => this.acceptPendingSuggestion(),
            DOUBLE_CLICK_DELAY_MS
        );
        this.pendingAccept = { vid, options, timer };
    }

    private ignoreFurtherClicks(vid: VID): void {
        this.justRejected = { vid, until: performance.now() + DOUBLE_CLICK_DELAY_MS };
    }

    private selectAnnotation(vid: VID, options?: DiamSelectAnnotationOptions): void {
        this.destroyPopup();
        this.ajax.selectAnnotation(vid, options);
    }

    private rejectSuggestion(vid: VID): void {
        this.destroyPopup();
        this.ajax.triggerExtensionAction(vid);
    }

    /**
     * Accept a clicked suggestion without waiting any longer for a second click. To be called before
     * any other action, so that the server gets the requests in the order of the user's actions.
     */
    public acceptPendingSuggestion(): void {
        const pending = this.pendingAccept;
        if (!pending) return;

        this.cancelPendingAccept();
        // The server takes selecting a suggestion as accepting it
        this.selectAnnotation(pending.vid, pending.options);
    }

    /**
     * To be called before acting on the given annotation: the action replaces a pending accept of the
     * same suggestion, while a pending accept of another one is not held back any longer.
     */
    private settlePendingAccept(vid: VID): void {
        if (this.pendingAccept?.vid === vid) {
            this.cancelPendingAccept();
        } else {
            this.acceptPendingSuggestion();
        }
    }

    private cancelPendingAccept(): void {
        window.clearTimeout(this.pendingAccept?.timer);
        this.pendingAccept = undefined;
    }

    /**
     * Suggestions cannot be deleted, the server ignores that. They are rejected instead.
     */
    private deleteOrReject(vid: VID): void {
        if (isSuggestion(vid)) {
            this.rejectSuggestion(vid);
        } else {
            this.ajax.deleteAnnotation(vid);
        }
    }

    private createPopup(
        clientX: number,
        clientY: number,
        hls: HTMLElement[],
        focusForKeyboard: boolean,
        mode: PopupMode = 'mouse'
    ) {
        // Accepting closes the popup, so do not leave it to the timer
        this.acceptPendingSuggestion();

        this.popupMode = mode;

        this.popupAnchor = document.createElement('div');
        this.popupAnchor.style.position = 'absolute';
        this.popupAnchor.style.top = `${clientY + window.scrollY}px`;
        this.popupAnchor.style.left = `${clientX}px`;
        this.popupAnchor.style.pointerEvents = 'none';
        this.popupAnchor.style.visibility = 'hidden';
        this.root.ownerDocument.body.appendChild(this.popupAnchor);

        // The ❌ per-entry button is only offered for mouse interaction. In the
        // keyboard modes the popup does exactly one thing (select or delete), made
        // explicit by a header instead.
        const showDeleteButton = mode === 'mouse';

        this.popupContent = document.createElement('div');
        this.popupContent.classList.add('iaa-menu');
        // Signal delete intent so the active entry can be styled as destructive.
        if (mode === 'keyboard-delete') {
            this.popupContent.classList.add('iaa-menu-delete');
        }
        // Make the menu focusable so it can capture keyboard navigation keys.
        this.popupContent.tabIndex = -1;

        // Outside plain mouse mode, show a header indicating what activating an entry does.
        if (mode !== 'mouse') {
            const header = document.createElement('div');
            header.classList.add('iaa-menu-header');
            header.textContent =
                mode === 'keyboard-delete'
                    ? 'Delete…'
                    : mode === 'relation-target'
                      ? 'Relation target…'
                      : mode === 'context-menu'
                        ? 'Menu for…'
                        : 'Select…';
            this.popupContent.appendChild(header);
        }

        this.menuItems = [];
        for (const hl of hls) {
            const vid = hl.getAttribute('data-iaa-id');
            if (!vid) continue;

            const menuItem = document.createElement('div');
            menuItem.classList.add('iaa-menu-item');
            menuItem.dataset.vid = vid;

            const label = hl.getAttribute('data-iaa-label') || NO_LABEL;
            const labelArea = document.createElement('div');
            labelArea.classList.add('iaa-label');
            labelArea.textContent = label !== NO_LABEL ? label : 'no label';
            labelArea.style.cursor = 'pointer';
            // Activating an entry selects it, except in keyboard-delete mode where it
            // deletes it.
            labelArea.addEventListener('click', (e) => this.activateItem(e, vid));
            menuItem.appendChild(labelArea);

            if (showDeleteButton) {
                const deleteButton = document.createElement('a');
                deleteButton.classList.add('iaa-btn');
                deleteButton.textContent = '❌';
                deleteButton.addEventListener('click', (e) => this.onDeleteAnnotation(e, vid));
                menuItem.appendChild(deleteButton);
            }

            this.menuItems.push(menuItem);
            this.popupContent.appendChild(menuItem);
        }
        this.root.ownerDocument.body.appendChild(this.popupContent);

        this.popup = createPopper(this.popupAnchor, this.popupContent, { placement: 'top' });

        this.popupKeydownHandler = (e: KeyboardEvent) => this.onPopupKeyDown(e);
        this.popupContent.addEventListener('keydown', this.popupKeydownHandler);

        if (focusForKeyboard) {
            this.setActive(0);
            this.popupContent.focus();
        }
    }

    private setActive(index: number) {
        if (this.menuItems.length === 0) return;
        const n = this.menuItems.length;
        const next = ((index % n) + n) % n;
        this.menuItems.forEach((item, i) =>
            item.classList.toggle('iaa-menu-item-active', i === next)
        );
        this.activeIndex = next;
        this.menuItems[next].scrollIntoView({ block: 'nearest' });
    }

    private onPopupKeyDown(e: KeyboardEvent) {
        if (!this.popupContent) return;

        switch (e.key) {
            case 'ArrowDown':
                e.preventDefault();
                e.stopPropagation();
                this.setActive(this.activeIndex + 1);
                break;
            case 'ArrowUp':
                e.preventDefault();
                e.stopPropagation();
                this.setActive(this.activeIndex - 1);
                break;
            case 'Enter':
                e.preventDefault();
                e.stopPropagation();
                if (this.activeIndex >= 0) {
                    const vid = this.menuItems[this.activeIndex]?.dataset.vid;
                    if (vid) this.activateItem(e, vid);
                }
                break;
            case 'Escape': {
                e.preventDefault();
                e.stopPropagation();
                const fallback = this.focusFallback;
                this.destroyPopup();
                fallback?.focus();
                break;
            }
        }
    }

    /**
     * Perform the popup's primary action on an entry: delete in keyboard-delete mode,
     * resolve the relation-target pick in relation-target mode, otherwise select.
     */
    private activateItem(event: Event, id: VID) {
        if (this.popupMode === 'keyboard-delete') {
            this.onDeleteAnnotation(event, id);
        } else if (this.popupMode === 'relation-target' || this.popupMode === 'context-menu') {
            this.onPickTarget(event, id);
        } else {
            this.onSelectAnnotation(event, id);
        }
    }

    private onPickTarget(event: Event, id: VID) {
        event.stopPropagation();
        // Capture before destroyPopup() clears it: destroy first so the caller (e.g. the relation
        // controller's createRelationAnnotation) runs against a torn-down popup, then resolve.
        const pick = this.pendingTargetPick;
        this.destroyPopup();
        pick?.(id);
    }

    private onSelectAnnotation(event: Event, id: VID) {
        console.log(`Selecting annotation ${id}`);
        event.stopPropagation();
        if (event instanceof MouseEvent) {
            // Leaves the popup open for a second click on a suggestion
            this.selectAnnotationOrAcceptSuggestion(id);
            return;
        }
        this.selectAnnotation(id);
    }

    private onDeleteAnnotation(event: Event, id: VID) {
        console.log(`Deleting annotation ${id}`);
        event.stopPropagation();
        // Capture before destroyPopup() clears it: after a keyboard-driven delete we
        // return focus to the document so the user can keep annotating without the
        // mouse. For mouse-driven deletes (no fallback) this is a no-op.
        const fallback = this.focusFallback;
        this.settlePendingAccept(id);
        this.destroyPopup();
        this.deleteOrReject(id);
        fallback?.focus();
    }

    destroy(): void {
        this.cancelPendingAccept();
        this.destroyPopup();
    }
}
