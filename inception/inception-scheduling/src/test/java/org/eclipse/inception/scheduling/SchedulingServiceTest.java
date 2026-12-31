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
package org.eclipse.inception.scheduling;

import static java.lang.Thread.State.BLOCKED;
import static java.time.Duration.ofSeconds;
import static java.util.Arrays.asList;
import static java.util.Comparator.comparingInt;
import static java.util.concurrent.CompletableFuture.runAsync;
import static java.util.concurrent.CompletableFuture.supplyAsync;
import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.awaitility.Awaitility.await;
import static org.eclipse.inception.scheduling.MatchResult.NO_MATCH;
import static org.eclipse.inception.scheduling.MatchResult.QUEUE_THIS;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.inception.model.Project;
import org.eclipse.inception.project.api.ProjectService;
import org.eclipse.inception.scheduling.DebouncingTask;
import org.eclipse.inception.scheduling.MatchResult;
import org.eclipse.inception.scheduling.MatchableTask;
import org.eclipse.inception.scheduling.SchedulingServiceImpl;
import org.eclipse.inception.scheduling.Task;
import org.eclipse.inception.scheduling.config.SchedulingProperties;
import org.eclipse.inception.security.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationContext;
import org.springframework.security.core.session.SessionRegistryImpl;

@ExtendWith(MockitoExtension.class)
public class SchedulingServiceTest
{
    private @Mock ApplicationContext mockContext;
    private @Mock ProjectService projectService;

    private SchedulingProperties properties;
    private SessionRegistryImpl sessionRegistry;
    private SchedulingServiceImpl sut;

    @BeforeEach
    public void setUp()
    {
        lenient().when(mockContext.getAutowireCapableBeanFactory())
                .thenReturn(mock(AutowireCapableBeanFactory.class));

        sessionRegistry = new SessionRegistryImpl();

        properties = new SchedulingProperties();
        sut = new SchedulingServiceImpl(mockContext, properties, sessionRegistry, projectService);

        // Simulate the application having fully started so that tasks are actually dispatched
        // instead of being parked until the application is ready (cf. onApplicationReady).
        sut.onApplicationReady(mock(ApplicationReadyEvent.class));
    }

    @AfterEach
    public void tearDown()
    {
        sut.destroy();
    }

    @Test
    public void thatRunningTasksCanBeRetrieved()
    {
        List<Task> tasks = asList( //
                buildDummyTask("user1", "project1"), //
                buildDummyTask("user1", "project2"), //
                buildDummyTask("user2", "project1"));

        for (Task task : tasks) {
            sut.enqueue(task);
        }

        // Wait until the threads have actually been started
        await().atMost(15, SECONDS).until(() -> sut.getRunningTasks().size() == tasks.size());

        assertThat(sut.getRunningTasks()) //
                .as("All enqueued tasks should be running")
                .containsExactlyInAnyOrderElementsOf(tasks);
    }

    @Test
    public void thatTasksForUserCanBeStopped()
    {
        List<Task> tasks = asList( //
                buildDummyTask("testUser", "project1"), //
                buildDummyTask("unimportantUser1", "project1"), //
                buildDummyTask("unimportantUser2", "project2"), //
                buildDummyTask("unimportantUser3", "project3"), //
                buildDummyTask("testUser", "project2"), //
                buildDummyTask("unimportantUser4", "project4"), //
                buildDummyTask("testUser", "project3"), //
                buildDummyTask("unimportantUser1", "project2"), //
                buildDummyTask("testUser", "project4"), //
                buildDummyTask("unimportantUser2", "project3"), //
                buildDummyTask("unimportantUser3", "project4"), //
                buildDummyTask("testUser", "project2"), //
                buildDummyTask("testUser", "project2"));
        Task[] tasksToRemove = tasks.stream()
                .filter(t -> t.getUser().get().getUsername().equals("testUser"))
                .toArray(Task[]::new);

        for (Task task : tasks) {
            sut.enqueue(task);
        }

        sut.stopAllTasksForUser("testUser");

        assertThat(sut.getScheduledTasks()).as("Tasks for 'testUser' should have been removed'")
                .doesNotContain(tasksToRemove);
    }

    /**
     * Regression test for issue #6052: a queued task must not be dispatched while a matching task
     * is still running. {@code enqueue()} parks the second task in {@code enqueuedTasks} because
     * {@code containsMatchingTask(getRunningTasks(), ...)} sees the running first task. The bug was
     * that {@code scheduleEligibleTasks()} (invoked by the watchdog or by an unrelated
     * {@code afterExecute}) used reference-equality {@code .contains(t)} instead of
     * {@code matches()} — so the parked task was promoted to running while the first was still in
     * flight.
     */
    @Test
    public void thatQueuedTaskIsNotPromotedWhileMatchingTaskIsRunning() throws Exception
    {
        var user = buildUser("user1");
        var project = buildProject("project1");

        var first = buildMatchableDummyTask(user, project);
        var second = buildMatchableDummyTask(user, project);

        sut.enqueue(first);
        await().atMost(15, SECONDS).until(() -> sut.getRunningTasks().contains(first));

        sut.enqueue(second);

        assertThat(sut.getEnqueuedTasks()) //
                .as("Second task must be parked while first is running") //
                .contains(second);

        // Trigger the promotion path directly. In production this is fired by the 5s watchdog or
        // by afterExecute() on any unrelated task that just finished.
        var method = SchedulingServiceImpl.class.getDeclaredMethod("scheduleEligibleTasks");
        method.setAccessible(true);
        method.invoke(sut);

        assertThat(sut.getEnqueuedTasks()) //
                .as("Queued task must not be promoted while a matching task is still running") //
                .contains(second);
        assertThat(sut.getScheduledAndRunningTasks()) //
                .as("Queued task must not have been dispatched") //
                .doesNotContain(second);
    }

    @Test
    public void thatWaitingSystemTaskSurvivesCleanUp() throws Exception
    {
        sessionRegistry.registerNewSession("session1", "user1");

        var task = RecordingDebouncingTask.builder() //
                .asSystemTask() //
                .withProject(buildProject("project1")) //
                .withDebounceDelay(ofSeconds(1)) //
                .build();
        task.afterPropertiesSet();

        sut.enqueue(task);

        assertThat(sut.getEnqueuedTasks()) //
                .as("Debouncing task must wait in the queue until its delay has passed") //
                .contains(task);

        invokeCleanUpTasks();

        assertThat(sut.getEnqueuedTasks()) //
                .as("System task must not be removed for lack of a logged-in owner") //
                .contains(task);

        await().atMost(15, SECONDS).untilTrue(task.executed);
    }

    @Test
    public void thatWaitingTaskOfLoggedOutOwnerIsRemovedOnCleanUp() throws Exception
    {
        sessionRegistry.registerNewSession("session1", "user1");

        var task = RecordingDebouncingTask.builder() //
                .withSessionOwner(buildUser("user2")) //
                .withProject(buildProject("project1")) //
                .withDebounceDelay(ofSeconds(1)) //
                .build();
        task.afterPropertiesSet();

        sut.enqueue(task);

        invokeCleanUpTasks();

        assertThat(sut.getAllTasks()) //
                .as("Task of an owner without a session must be removed") //
                .doesNotContain(task);
        assertThat(task.executed).isFalse();
    }

    @Test
    public void thatTaskWaitingForFreeWorkerIsListedOnceAndNotAsRunning()
    {
        var blockers = occupyAllWorkers();
        var waiting = buildBlockingTask("waiting");

        sut.enqueue(waiting);

        assertThat(sut.getAllTasks()).filteredOn(t -> t == waiting).hasSize(1);
        assertThat(sut.getScheduledAndRunningTasks()).filteredOn(t -> t == waiting).hasSize(1);
        assertThat(sut.getScheduledTasks()).containsExactly(waiting);
        assertThat(sut.getRunningTasks()).doesNotContain(waiting);

        blockers.get(0).release();

        await().atMost(15, SECONDS).until(() -> sut.getRunningTasks().contains(waiting));
        assertThat(sut.getScheduledTasks()).isEmpty();
        assertThat(sut.getAllTasks()).filteredOn(t -> t == waiting).hasSize(1);
    }

    @Test
    public void thatTaskStoppedWhileWaitingForFreeWorkerDoesNotBlockMatchingTasks()
    {
        occupyAllWorkers();
        var stopped = buildDummyTask("user1", "waiting");
        var next = buildDummyTask("user1", "waiting");

        sut.enqueue(stopped);
        sut.stopAllTasksForProject(stopped.getProject());

        assertThat(sut.getAllTasks()).doesNotContain(stopped);

        sut.enqueue(next);

        assertThat(sut.getEnqueuedTasks()) //
                .as("Task must not be parked behind a task that will never run") //
                .isEmpty();
        assertThat(sut.getScheduledTasks()).containsExactly(next);
    }

    @Test
    public void thatStoppedRunningTaskRemainsListedAsRunningUntilItEnds()
    {
        var task = buildBlockingTask("project1");
        sut.enqueue(task);
        await().atMost(15, SECONDS).untilTrue(task.executed);

        sut.stopAllTasksForProject(task.getProject());

        assertThat(task.getMonitor().isCancelled()).isTrue();
        assertThat(sut.getRunningTasks()) //
                .as("A running task can only be asked to stop and runs until it does") //
                .containsExactly(task);

        task.release();

        await().atMost(15, SECONDS).until(() -> sut.getRunningTasks().isEmpty());
    }

    @Test
    public void thatEnqueuedTaskRemainsListedWhileItIsBeingScheduled() throws Exception
    {
        var task = buildBlockingTask("project1");
        sut.suspendTasks(task.getProject());
        sut.enqueue(task);

        // The beans are injected into the task on its way from the queue to the executor
        var tasksDuringScheduling = new ArrayList<Task>();
        var beanFactory = mock(AutowireCapableBeanFactory.class);
        when(beanFactory.initializeBean(any(), any())).thenAnswer(call -> {
            tasksDuringScheduling.addAll(sut.getAllTasks());
            return call.getArgument(0);
        });
        when(mockContext.getAutowireCapableBeanFactory()).thenReturn(beanFactory);

        sut.resumeTasks(task.getProject());

        assertThat(tasksDuringScheduling).containsExactly(task);
        assertThat(sut.getAllTasks()).containsExactly(task);
    }

    @Test
    public void thatEqualTasksWhichDoNotMatchAreTrackedSeparately()
    {
        var first = buildBlockingTask("project1");
        var second = buildBlockingTask("project1");
        assertThat(first).isEqualTo(second);

        sut.enqueue(first);
        sut.enqueue(second);

        await().atMost(15, SECONDS)
                .untilAsserted(() -> assertThat(sut.getRunningTasks())
                        .usingElementComparator(comparingInt(Task::getId))
                        .containsExactlyInAnyOrder(first, second));

        second.release();

        await().atMost(15, SECONDS).untilAsserted(() -> assertThat(sut.getRunningTasks())
                .usingElementComparator(comparingInt(Task::getId)).containsExactly(first));
    }

    @Test
    public void thatSuspendingProjectWaitsForTasksWaitingForFreeWorker() throws Exception
    {
        var blockers = occupyAllWorkers();
        var waiting = buildBlockingTask("waiting");
        waiting.release();
        sut.enqueue(waiting);

        var ranBeforeSuspended = supplyAsync(() -> {
            try {
                sut.suspendTasks(waiting.getProject());
                return waiting.executed.get();
            }
            catch (TimeoutException e) {
                throw new IllegalStateException(e);
            }
        });

        // The task has already been handed to the executor, so it can no longer be held back
        assertThatExceptionOfType(TimeoutException.class)
                .isThrownBy(() -> ranBeforeSuspended.get(500, MILLISECONDS));

        blockers.get(0).release();

        assertThat(ranBeforeSuspended.get(15, SECONDS)).isTrue();
    }

    @Test
    public void thatTasksCanBeEnqueuedWhileProjectIsBeingResumed() throws Exception
    {
        var parked = buildBlockingTask("suspended");
        sut.suspendTasks(parked.getProject());
        sut.enqueue(parked);

        // The scheduler checks if a task is ready while it is being enqueued. We use this to resume
        // the project at that point and to continue only once the resuming thread has to wait.
        var resumer = new Thread(() -> sut.resumeTasks(parked.getProject()));
        resumer.setDaemon(true);
        var builder = BlockingTask.builder() //
                .withSessionOwner(buildUser("user1")) //
                .withProject(buildProject("other"));
        var enqueued = new BlockingTask(builder)
        {
            @Override
            public boolean isReadyToStart()
            {
                resumer.start();
                await().atMost(15, SECONDS).until(() -> resumer.getState() == BLOCKED);
                return true;
            }
        };
        enqueued.afterPropertiesSet();

        // Not on the test thread, so that a deadlock fails the test instead of hanging it
        runAsync(() -> sut.enqueue(enqueued));

        await().atMost(15, SECONDS).untilAsserted(() -> assertThat(sut.getRunningTasks())
                .containsExactlyInAnyOrder(parked, enqueued));
    }

    private List<BlockingTask> occupyAllWorkers()
    {
        var blockers = new ArrayList<BlockingTask>();
        for (var i = 0; i < properties.getNumberOfThreads(); i++) {
            var blocker = buildBlockingTask("blocker" + i);
            blockers.add(blocker);
            sut.enqueue(blocker);
        }
        await().atMost(15, SECONDS)
                .until(() -> blockers.stream().allMatch(blocker -> blocker.executed.get()));
        return blockers;
    }

    private BlockingTask buildBlockingTask(String aProjectName)
    {
        var task = BlockingTask.builder() //
                .withSessionOwner(buildUser("user1")) //
                .withProject(buildProject(aProjectName)) //
                .build();
        task.afterPropertiesSet();
        return task;
    }

    private void invokeCleanUpTasks() throws Exception
    {
        // In production this is fired by the 10s watchdog
        var method = SchedulingServiceImpl.class.getDeclaredMethod("cleanUpTasks");
        method.setAccessible(true);
        method.invoke(sut);
    }

    private MatchableDummyTask buildMatchableDummyTask(User aUser, Project aProject)
    {
        var task = MatchableDummyTask.builder() //
                .withSessionOwner(aUser) //
                .withProject(aProject) //
                .build();
        task.afterPropertiesSet();
        return task;
    }

    private User buildUser(String aUsername)
    {
        return new User(aUsername);
    }

    private Project buildProject(String aProjectName)
    {
        Project project = new Project();
        project.setSlug(aProjectName);
        project.setName(aProjectName);
        return project;
    }

    private Task buildDummyTask(String aUsername, String aProjectName)
    {
        var task = DummyTask.builder().withSessionOwner(buildUser(aUsername))
                .withProject(buildProject(aProjectName)).build();
        task.afterPropertiesSet();
        return task;
    }

    /**
     * DummyTask is a task that does nothing and just sleeps until interrupted. if interrupted, it
     * just finishes running and returns.
     */
    private static class DummyTask
        extends Task
    {
        private static final String TYPE = "DummyTask";

        DummyTask(Builder<? extends Builder<?>> aBuilder)
        {
            super(aBuilder.withType(TYPE).withTrigger("test"));
        }

        @Override
        public void execute()
        {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(1000);
                }
                catch (InterruptedException e) {
                    break;
                }
            }
        }

        public static Builder<Builder<?>> builder()
        {
            return new Builder<>();
        }

        public static class Builder<T extends Builder<?>>
            extends DebouncingTask.Builder<T>
        {
            protected Builder()
            {
                withDebounceDelay(ofSeconds(3));
            }

            public DummyTask build()
            {
                return new DummyTask(this);
            }
        }
    }

    /**
     * Sleep-until-interrupted task that is {@link MatchableTask} and uses identity-based equality.
     * Two instances with the same user/project are {@code matches()}-equal but not
     * {@code equals()}-equal — which is what surfaces the {@code .contains(t)} vs
     * {@code containsMatchingTask(...)} bug.
     */
    private static class MatchableDummyTask
        extends Task
        implements MatchableTask
    {
        private static final String TYPE = "MatchableDummyTask";

        MatchableDummyTask(Builder<? extends Builder<?>> aBuilder)
        {
            super(aBuilder.withType(TYPE).withTrigger("test"));
        }

        @Override
        public void execute()
        {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(1000);
                }
                catch (InterruptedException e) {
                    break;
                }
            }
        }

        @Override
        public MatchResult matches(Task aTask)
        {
            if (aTask == this) {
                return NO_MATCH;
            }
            if (aTask instanceof MatchableDummyTask
                    && Objects.equals(getSessionOwner(), aTask.getSessionOwner())
                    && Objects.equals(getProject(), aTask.getProject())) {
                return QUEUE_THIS;
            }
            return NO_MATCH;
        }

        @Override
        public boolean equals(Object o)
        {
            return this == o;
        }

        @Override
        public int hashCode()
        {
            return System.identityHashCode(this);
        }

        public static Builder<Builder<?>> builder()
        {
            return new Builder<>();
        }

        public static class Builder<T extends Builder<?>>
            extends Task.Builder<T>
        {
            public MatchableDummyTask build()
            {
                return new MatchableDummyTask(this);
            }
        }
    }

    /**
     * Debouncing task that records that it has been executed and then ends.
     */
    private static class RecordingDebouncingTask
        extends DebouncingTask
    {
        private static final String TYPE = "RecordingDebouncingTask";

        private final AtomicBoolean executed = new AtomicBoolean();

        RecordingDebouncingTask(Builder<? extends Builder<?>> aBuilder)
        {
            super(aBuilder.withType(TYPE).withTrigger("test"));
        }

        @Override
        public void execute()
        {
            executed.set(true);
        }

        public static Builder<Builder<?>> builder()
        {
            return new Builder<>();
        }

        public static class Builder<T extends Builder<?>>
            extends DebouncingTask.Builder<T>
        {
            public RecordingDebouncingTask build()
            {
                return new RecordingDebouncingTask(this);
            }
        }
    }

    /**
     * Task that records that it has been started and then blocks its worker until released. It
     * never matches another task, although instances with the same user and project are equal.
     */
    private static class BlockingTask
        extends Task
        implements MatchableTask
    {
        private static final String TYPE = "BlockingTask";

        private final AtomicBoolean executed = new AtomicBoolean();
        private final CountDownLatch released = new CountDownLatch(1);

        BlockingTask(Builder<? extends Builder<?>> aBuilder)
        {
            super(aBuilder.withType(TYPE).withTrigger("test"));
        }

        void release()
        {
            released.countDown();
        }

        @Override
        public void execute()
        {
            executed.set(true);
            try {
                released.await();
            }
            catch (InterruptedException e) {
                // The scheduler is being shut down at the end of the test
            }
        }

        @Override
        public MatchResult matches(Task aTask)
        {
            return NO_MATCH;
        }

        public static Builder<Builder<?>> builder()
        {
            return new Builder<>();
        }

        public static class Builder<T extends Builder<?>>
            extends Task.Builder<T>
        {
            public BlockingTask build()
            {
                return new BlockingTask(this);
            }
        }
    }
}
