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
import { AnnotatedText, Layer, Relation, Span } from '@inception-project/inception-js-api';
import type { Annotation, Offsets, VID } from '@inception-project/inception-js-api';
import { compareOffsets } from '@inception-project/inception-js-api';

export const ERROR_LABEL = '🔴';
export const INFO_LABEL = 'ℹ️';
export const WARN_LABEL = '⚠️';

export function renderDecorations(data: AnnotatedText, ann?: Annotation): string {
    if (!ann) return '';

    let label = '';

    for (const marker of data.annotationMarkers.get(ann.vid) || []) {
        if (marker.type === 'info') label += INFO_LABEL;
        if (marker.type === 'warn') label += WARN_LABEL;
        if (marker.type === 'error') label += ERROR_LABEL;
    }

    return label;
}

export function renderLabel(data: AnnotatedText, ann?: Annotation): string {
    if (!ann) return '';

    const maxLength = 300;

    let label = `${ann.label || `[${ann.layer.name}]`}`;

    label = label.replace(/\s+/g, ' ').trim();
    if (label.length > maxLength) {
        label = label.substring(0, maxLength).trim() + '…';
    }

    return label;
}

const LABEL_COLLATOR = new Intl.Collator(undefined, { usage: 'sort', sensitivity: 'variant' });

export function uniqueLayers(data: AnnotatedText): Layer[] {
    if (!data) return [];

    // Layers are de-duplicated by identity before sorting because several layers may share the
    // same name and would then not necessarily end up next to each other after sorting
    return Array.from(new Set(Array.from(data.annotations(), (ann) => ann.layer))).sort((a, b) =>
        LABEL_COLLATOR.compare(a.name, b.name)
    );
}

export function uniqueLabels(data: AnnotatedText): string[] {
    if (!data) return [];

    // Labels are de-duplicated before sorting because the collator may consider different
    // strings (e.g. differently normalized Unicode) equal and not keep identical ones adjacent
    return Array.from(
        new Set(Array.from(data.annotations(), (ann) => renderLabel(data, ann)))
    ).sort(LABEL_COLLATOR.compare);
}

export function uniqueOffsets(data: AnnotatedText): Offsets[] {
    if (!data) return [];

    const sortedOffsetsWithDuplicates = Array.from(
        data.spans.values(),
        (span) => span.offsets[0]
    ).sort(compareOffsets);

    const sortedOffsets: Offsets[] = [];
    for (let i = 0; i < sortedOffsetsWithDuplicates.length; i++) {
        if (
            i === 0 ||
            compareOffsets(sortedOffsetsWithDuplicates[i - 1], sortedOffsetsWithDuplicates[i]) !== 0
        ) {
            sortedOffsets.push(sortedOffsetsWithDuplicates[i]);
        }
    }

    // console.log(sortedSpanOffsets)
    return sortedOffsets;
}

export function groupBy<T>(data: Iterable<T>, keyMapper: (s: T) => string): Record<string, T[]> {
    if (!data) return {};

    const groupedSpans = {};
    for (const d of data) {
        const key = `${keyMapper(d)}`;
        if (groupedSpans[key] === undefined) {
            groupedSpans[key] = [];
        }
        groupedSpans[key].push(d);
    }

    return groupedSpans;
}

/**
 * Groups spans by label.
 *
 * @param data spans
 * @returns grouped spans
 */
export function groupSpansByLabel(data: AnnotatedText): Record<string, Span[]> {
    const groups = groupBy(data?.spans.values(), (s) => renderLabel(data, s));
    for (const items of Object.values(groups)) {
        items.sort(
            (a, b) => compareSpanText(data, a, b) || compareOffsets(a.offsets[0], b.offsets[0])
        );
    }
    return groups;
}

export function filterAnnotations(data: AnnotatedText, items: Annotation[], filter: string) {
    const normalizedFilter = filter.toLowerCase().replace(/\s+/g, ' ');

    if (!normalizedFilter) return items;

    return items.filter((item) => {
        if (item instanceof Relation) {
            return getCoveredText(data, item.arguments[0].target)
                .replace(/\s+/g, ' ')
                .toLowerCase()
                .includes(normalizedFilter);
        }
        if (item instanceof Span) {
            return getCoveredText(data, item)
                .replace(/\s+/g, ' ')
                .toLowerCase()
                .includes(normalizedFilter);
        }
        return false;
    });
}

export function getCoveredText(data: AnnotatedText, a: Span | undefined): string {
    if (a === undefined) return '';
    return data.text?.substring(a.offsets[0][0], a.offsets[0][1]) || '';
}

export function compareSpanText(data: AnnotatedText, a: Span, b: Span): number {
    const textA = data.text?.substring(a.offsets[0][0], a.offsets[0][1]) || '';
    const textB = data.text?.substring(b.offsets[0][0], b.offsets[0][1]) || '';

    return textA.localeCompare(textB);
}

/**
 * Groups relations by label.
 *
 * @param data relations
 * @returns grouped relations
 */
export function groupRelationsByLabel(data: AnnotatedText): Record<string, Relation[]> {
    const groups = groupBy(data?.relations.values(), (s) => renderLabel(data, s));
    for (const items of Object.values(groups)) {
        items.sort((a, b) =>
            compareOffsets(
                (a.arguments[0].target as Span).offsets[0],
                (b.arguments[0].target as Span).offsets[0]
            )
        );
    }
    return groups;
}

/**
 * Groups spans by position. The key in the returned map contains the start/end of the offset.
 *
 * @param data spans
 * @returns grouped spans
 */
export function groupSpansByPosition(data: AnnotatedText): Record<string, Span[]> {
    return groupBy(data?.spans.values(), (s) => `${s.offsets}`);
}

export function groupRelationsByPosition(data: AnnotatedText): Record<string, Relation[]> {
    return groupBy(data?.relations.values(), (r) => `${(r.arguments[0].target as Span).offsets}`);
}

export function groupRelationsBySource(data: AnnotatedText): Record<string, Relation[]> {
    return groupBy(data?.relations.values(), (r) => `${r.arguments[0].target?.vid}`);
}

export function highlightClasses(vid: VID, data: AnnotatedText): string {
    const classes: string[] = [];
    for (const marker of data.annotationMarkers.get(vid) || []) {
        classes.push(`marker-${marker.type}`);
    }
    return classes.join(' ');
}

export function debounce(func, delay: number) {
    let timeoutId;

    return function (...args) {
        clearTimeout(timeoutId);
        timeoutId = setTimeout(() => {
            func.apply(this, args);
        }, delay);
    };
}
