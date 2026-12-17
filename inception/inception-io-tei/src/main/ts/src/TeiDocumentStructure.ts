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
import type { DocumentStructureStrategy } from '@inception-project/inception-js-api';

/**
 * Document structure strategy for TEI XML.
 *
 * TEI uses <div> elements as the section container and <head> as their
 * (optional) title. Divs nest naturally to express document hierarchy, so no
 * preprocessing is needed -- the navigator can build the outline directly
 * from DOM containment.
 *
 * Divs without a direct <head> child are skipped by the navigator (since
 * extractTitle returns undefined), which avoids polluting the outline with
 * structural divs that don't carry a meaningful heading.
 */
export class TeiDocumentStructure implements DocumentStructureStrategy {
    readonly sectionSelector = 'div';

    preprocess(): void {
        // TEI already has explicit nested section structure -- no DOM rewrite needed.
    }

    extractTitle(section: Element): string | undefined {
        const head = section.querySelector(':scope > head');
        const text = head?.textContent?.trim();
        return text || undefined;
    }

    scrollTarget(section: Element): Element {
        return section.querySelector(':scope > head') ?? section;
    }

    extractKey(section: Element): string | undefined {
        // If there is an xml:id, we use that.
        const xmlId =
            section.getAttributeNS('http://www.w3.org/XML/1998/namespace', 'id') ??
            section.getAttribute('xml:id');
        if (xmlId) {
            return xmlId;
        }

        // Otherwise we try to derive a key from the @n attributes of this section and its ancestors.
        return this.nPath(section);
    }

    private nPath(section: Element): string | undefined {
        const segments: string[] = [];
        // TEI uses <div> for sections; we walk the <div> chain to build a unique path of @n values.
        // If any <div> lacks @n, the path is incomplete and we return undefined.
        let current: Element | null = section;
        while (current && current.localName === 'div') {
            const n = current.getAttribute('n');
            if (!n) {
                return undefined;
            }
            segments.unshift(n);
            current = current.parentElement;
        }
        return segments.length ? segments.join('/') : undefined;
    }
}
