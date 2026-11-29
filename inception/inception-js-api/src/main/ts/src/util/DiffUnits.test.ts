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
import { describe, expect, it } from 'vitest';
import { enumerateDiffUnits } from './DiffUnits';

function units(html: string, ignoreSelector?: string) {
    const root = document.createElement('div');
    root.innerHTML = html;
    document.body.appendChild(root);
    try {
        return {
            units: enumerateDiffUnits(root, ignoreSelector).map((u) => u.text),
            all: enumerateDiffUnits(root, ignoreSelector),
            text: root.textContent ?? '',
        };
    } finally {
        root.remove();
    }
}

describe('enumerateDiffUnits', () => {
    it('finds flat paragraphs', () => {
        expect(units('<p>one</p><p>two</p>').units).toEqual(['one', 'two']);
    });

    it('takes the innermost block of nested blocks', () => {
        expect(units('<div><div><p>one</p></div></div>').units).toEqual(['one']);
    });

    it('keeps text outside of leaf blocks as units of their own', () => {
        expect(units('<div>intro<p>one</p>middle<p>two</p>outro</div>').units).toEqual([
            'intro',
            'one',
            'middle',
            'two',
            'outro',
        ]);
    });

    it('drops units with only whitespace', () => {
        expect(units('<p>one</p>\n  \n<p>two</p>').units).toEqual(['one', 'two']);
    });

    it('splits a table into rows', () => {
        const result = units(
            '<table><tbody><tr><td>a</td><td>b</td></tr><tr><td>c</td></tr></tbody></table>'
        );
        expect(result.units).toEqual(['ab', 'c']);
    });

    it('keeps inline markup inside of its block', () => {
        expect(units('<p>a <b>bold</b> word</p>').units).toEqual(['a bold word']);
    });

    it('does not treat ignored elements as content, but counts them in the offsets', () => {
        const result = units('<p>one</p><div class="overlay">x</div><p>two</p>', '.overlay');
        expect(result.units).toEqual(['one', 'two']);
        expect(result.all[1].start).toBe(4);
    });

    it('does not treat hidden elements as content, but counts them in the offsets', () => {
        const result = units(
            '<p>one</p><div style="display: none">hidden</div><p>two</p>' +
                '<div style="display: none"><p>hidden block</p></div><p>three</p>' +
                '<p>four <span style="display: none">hidden inline</span>words</p>'
        );
        expect(result.units).toEqual([
            'one',
            'two',
            'three',
            'four ' + ' '.repeat('hidden inline'.length) + 'words',
        ]);
        expect(result.all[1].start).toBe('onehidden'.length);
    });

    it('reports offsets matching the text', () => {
        const { all, text } = units('<div>intro<p>one</p><ul><li>two</li></ul></div>');
        for (const unit of all) {
            expect(text.substring(unit.start, unit.end)).toBe(unit.text);
        }
    });

    it('covers an empty document', () => {
        expect(units('').units).toEqual([]);
    });
});
