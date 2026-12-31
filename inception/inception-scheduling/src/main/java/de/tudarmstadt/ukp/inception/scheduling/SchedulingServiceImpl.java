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
package de.tudarmstadt.ukp.inception.scheduling;

import static de.tudarmstadt.ukp.inception.scheduling.MatchResult.NO_MATCH;
import static de.tudarmstadt.ukp.inception.scheduling.MatchResult.UNQUEUE_EXISTING_AND_QUEUE_THIS;
import static java.lang.System.currentTimeMillis;
import static java.lang.System.identityHashCode;
import static java.util.concurrent.TimeUnit.SECONDS;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

import org.apache.commons.lang3.Validate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.session.SessionDestroyedEvent;
import org.springframework.security.core.session.SessionRegistry;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.project.api.event.AfterProjectRemovedEvent;
import de.tudarmstadt.ukp.inception.project.api.event.BeforeProjectRemovedEvent;
import de.tudarmstadt.ukp.inception.scheduling.config.SchedulingProperties;
import de.tudarmstadt.ukp.inception.scheduling.config.SchedulingServiceAutoConfiguration;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link SchedulingServiceAutoConfiguration#schedulingService}.
 * </p>
 */
public class SchedulingServiceImpl
    implements SchedulingService, DisposableBean
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private final ApplicationContext applicationContext;
    private final ThreadPoolExecutor executor;
    private final ScheduledExecutorService watchdog;
    private final SessionRegistry sessionRegistry;
    private final ProjectService projectService;

    // Guards the task lists below. One lock for all of them, so that a task moves from one list to
    // the next in a single step and readers never see it twice or not at all. Do not call into
    // tasks while holding it. Tasks are removed by identity because different tasks can be equal,
    // see #removeTask.
    private final Object taskListsLock = new Object();
    private final List<Task> enqueuedTasks;
    private final List<Task> scheduledTasks;
    private final List<Task> runningTasks;
    private final List<Task> pendingAcknowledgement;

    private final Map<Project, AtomicInteger> suspended;

    private volatile boolean applicationReady = false;

    @Autowired
    public SchedulingServiceImpl(ApplicationContext aApplicationContext,
            SchedulingProperties aConfig, SessionRegistry aSessionRegistry,
            ProjectService aProjectService)
    {
        sessionRegistry = aSessionRegistry;
        applicationContext = aApplicationContext;
        projectService = aProjectService;
        executor = new InspectableThreadPoolExecutor(aConfig.getNumberOfThreads(),
                aConfig.getQueueSize(), this::beforeExecute, this::afterExecute);
        scheduledTasks = new ArrayList<>();
        runningTasks = new ArrayList<>();
        enqueuedTasks = new ArrayList<>();
        pendingAcknowledgement = new ArrayList<>();
        suspended = Collections.synchronizedMap(new LinkedHashMap<>());
        watchdog = Executors.newScheduledThreadPool(1);
        watchdog.scheduleAtFixedRate(this::scheduleEligibleTasks, 5, 5, SECONDS);
        watchdog.scheduleAtFixedRate(this::cleanUpTasks, 10, 10, SECONDS);
    }

    private void beforeExecute(Thread aThread, Runnable aRunnable)
    {
        Validate.notNull(aRunnable, "Task cannot be null");
        var task = (Task) aRunnable;
        synchronized (taskListsLock) {
            removeTask(scheduledTasks, task);
            runningTasks.add(task);
        }
        LOG.debug("Starting task: {} ", aRunnable);
    }

    private void afterExecute(Runnable aRunnable, Throwable aThrowable)
    {
        Validate.notNull(aRunnable, "Task cannot be null");

        var task = (Task) aRunnable;

        LOG.debug("Ended task [{}]: {}", task, task.getMonitor().getState());
        handleTaskEnded(task);

        scheduleEligibleTasks();
    }

    private void removeTask(List<Task> aTasks, Task aTask)
    {
        synchronized (taskListsLock) {
            aTasks.removeIf(t -> t == aTask);
        }
    }

    private void removeAndDestroy(List<Task> aTasks, Task aTask)
    {
        removeTask(aTasks, aTask);
        aTask.destroy();
    }

    private void handleTaskEnded(Task aTask)
    {
        synchronized (taskListsLock) {
            removeTask(runningTasks, aTask);
            // if (aTask.getMonitor().isCancelled() || !aTask.getScope().isDestroyOnEnd()) {
            pendingAcknowledgement.add(aTask);
            // }
            // else {
            // aTask.destroy();
            // }
        }
    }

    /**
     * @return tasks which have not been handed to the executor yet.
     */
    @Override
    public List<Task> getEnqueuedTasks()
    {
        // We return copy here, as else the list the receiver sees might be updated
        // when new tasks are running or existing ones stopped.
        synchronized (taskListsLock) {
            return new ArrayList<>(enqueuedTasks);
        }
    }

    /**
     * @return tasks which have been handed to the executor but have not yet been started.
     */
    @Override
    public List<Task> getScheduledTasks()
    {
        // The executor queue is not sufficient here. A task is in neither the queue nor in
        // runningTasks while a worker has taken it from the queue but not yet called
        // beforeExecute(), or if it was handed directly to a new worker, bypassing the queue.
        synchronized (taskListsLock) {
            return new ArrayList<>(scheduledTasks);
        }
    }

    /**
     * @return tasks which have been already been started.
     */
    @Override
    public List<Task> getRunningTasks()
    {
        // We return copy here, as else the list the receiver sees might be updated
        // when new tasks are running or existing ones stopped.
        synchronized (taskListsLock) {
            return new ArrayList<>(runningTasks);
        }
    }

    /**
     * @return tasks which are no longer running (completed, failed) and which require the user to
     *         acknowledge the result.
     */
    @Override
    public List<Task> getTasksPendingAcknowledgment()
    {
        // We return copy here, as else the list the receiver sees might be updated
        // when new tasks are running or existing ones stopped.
        synchronized (taskListsLock) {
            return new ArrayList<>(pendingAcknowledgement);
        }
    }

    @Override
    public List<Task> getScheduledAndRunningTasks()
    {
        synchronized (taskListsLock) {
            var result = new ArrayList<Task>(scheduledTasks);
            result.addAll(runningTasks);
            return result;
        }
    }

    @Override
    public List<Task> getAllTasks()
    {
        synchronized (taskListsLock) {
            var result = new ArrayList<Task>(enqueuedTasks);
            result.addAll(scheduledTasks);
            result.addAll(runningTasks);
            result.addAll(pendingAcknowledgement);
            return result;
        }
    }

    /**
     * Enqueue a task. This may not immediately schedule or run the task. If an equivalent task
     * (i.e. one that {@link Object#equals} the given task) has already been scheduled or started,
     * the given task will be queued. Queued tasks only become eligible for actual scheduling or
     * running once no equivalent task is running or scheduled. If the queue already contains an
     * equivalent to the given task, then the old task is replaced with the new one in the queue.
     * <p>
     * The separation between enqueued and scheduled tasks is necessary to allow the ability to run
     * multiple tasks in parallel while at the same time avoiding running equivalent tasks in
     * parallel.
     * 
     * @param aTask
     *            the task to be enqueued.
     */
    @Override
    public synchronized void enqueue(Task aTask)
    {
        Validate.notNull(aTask, "Task cannot be null");

        if (aTask.getProject() != null && aTask.getProject().getId() != null
                && projectService.isProjectDeletionPending(aTask.getProject().getId())) {
            LOG.debug("Not enqueuing task [{}] for project {} pending deletion", aTask,
                    aTask.getProject());
            return;
        }

        var tasksToUnqueue = new ArrayList<Task>();
        for (var enqueuedTask : getEnqueuedTasks()) {
            switch (matchTask(aTask, enqueuedTask)) {
            case DISCARD_OR_QUEUE_THIS:
                // Check if the incoming task should be discarded
                LOG.debug("Matching task already queued - keeping existing: [{}] and discarding "
                        + "incoming [{}]", enqueuedTask, aTask);
                return;
            case UNQUEUE_EXISTING_AND_QUEUE_THIS:
                // Check if any existing tasks should be replaced with the new incoming task (i.e.
                // the incoming task supersedes them).
                tasksToUnqueue.add(enqueuedTask);
                break;
            case QUEUE_THIS:
                // Queue this task to be run potentially after other matching tasks have been
                // completed
                break;
            case NO_MATCH:
                // Ignore
                break;
            }
        }

        for (var taskToUnqueue : tasksToUnqueue) {
            LOG.debug("Matching task already queued - unqueuing exsting: [{}] in favor of "
                    + "incoming [{}]", taskToUnqueue, aTask);
            removeTask(enqueuedTasks, taskToUnqueue);
        }

        if (containsMatchingTask(getScheduledAndRunningTasks(), aTask)) {
            LOG.debug("Matching task already scheduled or running - adding to queue: [{}]", aTask);
            park(aTask);
            return;
        }

        if (!aTask.isReadyToStart()) {
            LOG.debug("Task not yet ready to start - adding to queue: [{}]", aTask);
            park(aTask);
            return;
        }

        if (!applicationReady) {
            LOG.debug("Application not yet ready - adding to queue: [{}]", aTask);
            park(aTask);
            return;
        }

        if (aTask.getProject() != null && suspended.containsKey(aTask.getProject())) {
            LOG.debug("Tasks for project suspended - adding to queue: [{}]", aTask);
            park(aTask);
            return;
        }

        schedule(aTask);

        logState();
    }

    private void park(Task aTask)
    {
        synchronized (taskListsLock) {
            enqueuedTasks.add(aTask);
        }
    }

    @Override
    public void suspendTasks(Project aProject) throws TimeoutException
    {
        synchronized (suspended) {
            var suspendCount = suspended.computeIfAbsent(aProject, v -> new AtomicInteger(0));
            suspendCount.incrementAndGet();
            LOG.debug("Suspending tasks for {} [{}] [{}]", aProject, identityHashCode(aProject),
                    suspendCount);
        }

        waitForProjectTasksToEnd(aProject, Duration.ofMinutes(1), true);
    }

    private void waitForProjectTasksToEnd(Project aProject, Duration aTimeout,
            boolean aResumeOnTimeout)
        throws TimeoutException
    {
        var startTime = currentTimeMillis();
        var timeoutMillis = aTimeout.toMillis();

        // Scheduled tasks can no longer be held back, so we have to wait for them as well
        while (getScheduledAndRunningTasks().stream()
                .anyMatch(t -> isTaskForProject(t, aProject))) {
            // LOG.trace("Waiting for running tasks to end on project {}", aProject);

            if (currentTimeMillis() - startTime > timeoutMillis) {
                var msg = new StringBuilder();
                msg.append("Waiting for tasks related to project ");
                msg.append(aProject);
                msg.append(" to finish took longer than ");
                msg.append(aTimeout);
                msg.append("\n");
                msg.append("The following tasks are still scheduled or running:\n");
                getScheduledAndRunningTasks().stream() //
                        .filter(t -> isTaskForProject(t, aProject)) //
                        .forEach(t -> {
                            msg.append("- ").append(t).append("\n");
                            var thread = t.getThread();
                            if (thread == null) {
                                msg.append("  (not started or already ended)\n");
                                return;
                            }
                            for (var frame : thread.getStackTrace()) {
                                msg.append("  ");
                                msg.append(frame);
                                msg.append("\n");
                            }
                        });

                if (aResumeOnTimeout) {
                    resumeTasks(aProject);
                }

                throw new TimeoutException(msg.toString());
            }

            try {
                Thread.sleep(50);
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                LOG.error("Thread was interrupted while waiting for tasks to end on project {}",
                        aProject, e);
                throw new IllegalStateException(
                        "Thread was interrupted while waiting for tasks to end on project ["
                                + aProject.getName() + "]");
            }
        }
    }

    @Override
    public void resumeTasks(Project aProject)
    {
        synchronized (suspended) {
            var suspendCount = suspended.get(aProject);
            if (suspendCount == null) {
                return;
            }

            LOG.debug("Resuming tasks for {} [{}] [{}]", aProject, identityHashCode(aProject),
                    suspendCount);
            if (suspendCount.decrementAndGet() > 0) {
                return;
            }

            suspended.remove(aProject);
        }

        // Must not be called while holding the lock on the suspended projects. Other threads access
        // these while holding the lock on this service, so taking the locks in the opposite order
        // here could cause a deadlock.
        scheduleEligibleTasks();
    }

    @Override
    public SuspensionContext whileSuspended(Project aProject) throws TimeoutException
    {
        suspendTasks(aProject);

        return new SuspensionContext()
        {
            @Override
            public void close()
            {
                resumeTasks(aProject);
            }
        };
    }

    private MatchResult matchTask(Task aTask, Task aEnqueueTask)
    {
        if (aTask instanceof MatchableTask task) {
            return task.matches(aEnqueueTask);
        }

        return aTask.equals(aEnqueueTask) ? UNQUEUE_EXISTING_AND_QUEUE_THIS : NO_MATCH;
    }

    private boolean containsMatchingTask(Collection<Task> aTasks, Task aTask)
    {
        if (aTask instanceof MatchableTask task) {
            return aTasks.stream().anyMatch(t -> task.matches(t) != NO_MATCH);
        }

        return aTasks.contains(aTask);
    }

    /**
     * Send a task to the scheduler. Once a task has been scheduled, it will be executed eventually.
     * 
     * @param aTask
     *            the task to be scheduled.
     */
    private void schedule(Task aTask)
    {
        LOG.debug("Scheduling task [{}]", aTask);

        try {
            // This auto-wires the task fields manually
            var factory = applicationContext.getAutowireCapableBeanFactory();
            factory.autowireBean(aTask);
            factory.initializeBean(aTask, "transientTask");
        }
        catch (Exception e) {
            LOG.error("Error initializing task [{}]", aTask, e);
        }

        // Make the task visible to concurrent enqueue/scheduleEligibleTasks before handing it to
        // the executor. When the pool has idle slots, executor.execute() hands the task directly
        // to a new worker (not via the queue); between that hand-off and the worker calling
        // beforeExecute(), the task is in neither executor.getQueue() nor runningTasks. A
        // concurrent enqueue() in this window would not see a matching task and schedule a racing
        // one. beforeExecute() moves the task to runningTasks.
        synchronized (taskListsLock) {
            removeTask(enqueuedTasks, aTask);
            scheduledTasks.add(aTask);
        }

        try {
            executor.execute(aTask);
        }
        catch (RejectedExecutionException e) {
            // If the executor rejects the task (e.g., the bounded queue is full), undo the
            // pre-registration so we don't leak a task in scheduledTasks that will never run.
            removeTask(scheduledTasks, aTask);
            throw e;
        }
    }

    private synchronized void cleanUpTasks()
    {
        for (var task : getTasksPendingAcknowledgment()) {
            if (task.getScope().isDestroyOnEnd()
                    && currentTimeMillis() - task.getMonitor().getEndTime() > 5000) {
                LOG.debug("Destroying self-destrucing task after quiet period: {}", task);
                removeAndDestroy(pendingAcknowledgement, task);
            }
        }

        // var activeSessionCount = 0;
        var activeUsers = new HashSet<String>();
        for (var principal : sessionRegistry.getAllPrincipals()) {
            var sessions = sessionRegistry.getAllSessions(principal, false);
            if (!sessions.isEmpty()) {
                activeUsers.add(getUsernameFromPrincipal(principal));
                // activeSessionCount += sessions.size();
            }
        }

        // LOG.debug("Found a total of [{}] active sessions for users {}", activeSessionCount,
        // activeUsers);

        stopAllTasksMatching(t -> {
            // A task without an owner is a system task and does not depend on any user session
            if (t.getUser().isEmpty()) {
                return false;
            }

            var requiresActiveUser = t.getScope().isRemoveWhenUserSessionEnds()
                    || t.getScope().isRemoveWhenLastUserSessionEnds();

            var ownedByActiveUser = activeUsers.contains(t.getUser().get().getUsername());

            if (requiresActiveUser && !ownedByActiveUser) {
                LOG.debug("Task {} requires active user but user is not logged in - cleaning up",
                        t);
                return true;
            }

            return false;
        });

        logState();
    }

    @EventListener
    public void onApplicationReady(ApplicationReadyEvent aEvent)
    {
        applicationReady = true;
        LOG.debug("Application ready - releasing queued tasks");
        scheduleEligibleTasks();
    }

    private synchronized void scheduleEligibleTasks()
    {
        if (!applicationReady) {
            return;
        }

        for (var t : getEnqueuedTasks()) {
            if (!t.isReadyToStart()) {
                continue;
            }

            // Use matches() (not reference equality) so a queued task is not dispatched while a
            // matching task is still running. enqueue() applies the same rule when first parking
            // the task; without it here, a queued task picked up later by the watchdog or by an
            // unrelated afterExecute could race the still-running task it was queued behind.
            if (containsMatchingTask(getScheduledAndRunningTasks(), t)) {
                continue;
            }

            if (t.getProject() != null && suspended.containsKey(t.getProject())) {
                continue;
            }

            schedule(t);
        }

        logState();
    }

    /**
     * Removes all task for the user with name {@code aUsername} from the scheduler's queue.
     * 
     * @param aUserName
     *            The name of the user whose tasks will be removed.
     */
    @Override
    public void stopAllTasksForUser(String aUserName)
    {
        Validate.notNull(aUserName, "User name must be specified");

        stopAllTasksMatching(
                t -> t.getUser().map(_user -> aUserName.equals(_user.getUsername())).orElse(false));
    }

    /**
     * Removes all task for the given project from the scheduler's queue.
     * 
     * @param aProject
     *            The project whose tasks will be removed.
     */
    @Override
    public void stopAllTasksForProject(Project aProject)
    {
        Validate.notNull(aProject, "Project must be specified");

        stopAllTasksMatching(t -> isTaskForProject(t, aProject));
    }

    /**
     * Matches a task to a project by id, falling back to identity for not-yet-persisted projects.
     * Using the id (rather than {@link Project#equals}, which compares the slug and treats null
     * slugs as equal) keeps task matching consistent with the deletion-pending check in
     * {@link #enqueue} and avoids mismatches when a project has no slug or its slug changes.
     */
    private static boolean isTaskForProject(Task aTask, Project aProject)
    {
        var taskProject = aTask.getProject();
        if (taskProject == null) {
            return false;
        }
        if (aProject.getId() != null) {
            return aProject.getId().equals(taskProject.getId());
        }
        return aProject == taskProject;
    }

    @Override
    public synchronized Optional<Task> findTask(Predicate<Task> aPredicate)
    {
        return getAllTasks().stream().filter(aPredicate).findFirst();
    }

    @Override
    public synchronized int stopAllTasksMatching(Predicate<Task> aPredicate)
    {
        AtomicInteger count = new AtomicInteger();

        for (var task : getEnqueuedTasks()) {
            if (aPredicate.test(task)) {
                LOG.debug("Destroying queued task: {}", task);
                removeAndDestroy(enqueuedTasks, task);
                count.incrementAndGet();
            }
        }

        executor.getQueue().removeIf(runnable -> {
            var task = (Task) runnable;
            if (aPredicate.test(task)) {
                LOG.debug("Destroying scheduled task: {}", task);
                removeAndDestroy(scheduledTasks, task);
                count.incrementAndGet();
                return true;
            }
            return false;
        });

        // A matching task that is still in scheduledTasks at this point is no longer in the
        // executor queue. A worker is just about to start it, so we cancel it like a running one.
        getScheduledAndRunningTasks().forEach(task -> {
            if (aPredicate.test(task)) {
                LOG.debug("Canceling running task: {}", task);
                task.getMonitor().cancel();
                count.incrementAndGet();
                // The task will be destroyed if necessary by the afterExecute callback
            }
        });

        for (var task : getTasksPendingAcknowledgment()) {
            if (aPredicate.test(task)) {
                LOG.debug("Destroying ack-pending task: {}", task);
                removeAndDestroy(pendingAcknowledgement, task);
                count.incrementAndGet();
            }
        }

        return count.get();
    }

    @Order(Ordered.HIGHEST_PRECEDENCE)
    @EventListener
    public void onBeforeProjectRemoved(BeforeProjectRemovedEvent aEvent) throws TimeoutException
    {
        // The project is already marked as pending deletion by ProjectService#removeProject (which
        // is the sole publisher of this event), so the enqueue() guard already blocks new tasks.
        // Here we only need to drain tasks that are still running for the project.
        stopAllTasksForProject(aEvent.getProject());
        var timeout = Duration.ofMinutes(1);
        try {
            waitForProjectTasksToEnd(aEvent.getProject(), timeout, false);
        }
        catch (TimeoutException e) {
            LOG.warn(
                    "Running tasks for project {} did not terminate after {} - trying to interrupt them",
                    aEvent.getProject(), timeout);
            // Try interrupting running threads
            getRunningTasks().forEach(task -> {
                try {
                    LOG.warn("Interrupting: {}", task);
                    task.getThread().interrupt();
                }
                catch (Throwable t) {
                    LOG.error("Error while interrupting hanging task {}", t, e);
                }
            });
            waitForProjectTasksToEnd(aEvent.getProject(), timeout, false);
        }
    }

    @Order(Ordered.HIGHEST_PRECEDENCE)
    @EventListener
    public void onAfterProjectRemoved(AfterProjectRemovedEvent aEvent) throws IOException
    {
        stopAllTasksForProject(aEvent.getProject());
    }

    // Set order so this is handled before session info is removed from sessionRegistry
    @Order(Ordered.HIGHEST_PRECEDENCE)
    @EventListener
    public void onSessionDestroyed(SessionDestroyedEvent event)
    {
        LOG.debug("Cleaning up tasks on session destroyed");

        var sessionInfo = sessionRegistry.getSessionInformation(event.getId());

        // Could be an anonymous session without information.
        if (sessionInfo == null) {
            return;
        }

        var username = getUsernameFromPrincipal(sessionInfo.getPrincipal());
        if (username == null) {
            return;
        }

        var userHasOtherSession = isSessionOwnerLoggedInToOtherActiveSession(
                sessionInfo.getPrincipal());

        stopAllTasksMatching(t -> {
            if (!t.getUser().map(_user -> username.equals(_user.getUsername())).orElse(false)) {
                return false;
            }

            if (t.getScope().isRemoveWhenUserSessionEnds()) {
                LOG.debug("Stopping task {} because session has ended", t);
                return true;
            }

            if (t.getScope().isRemoveWhenLastUserSessionEnds() && !userHasOtherSession) {
                LOG.debug("Stopping task {} because last session of user [{}] has ended", t,
                        username);
                return true;
            }

            return false;
        });
    }

    private boolean isSessionOwnerLoggedInToOtherActiveSession(Object aPrincipal)
    {
        return !sessionRegistry.getAllSessions(aPrincipal, false).isEmpty();
    }

    private String getUsernameFromPrincipal(Object aPrincipal)
    {
        if (aPrincipal instanceof String username) {
            return username;
        }

        if (aPrincipal instanceof User user) {
            return user.getUsername();
        }

        return null;
    }

    @Override
    public void destroy()
    {
        LOG.info("Shutting down scheduling service!");
        watchdog.shutdownNow();
        executor.shutdownNow();

        executor.getQueue().clear();
        synchronized (taskListsLock) {
            enqueuedTasks.clear();
            scheduledTasks.clear();
            pendingAcknowledgement.clear();
        }

        try {
            watchdog.awaitTermination(30, SECONDS);
        }
        catch (InterruptedException e) {
            // Ignore
        }

        try {
            executor.awaitTermination(30, SECONDS);
        }
        catch (InterruptedException e) {
            // Ignore
        }
    }

    private void logState()
    {
        if (LOG.isDebugEnabled()) {
            var lines = new ArrayList<String>();
            getEnqueuedTasks().forEach(t -> lines.add("  Queued      : " + t));
            getScheduledTasks().forEach(t -> lines.add("  Scheduled   : " + t));
            getRunningTasks().forEach(t -> lines.add("  Running     : " + t));
            suspended.forEach((p, c) -> lines.add("  Suspended   : " + p + " [" + c + "]"));
            getTasksPendingAcknowledgment().forEach(t -> lines.add("  Pending ack : " + t));
            if (!lines.isEmpty()) {
                LOG.debug("Scheduler state:");
                lines.forEach(LOG::debug);
            }
        }
    }

    @Override
    public void executeSync(Task aTask)
    {
        try {
            var factory = applicationContext.getAutowireCapableBeanFactory();
            factory.autowireBean(aTask);
            factory.initializeBean(aTask, "transientTask");

            LOG.debug("Starting task (sync): {} ", aTask);
            synchronized (taskListsLock) {
                runningTasks.add(aTask);
            }
            aTask.runSync();
        }
        finally {
            LOG.debug("Ended task (sync) [{}]: {}", aTask, aTask.getMonitor().getState());
            handleTaskEnded(aTask);
        }
    }
}
