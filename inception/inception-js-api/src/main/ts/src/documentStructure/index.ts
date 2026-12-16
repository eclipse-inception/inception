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
// Re-export only TypeScript modules at the package barrel level. The Svelte
// components (DocumentStructureNavigator.svelte / DocumentStructureNode.svelte)
// must be deep-imported directly by their full subpath so that consumers of
// inception-js-api whose bundler is not configured for Svelte (e.g.
// inception-diam, inception-external-editor) are not forced to pull them in.
export type * from './DocumentStructureStrategy';
export type * from './DocumentStructureFactory';
export * from './DocumentStructureNavigatorUtils';
export * from './NoopDocumentStructure';
