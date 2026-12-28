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

// Extends the shared vite.config.js (a managed copy, see there) with a second test project that
// runs *.browser.test.ts in a real Chromium, for tests that need real layout. Everything else
// stays on jsdom.

import { configDefaults, defineConfig, mergeConfig } from 'vitest/config';
import { playwright } from '@vitest/browser-playwright';
import viteConfig from './vite.config.js';

const BROWSER_TESTS = 'src/**/*.browser.test.ts';

export default defineConfig((env) =>
  mergeConfig(viteConfig(env), {
    resolve: {
      // Stylesheets import from packages as `~package/...`, which the sass plugin of the bundle
      // resolves but Vite does not
      alias: [{ find: /^~/, replacement: '' }],
    },
    css: {
      // Bootstrap still uses deprecated Sass features
      preprocessorOptions: {
        scss: { quietDeps: true, silenceDeprecations: ['import'] },
      },
    },
    test: {
      projects: [
        {
          extends: true,
          test: {
            name: 'jsdom',
            exclude: [...configDefaults.exclude, BROWSER_TESTS],
          },
        },
        {
          extends: true,
          test: {
            name: 'browser',
            include: [BROWSER_TESTS],
            browser: {
              enabled: true,
              headless: true,
              provider: playwright(),
              instances: [{ browser: 'chromium' }],
            },
          },
        },
      ],
    },
  })
);
