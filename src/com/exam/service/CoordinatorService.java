package com.exam.service;

import com.exam.dao.CoordinatorDAO;
import com.exam.dao.ExamDAO;
import com.exam.dao.SessionDAO;
import com.exam.dao.StudentDAO;
import com.exam.model.Coordinator;
import com.exam.model.Exam;
import com.exam.model.Question;
import com.exam.model.Student;
import com.exam.util.ConsoleUtil;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * All coordinator actions:
 *   - Verify / revoke student access
 *   - Create exams
 *   - Add questions to exams
 *   - View exam results
 *   - Monitor active sessions
 */
public class CoordinatorService {

    private final StudentDAO     studentDAO = new StudentDAO();
    private final ExamDAO        examDAO    = new ExamDAO();
    private final SessionDAO     sessionDAO = new SessionDAO();
    private final CoordinatorDAO coordDAO   = new CoordinatorDAO();

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    public void menu(Coordinator coord) {
        while (true) {
            ConsoleUtil.header("COORDINATOR PANEL  —  " + coord.getName());
            System.out.println("  1.  Verify Pending Students");
            System.out.println("  2.  Revoke Student Access");
            System.out.println("  3.  View All Branch Students");
            System.out.println("  4.  Create New Exam");
            System.out.println("  5.  Add Question to Exam");
            System.out.println("  6.  View Exam List");
            System.out.println("  7.  View Exam Results");
            System.out.println("  8.  Live Session Monitor");
            System.out.println("  9.  Logout");
            ConsoleUtil.separator();

            int choice = ConsoleUtil.promptInt("  Choice: ");
            System.out.println();

            switch (choice) {
                case 1 -> verifyStudents(coord);
                case 2 -> revokeStudent(coord);
                case 3 -> listStudents(coord);
                case 4 -> createExam(coord);
                case 5 -> addQuestion(coord);
                case 6 -> listExams(coord);
                case 7 -> viewResults(coord);
                case 8 -> liveMonitor();
                case 9 -> { System.out.println("  Goodbye, " + coord.getName() + "."); return; }
                default -> System.out.println("  ✗ Invalid choice. Try again.");
            }
        }
    }

    // ── 1. Verify Students ─────────────────────────────────────────────
    private void verifyStudents(Coordinator coord) {
        try {
            List<Student> pending = studentDAO.findUnverifiedByBranch(coord.getBranchId());
            if (pending.isEmpty()) {
                System.out.println("  ✅ No pending verifications for your branch.");
                return;
            }

            System.out.println("  Pending Verification:");
            ConsoleUtil.separator();
            System.out.printf("  %-5s %-22s %-14s %-30s%n", "ID", "Name", "Roll No", "Email");
            ConsoleUtil.separator();
            for (Student s : pending) {
                System.out.printf("  %-5d %-22s %-14s %-30s%n",
                        s.getId(), s.getName(), s.getRollNo(), s.getEmail());
            }

            int id = ConsoleUtil.promptInt("\n  Enter Student ID to verify (0 = cancel): ");
            if (id == 0) return;

            if (studentDAO.verify(id)) {
                System.out.println("  ✅ Student [" + id + "] verified — exam access granted.");
            } else {
                System.out.println("  ✗ Could not verify. Check the ID.");
            }
        } catch (SQLException e) {
            System.out.println("  Error: " + e.getMessage());
        }
    }

    // ── 2. Revoke Student ──────────────────────────────────────────────
    private void revokeStudent(Coordinator coord) {
        try {
            List<Student> students = studentDAO.findByBranch(coord.getBranchId());
            students = students.stream().filter(Student::isVerified).toList();
            if (students.isEmpty()) {
                System.out.println("  No verified students found.");
                return;
            }
            for (Student s : students) {
                System.out.printf("  [%d] %s | %s%n", s.getId(), s.getName(), s.getRollNo());
            }
            int id = ConsoleUtil.promptInt("  Enter Student ID to revoke (0 = cancel): ");
            if (id == 0) return;

            if (studentDAO.revoke(id)) {
                System.out.println("  ✅ Access revoked for student [" + id + "].");
            } else {
                System.out.println("  ✗ Could not revoke. Check the ID.");
            }
        } catch (SQLException e) {
            System.out.println("  Error: " + e.getMessage());
        }
    }

    // ── 3. List Students ───────────────────────────────────────────────
    private void listStudents(Coordinator coord) {
        try {
            List<Student> students = studentDAO.findByBranch(coord.getBranchId());
            if (students.isEmpty()) {
                System.out.println("  No students registered in your branch.");
                return;
            }
            ConsoleUtil.separator();
            System.out.printf("  %-5s %-22s %-14s %-30s %-8s%n",
                    "ID", "Name", "Roll No", "Email", "Status");
            ConsoleUtil.separator();
            for (Student s : students) {
                System.out.printf("  %-5d %-22s %-14s %-30s %-8s%n",
                        s.getId(), s.getName(), s.getRollNo(), s.getEmail(),
                        s.isVerified() ? "✅ OK" : "⏳ Pending");
            }
        } catch (SQLException e) {
            System.out.println("  Error: " + e.getMessage());
        }
    }

    // ── 4. Create Exam ─────────────────────────────────────────────────
    private void createExam(Coordinator coord) {
        ConsoleUtil.header("CREATE EXAM");
        try {
            String title    = ConsoleUtil.prompt("  Exam Title          : ");
            int    duration = ConsoleUtil.promptInt("  Duration (minutes)  : ");

            LocalDateTime start, end;
            while (true) {
                try {
                    String startStr = ConsoleUtil.prompt("  Start (yyyy-MM-ddTHH:mm): ");
                    String endStr   = ConsoleUtil.prompt("  End   (yyyy-MM-ddTHH:mm): ");
                    start = LocalDateTime.parse(startStr, FMT);
                    end   = LocalDateTime.parse(endStr, FMT);
                    if (end.isAfter(start)) break;
                    System.out.println("  ✗ End time must be after start time.");
                } catch (DateTimeParseException e) {
                    System.out.println("  ✗ Invalid format. Use: 2025-06-15T10:00");
                }
            }

            Exam exam = new Exam();
            exam.setTitle(title);
            exam.setBranchId(coord.getBranchId());
            exam.setDurationMins(duration);
            exam.setTotalMarks(0);
            exam.setStartTime(start);
            exam.setEndTime(end);
            exam.setActive(true);

            int examId = examDAO.create(exam, coord.getId());
            if (examId > 0) {
                System.out.printf("  ✅ Exam created successfully! Exam ID: %d%n", examId);
                System.out.println("  👉 Use option 5 to add questions to this exam.");
            } else {
                System.out.println("  ✗ Exam creation failed.");
            }
        } catch (Exception e) {
            System.out.println("  Error: " + e.getMessage());
        }
    }

    // ── 5. Add Question ────────────────────────────────────────────────
    private void addQuestion(Coordinator coord) {
        ConsoleUtil.header("ADD QUESTION TO EXAM");
        try {
            listExams(coord);
            int examId = ConsoleUtil.promptInt("  Exam ID: ");

            Exam exam = examDAO.findById(examId);
            if (exam == null || exam.getBranchId() != coord.getBranchId()) {
                System.out.println("  ✗ Exam not found or not in your branch.");
                return;
            }

            int count = ConsoleUtil.promptInt("  How many questions to add? ");
            for (int i = 0; i < count; i++) {
                System.out.printf("%n  --- Question %d of %d ---%n", i + 1, count);

                Question q = new Question();
                q.setExamId(examId);
                q.setQuestionText(ConsoleUtil.prompt("  Question Text : "));
                q.setOptionA(ConsoleUtil.prompt("  Option A      : "));
                q.setOptionB(ConsoleUtil.prompt("  Option B      : "));
                q.setOptionC(ConsoleUtil.prompt("  Option C      : "));
                q.setOptionD(ConsoleUtil.prompt("  Option D      : "));

                char correct;
                while (true) {
                    String ans = ConsoleUtil.prompt("  Correct Answer (A/B/C/D): ").toUpperCase();
                    if (ans.matches("[ABCD]")) { correct = ans.charAt(0); break; }
                    System.out.println("  ✗ Enter A, B, C, or D only.");
                }
                q.setCorrectAnswer(correct);
                q.setMarks(ConsoleUtil.promptInt("  Marks         : "));

                examDAO.addQuestion(q);
                System.out.println("  ✅ Question added.");
            }
            // Recalculate total marks
            examDAO.recalcTotalMarks(examId);
            System.out.printf("%n  ✅ Done. Total marks for exam updated.%n");

        } catch (Exception e) {
            System.out.println("  Error: " + e.getMessage());
        }
    }

    // ── 6. List Exams ──────────────────────────────────────────────────
    private void listExams(Coordinator coord) {
        try {
            List<Exam> exams = examDAO.findByBranch(coord.getBranchId());
            if (exams.isEmpty()) {
                System.out.println("  No exams found for your branch.");
                return;
            }
            ConsoleUtil.separator();
            System.out.printf("  %-4s %-30s %-6s %-6s %-20s%n",
                    "ID", "Title", "Mins", "Marks", "Start");
            ConsoleUtil.separator();
            for (Exam e : exams) {
                System.out.printf("  %-4d %-30s %-6d %-6d %-20s%n",
                        e.getId(), e.getTitle(), e.getDurationMins(),
                        e.getTotalMarks(), e.getStartTime().format(FMT));
            }
        } catch (SQLException e) {
            System.out.println("  Error: " + e.getMessage());
        }
    }

    // ── 7. View Results ────────────────────────────────────────────────
    private void viewResults(Coordinator coord) {
        try {
            listExams(coord);
            int examId = ConsoleUtil.promptInt("  Enter Exam ID: ");

            List<String[]> rows = sessionDAO.getExamResults(examId);
            if (rows.isEmpty()) {
                System.out.println("  No results available yet.");
                return;
            }
            System.out.println();
            ConsoleUtil.separator();
            System.out.printf("  %-22s %-14s %-6s %-6s %-6s %-5s%n",
                    "Student Name", "Roll No", "Score", "Total", "Pct%", "Grade");
            ConsoleUtil.separator();
            for (String[] r : rows) {
                System.out.printf("  %-22s %-14s %-6s %-6s %-6s %-5s%n",
                        r[0], r[1], r[2], r[3], r[4], r[5]);
            }
            ConsoleUtil.separator();
            System.out.printf("  Total students appeared: %d%n", rows.size());
        } catch (Exception e) {
            System.out.println("  Error: " + e.getMessage());
        }
    }

    // ── 8. Live Monitor ────────────────────────────────────────────────
    private void liveMonitor() {
        System.out.println("  ╔═══════════════════════════════╗");
        System.out.println("  ║      LIVE SESSION MONITOR     ║");
        System.out.println("  ╚═══════════════════════════════╝");
        System.out.printf("  Active Sessions : %d%n", SessionMonitor.getActiveCount());
        System.out.printf("  Completed       : %d%n", SessionMonitor.getCompletedCount());
        System.out.printf("  Results Pending : %d%n", ResultService.pending());
        if (!SessionMonitor.getActiveSessions().isEmpty()) {
            System.out.print("  Session IDs     : ");
            System.out.println(SessionMonitor.getActiveSessions());
        }
    }
}
