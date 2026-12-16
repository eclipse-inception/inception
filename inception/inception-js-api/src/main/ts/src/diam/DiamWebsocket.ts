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
import { type frameCallbackType } from '@stomp/stompjs';

/**
 * This callback will accept the annotation data.
 */
export declare type dataCallback = (data: any) => void;

export interface DiamWebsocketConnectOptions {
    url: string;
    csrfToken: string;
}

export interface DiamWebsocketSubscribeOptions {
    /**
     * List of additional extensions that should be enabled for this subscription.
     */
    enableExtensions?: string[];
    format?: string;
}

export interface DiamWebsocket {
    connect(options: string | DiamWebsocketConnectOptions): void;

    onConnect: frameCallbackType;

    disconnect(): void;

    subscribeToViewport(
        viewportTopic: string,
        callback: dataCallback,
        options?: DiamWebsocketSubscribeOptions
    ): void;

    unsubscribeFromViewport(): void;
}
