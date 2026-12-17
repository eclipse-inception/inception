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
const fs = require('fs');
const sass = require('sass');

const target = '../../../target/js/de/tudarmstadt/ukp/inception/bootstrap/';

if (!fs.existsSync(target)) {
  fs.mkdirSync(target, { recursive: true });
}

const compressedResult = sass.compile('bootstrap/bootstrap.scss', {
  loadPaths: ['node_modules'],
  sourceMap: true,
  style: 'compressed',
});
fs.writeFileSync(target + '/inception-bootstrap.min.css', compressedResult.css);
fs.writeFileSync(
  target + '/inception-bootstrap.min.css.map',
  JSON.stringify(compressedResult.sourceMap)
);

const result = sass.compile('bootstrap/bootstrap.scss', {
  loadPaths: ['node_modules'],
});
fs.writeFileSync(target + '/inception-bootstrap.css', result.css);

fs.copyFileSync(
  'node_modules/bootstrap/dist/js/bootstrap.bundle.js',
  target + '/bootstrap.bundle.js'
);
fs.copyFileSync(
  'node_modules/bootstrap/dist/js/bootstrap.bundle.js.map',
  target + '/bootstrap.bundle.js.map'
);
fs.copyFileSync(
  'node_modules/bootstrap/dist/js/bootstrap.bundle.min.js',
  target + '/bootstrap.bundle.min.js'
);
fs.copyFileSync(
  'node_modules/bootstrap/dist/js/bootstrap.bundle.min.js.map',
  target + '/bootstrap.bundle.min.js.map'
);
