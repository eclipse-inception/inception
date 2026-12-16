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
import type { DocumentStructureStrategy } from './DocumentStructureStrategy';

/**
 * Factory for a {@link DocumentStructureStrategy}. Format-side adapter
 * scripts expose an instance of this on a globally reachable name; the
 * editor evaluates the expression in {@code AnnotationEditorProperties#documentStructureFactory}
 * to obtain the factory and then calls {@link #create} for each editor
 * initialization.
 *
 * Mirrors the {@code editorFactory} convention used for AnnotationEditorFactory:
 * the eval result IS the factory, and the framework invokes its methods.
 */
export interface DocumentStructureFactory {
    create(): DocumentStructureStrategy;
}
