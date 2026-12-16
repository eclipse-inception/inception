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
package de.tudarmstadt.ukp.inception.app.config;

import java.io.PrintStream;

import org.springframework.boot.Banner;
import org.springframework.boot.ansi.AnsiColor;
import org.springframework.boot.ansi.AnsiOutput;
import org.springframework.boot.ansi.AnsiStyle;
import org.springframework.core.env.Environment;

import de.tudarmstadt.ukp.inception.support.SettingsUtil;

public class InceptionBanner
    implements Banner
{
    private static final String[] BANNER = { "",
            "  _____    __  ___   __     __________  ___    __ ",
            "  \\_   \\/\\ \\ \\/ __\\ /__\\ __/__   \\_   \\/___\\/\\ \\ \\",
            "   / /\\/  \\/ / /   /_\\| '_ \\ / /\\// /\\//  //  \\/ /",
            "/\\/ /_/ /\\  / /___//__| |_) / //\\/ /_/ \\_// /\\  / ",
            "\\____/\\_\\ \\/\\____/\\__/| .__/\\/ \\____/\\___/\\_\\ \\/  ",
            "                      |_|                         " };

    @Override
    public void printBanner(Environment environment, Class<?> sourceClass, PrintStream printStream)
    {
        for (String line : BANNER) {
            printStream.println(line);
        }
        String version = SettingsUtil.getVersionString();
        printStream.println(AnsiOutput.toString(AnsiColor.GREEN, AnsiStyle.FAINT, version));
        printStream.println();
    }
}
