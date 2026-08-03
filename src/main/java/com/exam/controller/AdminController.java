package com.exam.controller;

import com.exam.dao.ExamDAO;
import com.exam.dao.SessionDAO;
import com.exam.dao.StudentDAO;
import com.exam.model.Exam;
import com.exam.model.ExamSession;
import com.exam.model.Question;
import com.exam.model.Student;
import com.exam.service.ResultService;
import com.exam.service.SessionRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(originPatterns = "*", allowCredentials = "true")
public class AdminController {


    @Autowired
    private SessionDAO sessionDAO;

    @Autowired
    private StudentDAO studentDAO;

    @Autowired
    private ExamDAO examDAO;

    @Autowired
    private com.exam.dao.CoordinatorDAO coordinatorDAO;

    @Autowired
    private SessionRegistry sessionRegistry;

    @Autowired
    private ResultService resultService;

    @Autowired
    private com.exam.service.EmailService emailService;

    @Autowired
    private ThreadPoolExecutor executor;

    @GetMapping("/live")
    public ResponseEntity<?> getLiveMetrics(jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            Map<String, Object> metrics = new HashMap<>();
            metrics.put("activeSessions", sessionRegistry.count());
            metrics.put("completedSessions", sessionDAO.countSessionsByStatus(ExamSession.Status.SUBMITTED));
            metrics.put("pendingResults", resultService.pending());
            metrics.put("poolActiveThreads", executor.getActiveCount());
            metrics.put("poolQueueSize", executor.getQueue().size());
            return ResponseEntity.ok(metrics);
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getAdminStats(jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            int total = studentDAO.countTotalStudents();
            int attempted = sessionDAO.countAttemptedStudents();
            Map<String, Integer> stats = new HashMap<>();
            stats.put("totalStudents", total);
            stats.put("attemptedStudents", attempted);
            stats.put("notAttemptedStudents", total - attempted);
            return ResponseEntity.ok(stats);
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    @GetMapping("/top-student")
    public ResponseEntity<?> getTopStudent(jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            List<Map<String, Object>> top = sessionDAO.getTopScorer();
            if (top.isEmpty()) return ResponseEntity.status(404).body(Map.of("message", "No results found."));
            return ResponseEntity.ok(top.get(0));
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    @GetMapping("/results")
    public ResponseEntity<?> getAllResults(jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            List<Map<String, Object>> results = sessionDAO.getAllResults();
            return ResponseEntity.ok(results);
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    @GetMapping("/all-students")
    public ResponseEntity<?> getAllStudents(jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            List<Student> list = studentDAO.findAll();
            return ResponseEntity.ok(list);
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    @GetMapping("/active-sessions")
    public ResponseEntity<?> getActiveSessions(jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            java.util.Collection<com.exam.thread.StudentSession> sessions = sessionRegistry.getActiveSessions().values();
            java.util.List<Map<String, Object>> list = new java.util.ArrayList<>();
            for (com.exam.thread.StudentSession session : sessions) {
                Map<String, Object> map = new HashMap<>();
                map.put("studentId", session.getStudentId());
                map.put("sessionId", session.getSessionId());
                // For richness, we try to fetch names
                Student s = studentDAO.findById(session.getStudentId());
                map.put("studentName", s != null ? s.getName() : "Unknown");
                Exam e = examDAO.findById(session.getExamId());
                map.put("examId", session.getExamId());
                map.put("examTitle", e != null ? e.getTitle() : "Unknown");
                list.add(map);
            }
            return ResponseEntity.ok(list);
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    @GetMapping("/pending-students")
    public ResponseEntity<?> getPendingStudents(@RequestParam(required = false, defaultValue = "0") int branchId, jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            List<Student> list;
            if (branchId > 0) {
                list = studentDAO.findUnverifiedByBranch(branchId);
            } else {
                list = studentDAO.findAllUnverified();
            }
            return ResponseEntity.ok(list);
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    @PostMapping("/verify-student")
    public ResponseEntity<?> verifyStudent(@RequestBody Map<String, Integer> requestBody, jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            int id = requestBody.get("id");
            studentDAO.verifyStudent(id);
            // Send simulated approval email
            try {
                com.exam.model.Student student = studentDAO.findById(id);
                if (student != null) emailService.sendRegistrationApprovalEmail(student);
            } catch (Exception emailErr) {
                System.err.println("Email notification failed: " + emailErr.getMessage());
            }
            return ResponseEntity.ok(Map.of("message", "Student verified."));
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    @DeleteMapping("/student/{id}")
    public ResponseEntity<?> deleteStudent(@PathVariable int id, jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            studentDAO.deleteStudent(id);
            return ResponseEntity.ok(Map.of("message", "Student deleted successfully."));
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    @PostMapping("/create-exam")

    public ResponseEntity<?> createExam(@RequestBody Map<String, Object> requestBody, jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            Exam e = new Exam();
            e.setTitle((String) requestBody.get("title"));
            e.setBranchId((int) requestBody.get("branchId"));
            e.setDurationMins((int) requestBody.get("durationMins"));
            e.setTotalMarks((int) requestBody.get("totalMarks"));
            e.setQuestionsToServe((int) requestBody.getOrDefault("questionsToServe", 0));
            e.setStartTime(LocalDateTime.parse((String) requestBody.get("startTime")));
            e.setEndTime(LocalDateTime.parse((String) requestBody.get("endTime")));
            e.setActive(true);
            
            if (requestBody.containsKey("passcode") && !((String) requestBody.get("passcode")).trim().isEmpty()) {
                e.setPasscode((String) requestBody.get("passcode"));
            }

            int id = examDAO.saveExam(e);
            return ResponseEntity.ok(Map.of("id", id));
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    @PostMapping("/add-question")
    public ResponseEntity<?> addQuestion(@RequestBody Question q, jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            examDAO.saveQuestion(q);
            return ResponseEntity.ok(Map.of("message", "Question added."));
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    private boolean validateAdmin(jakarta.servlet.http.HttpServletRequest request) {
        String key = request.getHeader("X-ADMIN-KEY");
        return "admin123".equals(key);
    }

    @PostMapping("/create-admin")
    public ResponseEntity<?> createAdmin(@RequestBody Map<String, String> requestBody, jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            int branchId = Integer.parseInt(requestBody.getOrDefault("branchId", "1"));
            int id = coordinatorDAO.createCoordinator(
                requestBody.get("name"),
                requestBody.get("email"),
                requestBody.get("password"),
                branchId
            );
            return ResponseEntity.ok(Map.of("message", "Admin created successfully.", "id", id));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error or invalid data."));
        }
    }

    @GetMapping("/question-stats")
    public ResponseEntity<?> getQuestionStats(jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            return ResponseEntity.ok(sessionDAO.getQuestionStats());
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    @GetMapping("/student-history/{id}")
    public ResponseEntity<?> getStudentHistory(@PathVariable int id, jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            return ResponseEntity.ok(sessionDAO.getStudentHistory(id));
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    private ResponseEntity<?> unauthorized() {
        return ResponseEntity.status(403).body(Map.of("message", "Forbidden: Invalid Admin Key."));
    }

    @GetMapping("/sessions/{id}/logs")
    public ResponseEntity<?> getSessionLogs(@PathVariable int id, jakarta.servlet.http.HttpServletRequest request) {
        if (!validateAdmin(request)) return unauthorized();
        try {
            return ResponseEntity.ok(sessionDAO.getLogs(id));
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }
}
