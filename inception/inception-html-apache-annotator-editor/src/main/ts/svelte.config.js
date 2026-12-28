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

// Read by the Svelte plugin of vite.config.js for the tests; the bundle is configured in build.mjs.
// Not vitePreprocess as in other modules: it starts a Sass compiler process that it does not stop,
// which delays the end of a test run that compiles SCSS by 10 seconds.

import { sveltePreprocess } from 'svelte-preprocess';

export default {
  preprocess: sveltePreprocess({
    // Bootstrap still uses deprecated Sass features
    scss: { quietDeps: true, silenceDeprecations: ['import'] },
  }),
};
