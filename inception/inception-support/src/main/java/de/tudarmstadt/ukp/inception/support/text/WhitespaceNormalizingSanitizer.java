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
package de.tudarmstadt.ukp.inception.support.text;

public class WhitespaceNormalizingSanitizer
    implements KeySanitizer
{
    private final boolean ignoreCase;

    private boolean lastWasWhitespace = true;

    public WhitespaceNormalizingSanitizer()
    {
        this(false);
    }

    public WhitespaceNormalizingSanitizer(boolean aIgnoreCase)
    {
        ignoreCase = aIgnoreCase;
    }

    @Override
    public char map(char aChar)
    {
        boolean currentIsWhitespace = Character.isWhitespace(aChar);

        if (lastWasWhitespace && currentIsWhitespace) {
            return SKIP_CHAR;
        }

        char result = currentIsWhitespace && aChar != ' ' ? ' ' : aChar;
        lastWasWhitespace = currentIsWhitespace;

        if (ignoreCase) {
            // Map each character individually to keep the length of the text unchanged (unlike
            // String.toLowerCase). Going through upper case first also maps characters that have
            // multiple lower case forms (e.g. Greek final sigma) to the same one.
            result = Character.toLowerCase(Character.toUpperCase(result));
        }

        return result;
    }

    public static KeySanitizerFactory factory()
    {
        return factory(false);
    }

    public static KeySanitizerFactory factory(boolean aIgnoreCase)
    {
        return () -> new WhitespaceNormalizingSanitizer(aIgnoreCase);
    }
}
