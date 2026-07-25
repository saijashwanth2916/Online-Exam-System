package com.exam.service;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lightweight monitor: tracks active sessions + completion count.
 */
public class SessionMonitor {

    private static final Set<Integer> activeSessions =
            Collections.newSetFromMap(new ConcurrentHashMap<>());

    private static final AtomicInteger completedCount = new AtomicInteger(0);

    private SessionMonitor() {}

    public static void register(int sessionId) {
        activeSessions.add(sessionId);
        System.out.printf("  [Monitor] Session %d started. Active: %d%n",
                sessionId, activeSessions.size());
    }

    public static void complete(int sessionId) {
        activeSessions.remove(sessionId);
        completedCount.incrementAndGet();
        System.out.printf("  [Monitor] Session %d completed. Active: %d | Total done: %d%n",
                sessionId, activeSessions.size(), completedCount.get());
    }

    public static Set<Integer> getActiveSessions() {
        return Collections.unmodifiableSet(activeSessions);
    }

    public static int getActiveCount()    { return activeSessions.size(); }
    public static int getCompletedCount() { return completedCount.get(); }
}
