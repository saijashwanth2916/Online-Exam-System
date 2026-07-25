package com.exam.thread;

import com.exam.dao.ExamDAO;
import com.exam.dao.SessionDAO;
import com.exam.model.Exam;
import com.exam.model.ExamSession;
import com.exam.model.Question;
import com.exam.service.ResultService;
import com.exam.service.SessionMonitor;
import com.exam.util.ConsoleUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a single student's exam attempt, running in its own thread.
 * Manages: question display → answer collection → timer → submission.
 */
public class StudentSession implements Runnable {

    private final int studentId;
    private final int examId;
    private final int sessionId;
    private final Exam exam;

    private volatile boolean submitted = false;
    private TimerThread timerThread;
    private Thread timerThreadRef;

    // Stores answers: questionId → selected option
    private final Map<Integer, Character> answers = new HashMap<>();

    private final SessionDAO sessionDAO = new SessionDAO();
    private final ExamDAO examDAO       = new ExamDAO();

    public StudentSession(int studentId, int examId, int sessionId, Exam exam) {
        this.studentId = studentId;
        this.examId    = examId;
        this.sessionId = sessionId;
        this.exam      = exam;
    }

    public int getStudentId() { return studentId; }

    @Override
    public void run() {
        SessionMonitor.register(sessionId);
        try {
            // 1. Fetch questions via JDBC
            List<Question> questions = examDAO.findQuestions(examId);
            if (questions.isEmpty()) {
                System.out.println("  No questions found for this exam.");
                return;
            }

            // 2. Start server-side timer
            int durationSec = exam.getDurationMins() * 60;
            timerThread    = new TimerThread(durationSec, this);
            timerThreadRef = new Thread(timerThread, "Timer-Student-" + studentId);
            timerThreadRef.setDaemon(true);
            timerThreadRef.start();

            // 3. Present questions interactively
            conductExam(questions);

        } catch (Exception e) {
            System.out.println("  [Error] Session error: " + e.getMessage());
            autoSubmit();
        } finally {
            SessionMonitor.complete(sessionId);
        }
    }

    private void conductExam(List<Question> questions) {
        ConsoleUtil.header("EXAM: " + exam.getTitle());
        System.out.printf("  Duration: %d minutes | Total Marks: %d%n",
                exam.getDurationMins(), exam.getTotalMarks());
        System.out.println("  Type A/B/C/D to answer. Type 'submit' to finish early.");
        ConsoleUtil.separator();

        int i = 1;
        for (Question q : questions) {
            if (submitted) break;

            q.display(i++);

            String input;
            while (true) {
                input = ConsoleUtil.prompt("  Your answer (A/B/C/D or 'submit'): ").toUpperCase();

                if (submitted) {
                    System.out.println("  Time expired — exam auto-submitted.");
                    return;
                }

                if (input.equals("SUBMIT")) {
                    manualSubmit();
                    return;
                }

                if (input.equals("A") || input.equals("B") ||
                    input.equals("C") || input.equals("D")) {
                    answers.put(q.getId(), input.charAt(0));
                    System.out.println("  ✓ Answer recorded.");
                    break;
                }

                System.out.println("  ✗ Invalid input. Enter A, B, C, D, or 'submit'.");
            }
        }

        // All questions answered
        if (!submitted) {
            manualSubmit();
        }
    }

    /** Called when the student types 'submit' or answers all questions. */
    public synchronized void manualSubmit() {
        if (!submitted) {
            submitted = true;
            if (timerThread != null) timerThread.cancel();
            System.out.printf("%n  ✅ Manual submission by Student %d.%n", studentId);
            persistAndEnqueue(ExamSession.Status.SUBMITTED);
        }
    }

    /** Called by TimerThread when time expires. */
    public synchronized void autoSubmit() {
        if (!submitted) {
            submitted = true;
            System.out.printf("%n  🔴 Auto-submit triggered for Student %d.%n", studentId);
            persistAndEnqueue(ExamSession.Status.AUTO_SUBMITTED);
        }
    }

    private void persistAndEnqueue(ExamSession.Status status) {
        try {
            // Persist each answer to DB
            for (Map.Entry<Integer, Character> entry : answers.entrySet()) {
                sessionDAO.saveAnswer(sessionId, entry.getKey(), entry.getValue());
            }
            // Update session status
            sessionDAO.updateStatus(sessionId, status);
            // Push to result queue
            ResultService.enqueue(sessionId);
        } catch (Exception e) {
            System.out.println("  [Error] Failed to persist answers: " + e.getMessage());
        }
    }
}
