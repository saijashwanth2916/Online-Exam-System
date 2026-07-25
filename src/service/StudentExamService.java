package com.exam.service;

import com.exam.dao.ExamDAO;
import com.exam.dao.SessionDAO;
import com.exam.model.Exam;
import com.exam.model.Student;
import com.exam.thread.StudentSession;
import com.exam.util.ConsoleUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Student-facing console menu:
 *   - View available exams
 *   - Start / take an exam (submitted to thread pool)
 *   - View past results
 */
public class StudentExamService {

    private final ExamDAO     examDAO    = new ExamDAO();
    private final SessionDAO  sessionDAO = new SessionDAO();
    private final ExecutorService executor;

    public StudentExamService(ExecutorService executor) {
        this.executor = executor;
    }

    public void menu(Student student) {
        while (true) {
            ConsoleUtil.header("STUDENT PANEL  —  " + student.getName()
                    + "  [" + student.getRollNo() + "]");
            System.out.println("  1.  View Available Exams");
            System.out.println("  2.  Start / Take Exam");
            System.out.println("  3.  My Results");
            System.out.println("  4.  Logout");
            ConsoleUtil.separator();

            int choice = ConsoleUtil.promptInt("  Choice: ");
            System.out.println();

            switch (choice) {
                case 1 -> listAvailableExams(student);
                case 2 -> takeExam(student);
                case 3 -> viewMyResults(student);
                case 4 -> { System.out.println("  Goodbye, " + student.getName() + "."); return; }
                default -> System.out.println("  ✗ Invalid choice.");
            }
        }
    }

    // ── 1. List Available Exams ───────────────────────────────────────
    private void listAvailableExams(Student student) {
        try {
            List<Exam> exams = examDAO.findActiveExamsForBranch(student.getBranchId());
            if (exams.isEmpty()) {
                System.out.println("  No active exams available for your branch right now.");
                return;
            }
            ConsoleUtil.separator();
            System.out.printf("  %-4s %-35s %-8s %-8s%n", "ID", "Exam Title", "Duration", "Marks");
            ConsoleUtil.separator();
            for (Exam e : exams) {
                boolean attempted = sessionDAO.hasAttempted(student.getId(), e.getId());
                System.out.printf("  %-4d %-35s %-8d %-8d %s%n",
                        e.getId(), e.getTitle(), e.getDurationMins(),
                        e.getTotalMarks(), attempted ? "[Attempted]" : "");
            }
        } catch (SQLException e) {
            System.out.println("  Error: " + e.getMessage());
        }
    }

    // ── 2. Start Exam ─────────────────────────────────────────────────
    private void takeExam(Student student) {
        try {
            List<Exam> exams = examDAO.findActiveExamsForBranch(student.getBranchId());
            if (exams.isEmpty()) {
                System.out.println("  No active exams available right now.");
                return;
            }
            for (Exam e : exams) {
                System.out.printf("  [%d] %s (%d mins)%n", e.getId(), e.getTitle(), e.getDurationMins());
            }
            int examId = ConsoleUtil.promptInt("  Enter Exam ID (0 to cancel): ");
            if (examId == 0) return;

            Exam exam = examDAO.findById(examId);
            if (exam == null) {
                System.out.println("  ✗ Exam not found.");
                return;
            }
            if (exam.getBranchId() != student.getBranchId()) {
                System.out.println("  ✗ This exam is not assigned to your branch.");
                return;
            }
            if (sessionDAO.hasAttempted(student.getId(), examId)) {
                System.out.println("  ⚠️  You have already attempted this exam. Re-attempts are not allowed.");
                return;
            }

            // Confirm before starting
            String confirm = ConsoleUtil.prompt(
                    "  Start \"" + exam.getTitle() + "\" (" + exam.getDurationMins() +
                    " mins)? [yes/no]: ");
            if (!confirm.equalsIgnoreCase("yes")) {
                System.out.println("  Exam cancelled.");
                return;
            }

            // Create DB session record
            int sessionId = sessionDAO.createSession(student.getId(), examId);
            if (sessionId < 0) {
                System.out.println("  ✗ Could not create exam session. Try again.");
                return;
            }

            System.out.printf("%n  ✅ Session [%d] created. Starting exam now...%n%n", sessionId);

            // Create the StudentSession runnable
            StudentSession session = new StudentSession(student.getId(), examId, sessionId, exam);

            // For the console UX, run it directly in the current thread so the student
            // interacts with it inline. The thread pool is used for concurrent multi-user scenarios.
            // In a server deployment, use: executor.submit(session);
            session.run();

            System.out.println("\n  ─────────────────────────────────────────────────");
            System.out.println("  Exam complete. Results will be processed shortly.");
            System.out.println("  Check 'My Results' after a few seconds.");
            System.out.println("  ─────────────────────────────────────────────────");

        } catch (Exception e) {
            System.out.println("  Error starting exam: " + e.getMessage());
        }
    }

    // ── 3. View My Results ────────────────────────────────────────────
    private void viewMyResults(Student student) {
        try {
            List<String[]> rows = sessionDAO.getStudentResults(student.getId());
            if (rows.isEmpty()) {
                System.out.println("  No results yet. Take an exam first!");
                return;
            }
            System.out.println();
            ConsoleUtil.separator();
            System.out.printf("  %-32s %-6s %-6s %-6s %-5s %-20s%n",
                    "Exam Title", "Score", "Total", "Pct%", "Grade", "Date");
            ConsoleUtil.separator();
            for (String[] r : rows) {
                System.out.printf("  %-32s %-6s %-6s %-6s %-5s %-20s%n",
                        r[0], r[1], r[2], r[3], r[4], r[5]);
            }
            ConsoleUtil.separator();
        } catch (SQLException e) {
            System.out.println("  Error: " + e.getMessage());
        }
    }
}
