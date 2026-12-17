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

import java.io.IOException;

import de.tudarmstadt.ukp.inception.recommendation.imls.elg.model.ElgUserInfoResponse;
import de.tudarmstadt.ukp.inception.security.client.auth.oauth.OAuthAccessTokenResponse;
import de.tudarmstadt.ukp.inception.security.client.auth.oauth.OAuthSession;

public interface ElgAuthenticationClient
{
    String getCodeUrl();

    OAuthAccessTokenResponse getToken(String aCode) throws IOException;

    OAuthAccessTokenResponse refreshToken(String aRefreshToken) throws IOException;

    ElgUserInfoResponse getUserInfo(String aAccessToken) throws IOException;

    boolean refreshSessionIfNecessary(OAuthSession aSession) throws IOException;

    boolean requiresRefresh(OAuthSession aSession);

    boolean requiresSignIn(OAuthSession aSession);
}
