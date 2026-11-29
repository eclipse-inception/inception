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
import { mount, unmount } from 'svelte';
import DiffAlignmentStrip from './DiffAlignmentStrip.svelte';

export default class DiffAlignmentStripFactory {
    private instance: ReturnType<typeof mount> | null;

    constructor(args: { target: Element; props: any }) {
        this.instance = mount(DiffAlignmentStrip, { target: args.target, props: args.props });
    }

    $destroy() {
        if (this.instance) {
            unmount(this.instance);
            this.instance = null;
        }
    }
}
