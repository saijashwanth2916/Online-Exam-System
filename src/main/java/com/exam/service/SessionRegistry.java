package com.exam.service;

import com.exam.thread.StudentSession;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks active student sessions to allow REST API interaction.
 */
@Service
public class SessionRegistry {
    private final Map<Integer, StudentSession> activeSessions = new ConcurrentHashMap<>();

    public void register(int sessionId, StudentSession session) {
        activeSessions.put(sessionId, session);
    }

    public StudentSession get(int sessionId) {
        return activeSessions.get(sessionId);
    }

    public void remove(int sessionId) {
        activeSessions.remove(sessionId);
    }

    public boolean isActive(int sessionId) {
        return activeSessions.containsKey(sessionId);
    }

    public int count() {
        return activeSessions.size();
    }

    public Map<Integer, StudentSession> getActiveSessions() {
        return activeSessions;
    }
}
