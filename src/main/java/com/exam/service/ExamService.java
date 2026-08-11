package com.exam.service;

import com.exam.dao.ExamDAO;
import com.exam.dao.SessionDAO;
import com.exam.model.Exam;
import com.exam.thread.StudentSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.concurrent.ExecutorService;

@Service
public class ExamService {

    @Autowired
    private SessionDAO sessionDAO;

    @Autowired
    private ExamDAO examDAO;

    @Autowired
    private SessionRegistry sessionRegistry;

    @Autowired
    private ResultService resultService;

    @Autowired
    private ExecutorService executorService;

    /**
     * Hardened session start with validation.
     * Uses Registry cleanup if thread submission fails.
     */
    public com.exam.model.ExamSession startExamSession(int studentId, int examId, String providedPasscode) throws Exception {
        // 1. Validations
        Exam exam = examDAO.findById(examId);
        if (exam == null) throw new IllegalArgumentException("Exam not found");
        if (!exam.isActive()) throw new IllegalStateException("Exam is not active");

        // Passcode validation
        if (exam.getPasscode() != null && !exam.getPasscode().trim().isEmpty()) {
            if (providedPasscode == null || !providedPasscode.equals(exam.getPasscode())) {
                throw new IllegalStateException("Invalid Exam Passcode");
            }
        }
        
        // Auto-Resume Check
        com.exam.model.ExamSession existingSession = sessionDAO.getActiveSession(studentId, examId);
        if (existingSession != null) {
            System.out.printf("  [Session] Resuming session %d for Student %d%n", existingSession.getId(), studentId);
            // Ensure thread is running
            if (!sessionRegistry.isActive(existingSession.getId())) {
                StudentSession session = new StudentSession(
                        studentId, examId, existingSession.getId(), exam,
                        sessionDAO, resultService, sessionRegistry, existingSession.getRemainingTime()
                );
                sessionRegistry.register(existingSession.getId(), session);
                try {
                    executorService.submit(session);
                } catch (Exception e) {
                    sessionRegistry.remove(existingSession.getId());
                    throw e;
                }
            }
            return existingSession;
        }

        if (sessionDAO.hasAttempted(studentId, examId)) {
            throw new IllegalStateException("Exam already attempted");
        }

        // 2. Create session in DB
        int sessionId = sessionDAO.createSession(studentId, examId);
        if (sessionId == -1) throw new SQLException("Failed to create session in DB");

        // 3. Create thread
        StudentSession session = new StudentSession(
                studentId, examId, sessionId, exam,
                sessionDAO, resultService, sessionRegistry, null
        );

        // 4. Register and Submit
        sessionRegistry.register(sessionId, session);
        try {
            executorService.submit(session);
        } catch (Exception e) {
            sessionRegistry.remove(sessionId);
            throw e; // Thread pool might be full (RejectedExecutionException)
        }

        com.exam.model.ExamSession newSession = new com.exam.model.ExamSession();
        newSession.setId(sessionId);
        return newSession;
    }

    /**
     * Transactional finalization of session to ensure data consistency.
     */
    @Transactional
    public void finalizeSessionStatus(int sessionId, com.exam.model.ExamSession.Status status) throws SQLException {
        sessionDAO.updateStatus(sessionId, status);
    }
}
