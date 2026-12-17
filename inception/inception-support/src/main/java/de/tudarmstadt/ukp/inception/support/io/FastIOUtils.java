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
package de.tudarmstadt.ukp.inception.support.io;

import static java.nio.ByteBuffer.allocateDirect;
import static java.nio.channels.Channels.newChannel;
import static java.nio.file.Files.deleteIfExists;
import static java.nio.file.Files.walk;
import static java.util.Comparator.reverseOrder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.Buffer;

public final class FastIOUtils
{
    private FastIOUtils()
    {
        // No instances
    }

    public static void delete(File aFile) throws IOException
    {
        try (var walk = walk(aFile.toPath())) {
            // Walk returns the paths depth-first. So we reverse in order to get files first and
            // then the directories containing them
            var i = walk.sorted(reverseOrder()).iterator();
            while (i.hasNext()) {
                deleteIfExists(i.next());
            }
        }
    }

    public static void copy(InputStream aIS, File aTargetFile) throws IOException
    {
        aTargetFile.getParentFile().mkdirs();

        try (var in = newChannel(aIS); var out = newChannel(new FileOutputStream(aTargetFile))) {
            final var buffer = allocateDirect(8192);
            while (in.read(buffer) != -1) {
                // Cast to buffer to permit code to run on Java 8.
                // See:
                // https://github.com/inception-project/inception/issues/1828#issuecomment-717047584
                ((Buffer) buffer).flip();
                out.write(buffer);
                buffer.compact();
            }
            // Cast to buffer to permit code to run on Java 8.
            // See:
            // https://github.com/inception-project/inception/issues/1828#issuecomment-717047584
            ((Buffer) buffer).flip();
            while (buffer.hasRemaining()) {
                out.write(buffer);
            }
        }
    }
}
