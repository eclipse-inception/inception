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
package de.tudarmstadt.ukp.inception.support.io;

import static java.lang.Thread.State.BLOCKED;
import static java.lang.Thread.State.TERMINATED;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.io.IOException;
import java.net.URL;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Timeout(value = 30, unit = SECONDS)
class WatchedResourceFileTest
{
    private static final String CONTENT = "content";

    static Stream<Named<URL>> resources()
    {
        return Stream.of( //
                Named.of("in a folder",
                        WatchedResourceFileTest.class.getResource("WatchedResourceFileTest.class")), //
                Named.of("in a JAR", Test.class.getResource("Test.class")));
    }

    @ParameterizedTest
    @MethodSource("resources")
    void givesContentToRequestArrivingWhileResourceIsBeingLoaded(URL aResource) throws Exception
    {
        var loading = new CountDownLatch(1);
        var finishLoading = new Semaphore(0);
        var sut = new WatchedResourceFile<>(aResource, is -> {
            loading.countDown();
            finishLoading.acquireUninterruptibly();
            return CONTENT;
        });

        var firstRequest = new FutureTask<Optional<String>>(sut::get);
        new Thread(firstRequest).start();
        loading.await();

        var secondRequest = new FutureTask<Optional<String>>(sut::get);
        var secondThread = new Thread(secondRequest);
        secondThread.start();
        while (secondThread.getState() != BLOCKED && secondThread.getState() != TERMINATED) {
            Thread.onSpinWait();
        }
        finishLoading.release();

        assertThat(firstRequest.get()).contains(CONTENT);
        assertThat(secondRequest.get()).contains(CONTENT);
    }

    @ParameterizedTest
    @MethodSource("resources")
    void loadsResourceOnNextRequestAfterLoadingFailed(URL aResource) throws Exception
    {
        var failing = new AtomicBoolean(true);
        var sut = new WatchedResourceFile<>(aResource, is -> {
            if (failing.get()) {
                throw new IOException("Cannot read");
            }
            return CONTENT;
        });

        assertThatExceptionOfType(IOException.class).isThrownBy(sut::get);

        failing.set(false);
        assertThat(sut.get()).contains(CONTENT);
    }
}
