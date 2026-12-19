<!--
  Copyright (c) Contributors to the Eclipse Foundation

  See the NOTICE file(s) distributed with this work for additional
  information regarding copyright ownership.

  Licensed under the Apache License, Version 2.0 (the "License");
  you may not use this file except in compliance with the License.
  You may obtain a copy of the License at

  http://www.apache.org/licenses/LICENSE-2.0

  Unless required by applicable law or agreed to in writing, software
  distributed under the License is distributed on an "AS IS" BASIS,
  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
  See the License for the specific language governing permissions and
  limitations under the License.

  SPDX-License-Identifier: Apache-2.0
-->
<script lang="ts">
    import { run } from 'svelte/legacy';
    import { AnnotatedText, Span } from "@inception-project/inception-js-api";

    interface Props {
        data: AnnotatedText;
        span: Span;
    }

    let { data, span }: Props = $props();

    const maxLength = 100
    const showTextAfter = true // Experimental

    let begin : number = $state()
    let end : number = $state()
    let text : string = $state()
    let textAfter : string = $state()

    run(() => {
        begin = span.offsets[0][0]
        end = span.offsets[0][1]
        let rawText = data.text.substring(begin, end).replace(/\s+/g, ' ')
        
        let trimmedText = rawText.trimEnd()
        text = trimmedText
        
        if (showTextAfter && trimmedText.length < maxLength) {
            let rawTextAfter = data.text.substring(end, end + maxLength - trimmedText.length).replace(/\s+/g, ' ')
            let trimmedTextAfter = rawTextAfter.trimStart()
            if (rawText.length > trimmedText.length || rawTextAfter.length > trimmedTextAfter.length) {
                trimmedTextAfter = ' ' + trimmedTextAfter
            }
            textAfter = trimmedTextAfter.trimEnd()
        }
        else {
            textAfter = ''
        }
    });
</script>

<div class="span-text">
{#if text.length === 0}
    <span class="text-muted">(empty)</span>
{:else if text.length > maxLength}
    <!-- The AnnotationDetailPopOver displays the text now provided that the lazy detail provider
         of the span layer sends it. - title="{text.substring(0,1000)}" -->
    <span>{text.substring(0, 50)}</span>
    <span class="text-muted trailing-text">…</span>
{:else}
    <span style="overflow-wrap: normal;">{text}</span>{#if textAfter.length > 0}<span class="text-muted trailing-text">{textAfter}</span>{/if}
{/if}
</div>

<style lang="scss">
    // The text takes the space next to the labels and shows at most three lines
    .span-text {
        flex: 1 1 0;
        min-width: 0;
        display: -webkit-box;
        -webkit-box-orient: vertical;
        -webkit-line-clamp: 3;
        line-clamp: 3;
        overflow: hidden;
    }

    .trailing-text {
        font-weight: lighter;
        width: 0px;
        display: inline-block;
        white-space: nowrap;
        white-space-collapse: preserve;
    }
</style>
