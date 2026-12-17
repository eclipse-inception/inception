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
package de.tudarmstadt.ukp.inception.recommendation.imls.elg.client;

import static java.lang.String.format;
import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;

import org.springframework.http.HttpHeaders;

import de.tudarmstadt.ukp.inception.recommendation.imls.elg.model.ElgResponseContainer;
import de.tudarmstadt.ukp.inception.recommendation.imls.elg.model.ElgServiceResponse;
import de.tudarmstadt.ukp.inception.support.http.HttpClientImplBase;

public class ElgServiceClientImpl
    extends HttpClientImplBase
    implements ElgServiceClient
{
    public ElgServiceClientImpl()
    {
        super();
    }

    public ElgServiceClientImpl(HttpClient aClient)
    {
        super(aClient);
    }

    @Override
    public ElgServiceResponse invokeService(String aServiceSync, String aToken, String aText)
        throws IOException
    {
        HttpRequest request = HttpRequest.newBuilder() //
                .uri(URI.create(aServiceSync)) //
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + aToken) //
                .header(HttpHeaders.CONTENT_TYPE, "text/plain")
                .POST(BodyPublishers.ofString(aText, UTF_8)) //
                .build();

        HttpResponse<String> response = sendRequest(request);

        // If the response indicates that the request was not successful,
        // then it does not make sense to go on and try to decode the XMI
        if (response.statusCode() >= HTTP_BAD_REQUEST) {
            String responseBody = getResponseBody(response);
            String msg = format("Request was not successful: [%d] - [%s]", response.statusCode(),
                    responseBody);
            throw new IOException(msg);
        }

        return deserializeResponse(response, ElgResponseContainer.class).getResponse();
    }
}
