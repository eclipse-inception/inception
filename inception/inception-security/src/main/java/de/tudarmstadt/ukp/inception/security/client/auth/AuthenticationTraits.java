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
package de.tudarmstadt.ukp.inception.security.client.auth;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonSubTypes.Type;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import de.tudarmstadt.ukp.inception.security.client.auth.apikey.ApiKeyAuthenticationTraits;
import de.tudarmstadt.ukp.inception.security.client.auth.basic.BasicAuthenticationTraits;
import de.tudarmstadt.ukp.inception.security.client.auth.header.HeaderAuthenticationTraits;
import de.tudarmstadt.ukp.inception.security.client.auth.oauth.OAuthClientCredentialsAuthenticationTraits;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({ //
        @Type(value = BasicAuthenticationTraits.class, //
                name = BasicAuthenticationTraits.TYPE_ID),
        @Type(value = ApiKeyAuthenticationTraits.class, //
                name = ApiKeyAuthenticationTraits.TYPE_ID),
        @Type(value = HeaderAuthenticationTraits.class, //
                name = HeaderAuthenticationTraits.TYPE_ID),
        @Type(value = OAuthClientCredentialsAuthenticationTraits.class, //
                name = OAuthClientCredentialsAuthenticationTraits.TYPE_ID) })
@JsonIgnoreProperties(ignoreUnknown = true)
public abstract class AuthenticationTraits
    implements Serializable
{
    private static final long serialVersionUID = 5358860222920519699L;

    /**
     * @return the authentication type. This is not serialized as a bean property - the "type"
     *         property in the JSON is contributed by the Jackson type resolution mechanism (see the
     *         JsonTypeInfo/JsonSubTypes annotations above). Declaring it as a bean property as well
     *         would make Jackson reject the class due to the conflicting property definitions.
     */
    @JsonIgnore
    public abstract AuthenticationType getType();
}
