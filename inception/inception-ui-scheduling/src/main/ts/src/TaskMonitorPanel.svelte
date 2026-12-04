<script lang="ts">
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

    import type { MTaskStateUpdate } from './MTaskStateUpdate';
    import { onMount, onDestroy } from 'svelte';
    import { Client, Stomp } from '@stomp/stompjs';
    import type { IFrame } from '@stomp/stompjs';

    interface Props {
        csrfToken: string;
        endpointUrl: string; // should this be full http://... url
        wsEndpointUrl: string; // should this be full ws://... url
        taskStatusTopic: string;
        taskUpdatesTopic: string;
        tasks?: MTaskStateUpdate[];
        connected?: boolean;
        popupMode?: boolean;
        showFinishedTasks?: boolean;
        typePattern?: string;
    }

    let {
        csrfToken,
        endpointUrl,
        wsEndpointUrl,
        taskStatusTopic,
        taskUpdatesTopic,
        tasks = $bindable([]),
        connected = $bindable(false),
        popupMode = true,
        showFinishedTasks = true,
        typePattern = null,
    }: Props = $props();

    let socket: WebSocket = null;
    let stompClient: Client = null;
    let connectionError = null;
    let popupOpen = $state(false);

    export function connect(): void {
        if (connected) {
            return;
        }

        let protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
        let wsEndpoint = new URL(wsEndpointUrl);
        wsEndpoint.protocol = protocol;

        stompClient = Stomp.over(() => (socket = new WebSocket(wsEndpoint.toString())));
        stompClient.debug = () => {}; // Disable debug logging of all messages
        stompClient.connectHeaders = { 'X-CSRF-TOKEN': csrfToken };

        stompClient.onConnect = () => {
            connected = true;
            stompClient.subscribe('/user/queue/errors', function (msg) {
                console.error('Websocket server error: ' + JSON.stringify(msg.body));
            });
            stompClient.subscribe(taskStatusTopic, function (msg) {
                tasks = JSON.parse(msg.body) || [];
                if (!showFinishedTasks) {
                    tasks = tasks.filter(
                        (e, i) => e.state === 'NOT_STARTED' || e.state === 'RUNNING'
                    );
                }
            });
            stompClient.subscribe(taskUpdatesTopic, function (msg) {
                var msgBody = JSON.parse(msg.body) as MTaskStateUpdate;

                // console.log(msgBody)

                if (typePattern && msgBody.type && !msgBody.type.match(typePattern)) {
                    return;
                }

                var index = tasks.findIndex((item) => item.id === msgBody.id);
                if (index === -1) {
                    if (!msgBody.removed) {
                        tasks = [msgBody, ...tasks];
                    }
                } else {
                    if (!msgBody.removed) {
                        tasks = tasks.map((e, i) => (i !== index ? e : msgBody));
                    } else {
                        tasks = tasks.filter((e, i) => i !== index);
                    }
                }
            });
        };

        stompClient.onStompError = handleBrokerError;

        stompClient.activate();
    }

    export function disconnect() {
        stompClient.deactivate();
        socket.close();
        connected = false;
    }

    function handleBrokerError(receipt: IFrame) {
        console.log('Broker reported error: ' + receipt.headers.message);
        console.log('Additional details: ' + receipt.body);
    }

    export function closeMessages(item): void {
        item.messages = null;
    }

    function cancelTask(item) {
        console.log('Canceling task ' + item.id);
        fetch(endpointUrl + '/tasks/' + item.id + '/cancel', {
            headers: {
                'X-CSRF-TOKEN': csrfToken,
            },
            method: 'POST',
        });
    }

    function acknowledgeResult(item) {
        console.log('Acknowledging task result ' + item.id);
        fetch(endpointUrl + '/tasks/' + item.id + '/acknowledge', {
            headers: {
                'X-CSRF-TOKEN': csrfToken,
            },
            method: 'POST',
        });
    }

    async function downloadLog(item, ev?: MouseEvent) {
        if (!endpointUrl) {
            return;
        }

        const url = endpointUrl + '/tasks/' + item.id + '/log';

        // Default format: plain text. Ctrl = raw JSON, Alt = JSONL (newline-delimited JSON)
        let format: 'text' | 'json' | 'jsonl' = 'text';
        if (ev && ev.ctrlKey) {
            format = 'json';
        } else if (ev && ev.altKey) {
            format = 'jsonl';
        }

        try {
            const resp = await fetch(url, {
                headers: { 'X-CSRF-TOKEN': csrfToken },
                credentials: 'same-origin',
            });

            if (!resp.ok) {
                console.error('Failed to fetch task log: ' + resp.status);
                return;
            }

            const data = await resp.json();

            let content: string;
            let filename: string;
            let mime = 'text/plain';

            if (format === 'json') {
                content = JSON.stringify(data, null, 2);
                filename = `task-${item.id}-log.json`;
                mime = 'application/json';
            } else if (format === 'jsonl') {
                const lines = data.map((m) =>
                    JSON.stringify({ level: m.level, message: m.message, source: m.source })
                );
                content = lines.join('\n');
                filename = `task-${item.id}-log.jsonl`;
                mime = 'application/x-ndjson';
            } else {
                // Plain text: include source if present
                content = data
                    .map((m) => {
                        const src = m.source ? `[${m.source}] ` : '';
                        return `[${m.level}] ${src}${m.message}`;
                    })
                    .join('\n');

                filename = `task-${item.id}.log`;
                mime = 'text/plain';
            }

            const blob = new Blob([content], { type: mime });
            const link = document.createElement('a');
            link.href = URL.createObjectURL(blob);
            link.download = filename;
            document.body.appendChild(link);
            link.click();
            link.remove();
            URL.revokeObjectURL(link.href);
        } catch (e) {
            console.error('Error downloading task log', e);
        }
    }

    onMount(async () => {
        connect();
    });

    onDestroy(async () => {
        disconnect();
    });
</script>

{#if popupMode}
    <!-- svelte-ignore a11y_click_events_have_key_events -->
    <div class="ms-3 float-start" onclick={() => (popupOpen = !popupOpen)}>
        <!-- svelte-ignore a11y_missing_attribute -->
        <a role="button" tabindex="0" title="Background tasks">
            {#if tasks?.find((t) => t.state === 'RUNNING')}
                <div class="spinner-border spinner-border-sm" role="status"></div>
                Processing...
            {:else if tasks?.length > 0}
                <i class="far fa-dot-circle"></i>
                Idle
            {:else}
                <i class="far fa-circle"></i>
                Idle
            {/if}
        </a>
    </div>
{/if}
<div
    class:d-flex={!popupMode || popupOpen}
    class:flex-grow-1={!popupMode}
    class:d-none={popupMode && !popupOpen}
    class:popup={popupMode}
    class:border={popupMode}
    class:rounded-3={popupMode}
    class:bg-body={popupMode}
    class:shadow={popupMode}
>
    <div class:popup-body={popupMode} class="flex-grow-1 d-flex">
        {#if connectionError}
            <div class="flex-content flex-h-container no-data-notice">
                {connectionError}
            </div>
        {/if}
        {#if !connected}
            <div class="flex-content flex-h-container no-data-notice">Connecting...</div>
        {/if}
        {#if connected && !tasks?.length}
            <div class="flex-content flex-h-container no-data-notice">No background tasks.</div>
        {/if}
        {#if tasks?.length}
            <ul class="list-group list-group-flush flex-grow-1">
                <!-- Keyed by position, not by id: the initial task list can contain a task twice while it is queued in the executor and already registered as running -->
                {#each tasks as item, i (i)}
                    <li class="list-group-item py-1 px-3">
                        <div class="d-flex w-100 justify-content-between align-items-center">
                            {item.title}
                            <span class="d-flex">
                                {#if item.state === 'FAILED'}
                                    <i class="text-danger fas fa-exclamation-triangle"></i>
                                {:else if item.state === 'CANCELLED'}
                                    <i class="text-secondary fas fa-ban"></i>
                                {:else if item.state === 'RUNNING'}
                                    <div
                                        class="spinner spinner-border spinner-border-sm flex-shrink-0"
                                        role="status"
                                    ></div>
                                {:else if item.state === 'COMPLETED'}
                                    <i class="text-success fas fa-check-circle"></i>
                                {/if}
                                {#if endpointUrl}
                                    <!-- svelte-ignore a11y_click_events_have_key_events -->
                                    <i
                                        class="fa-solid fa-scroll ms-2 text-secondary align-content-center"
                                        style="cursor: pointer;"
                                        title="Download log (Ctrl: JSON, Alt: JSONL)"
                                        onclick={(e) => downloadLog(item, e)}
                                    ></i>
                                {/if}
                                {#if endpointUrl && item.state !== 'RUNNING' && item.state !== 'NOT_STARTED'}
                                    <!-- svelte-ignore a11y_click_events_have_key_events -->
                                    <i
                                        class="fas fa-times-circle ms-2 text-secondary align-content-center"
                                        style="cursor: pointer;"
                                        onclick={() => acknowledgeResult(item)}
                                    ></i>
                                {/if}
                                {#if item.state === 'RUNNING' || item.state === 'NOT_STARTED'}
                                    {#if item.cancellable && endpointUrl}
                                        <!-- svelte-ignore a11y_click_events_have_key_events -->
                                        <i
                                            class="far fa-stop-circle ms-3 text-secondary align-content-center"
                                            style="cursor: pointer;"
                                            onclick={() => cancelTask(item)}
                                        ></i>
                                    {/if}
                                {/if}
                            </span>
                        </div>
                        {#if item.state === 'RUNNING' || item.state === 'NOT_STARTED'}
                            {#each item.progresses as progress, j (j)}
                                <div class="d-flex flex-row">
                                    {#if progress.maxProgress}
                                        <progress
                                            max={progress.maxProgress}
                                            value={progress.progress}
                                            class="flex-grow-1"
                                        ></progress>
                                    {:else}
                                        <progress class="flex-grow-1"></progress>
                                    {/if}
                                </div>
                                {#if progress.unit}
                                    <div class="text-muted small fw-light">
                                        {progress.progress} / {progress.maxProgress}
                                        {progress.unit}
                                    </div>
                                {/if}
                            {/each}
                        {/if}
                        {#if item.statusMessage}
                            <div class="text-muted small">
                                {#if item.statusMessage.level === 'ERROR'}
                                    <i class="text-danger fas fa-exclamation-triangle"></i>
                                {:else if item.statusMessage.level === 'WARN'}
                                    <i class="text-warning fas fa-exclamation-triangle"></i>
                                {/if}
                                {item.statusMessage.message}
                            </div>
                        {/if}
                    </li>
                {/each}
            </ul>
        {/if}
    </div>
</div>

<style lang="scss">
    .popup {
        --bs-bg-opacity: 0.9;
        position: fixed;
        bottom: 32px;
        left: 16px;
        height: 200px;
        min-height: 200px;
        max-height: 200px;
        width: 400px;
        min-width: 400px;
        max-width: 400px;
        overflow: hidden;
    }

    .popup-body {
        text-align: initial;
        overflow-y: auto;
    }
</style>
