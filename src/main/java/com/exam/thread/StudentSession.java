package com.exam.thread;

import com.exam.dao.SessionDAO;
import com.exam.model.Exam;
import com.exam.model.ExamSession;
import com.exam.service.ResultService;
import com.exam.service.SessionRegistry;
import com.exam.service.ExamService;

/**
 * Hardened StudentSession: Idempotent submission, lock-based synchronization, 
 * and guaranteed registry cleanup.
 */
public class StudentSession implements Runnable {

    private final int studentId;
    private final int examId;
    private final int sessionId;
    private final Exam exam;
    
    private final SessionDAO sessionDAO;
    private final ResultService resultService;
    private final SessionRegistry sessionRegistry;
    private final Integer resumedRemainingTime;

    private final Object lock = new Object();
    private volatile boolean submitted = false;
    private TimerThread timerThread;

    public StudentSession(int studentId, int examId, int sessionId, Exam exam, 
                          SessionDAO sessionDAO, ResultService resultService, SessionRegistry sessionRegistry, Integer resumedRemainingTime) {
        this.studentId = studentId;
        this.examId = examId;
        this.sessionId = sessionId;
        this.exam = exam;
        this.sessionDAO = sessionDAO;
        this.resultService = resultService;
        this.sessionRegistry = sessionRegistry;
        this.resumedRemainingTime = resumedRemainingTime;
    }

    public int getStudentId() { return studentId; }
    public int getSessionId() { return sessionId; }
    public int getExamId() { return examId; }

    @Override
    public void run() {
        System.out.printf("  [Session] Starting session for Student %d (Session %d)%n", studentId, sessionId);
        try {
            int durationSec = (resumedRemainingTime != null) ? resumedRemainingTime : (exam.getDurationMins() * 60);
            timerThread = new TimerThread(durationSec, this);
            Thread t = new Thread(timerThread, "Timer-" + sessionId);
            t.setDaemon(true);
            t.start();

            // Wait for signal using private lock
            synchronized (lock) {
                while (!submitted) {
                    lock.wait();
                }
            }

            System.out.printf("  [Session] Finalizing Student %d...%n", studentId);
            finalizeSession();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            autoSubmit();
        } finally {
            // Guaranteed cleanup
            sessionRegistry.remove(sessionId);
            System.out.printf("  [Session] Cleaned up Student %d thread.%n", studentId);
        }
    }

    public void manualSubmit() {
        synchronized (lock) {
            if (submitted) return; // Idempotent check
            submitted = true;
            if (timerThread != null) timerThread.cancel();
            System.out.printf("  [Session] Manual submission for Student %d.%n", studentId);
            lock.notifyAll();
        }
    }

    public void autoSubmit() {
        synchronized (lock) {
            if (submitted) return; // Idempotent check
            submitted = true;
            System.out.printf("  [Session] Auto submission (timeout) for Student %d.%n", studentId);
            lock.notifyAll();
        }
    }

    private void finalizeSession() {
        try {
            ExamSession.Status status = ExamSession.Status.SUBMITTED; 
            // ResultProcessor will handle grading. 
            // Note: status update here is not transactional but is a single DB call.
            sessionDAO.updateStatus(sessionId, status);
            resultService.enqueue(sessionId);
        } catch (Exception e) {
            System.err.println("  [Session] Finalize Error: " + e.getMessage());
        }
    }
}
