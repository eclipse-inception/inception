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
import esbuild from 'esbuild'
import yargs from 'yargs/yargs'
import { hideBin } from 'yargs/helpers'
import { sassPlugin } from 'esbuild-sass-plugin'
import fs from 'fs-extra'

const argv = yargs(hideBin(process.argv)).argv

const dev = Boolean(argv.live || argv.once)

const packagePath = 'de/tudarmstadt/ukp/inception/io/tei'

let outbase = `../../../target/js/${packagePath}`
if (dev) {
  outbase = `../../../target/classes/${packagePath}`
}

const cssBuild = {
  entryPoints: ['src/TeiXmlDocument.scss'],
  outfile: `${outbase}/TeiXmlDocument.min.css`,
  bundle: true,
  sourcemap: true,
  minify: !dev,
  target: 'es2022',
  loader: { '.ts': 'ts' },
  logLevel: 'info',
  plugins: [sassPlugin()]
}

const jsBuild = {
  entryPoints: ['src/main.ts'],
  outfile: `${outbase}/TeiDocumentStructure.min.js`,
  bundle: true,
  sourcemap: true,
  minify: !dev,
  target: 'es2022',
  loader: { '.ts': 'ts' },
  logLevel: 'info'
}

fs.mkdirsSync(`${outbase}`)
if (!dev) {
  fs.emptyDirSync(outbase)
}

if (argv.live) {
  const cssCtx = await esbuild.context(cssBuild)
  const jsCtx = await esbuild.context(jsBuild)
  await Promise.all([cssCtx.watch(), jsCtx.watch()])
} else {
  await esbuild.build(cssBuild)
  await esbuild.build(jsBuild)
}
