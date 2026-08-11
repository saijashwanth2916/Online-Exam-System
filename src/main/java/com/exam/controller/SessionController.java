package com.exam.controller;

import com.exam.dao.ExamDAO;
import com.exam.dao.SessionDAO;
import com.exam.service.ExamService;
import com.exam.service.SessionRegistry;
import com.exam.thread.StudentSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/sessions")
@CrossOrigin(originPatterns = "*", allowCredentials = "true")
public class SessionController {


    @Autowired
    private SessionDAO sessionDAO;

    @Autowired
    private ExamService examService;

    @Autowired
    private ExamDAO examDAO;

    @Autowired
    private SessionRegistry sessionRegistry;

    @PostMapping("/start")
    public ResponseEntity<?> startSession(@RequestBody Map<String, Object> request) {
        int studentId = (int) request.get("studentId");
        int examId = (int) request.get("examId");
        String passcode = (String) request.get("passcode");

        try {
            com.exam.model.ExamSession examSession = examService.startExamSession(studentId, examId, passcode);
            
            java.util.Map<String, Object> responseMap = new java.util.HashMap<>();
            responseMap.put("sessionId", examSession.getId());
            responseMap.put("message", "Exam session started.");
            
            if (examSession.getSavedState() != null) {
                responseMap.put("savedState", examSession.getSavedState());
                responseMap.put("remainingTime", examSession.getRemainingTime());
            }

            return ResponseEntity.ok(responseMap);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(400).body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("message", "Internal server error: " + e.getMessage()));
        }
    }

    @PostMapping("/{id}/answer")
    public ResponseEntity<?> recordAnswer(@PathVariable int id, @RequestBody Map<String, Object> request) {
        if (!sessionRegistry.isActive(id)) {
            return ResponseEntity.status(404).body(Map.of("message", "Active session not found or already submitted."));
        }

        int questionId = (int) request.get("questionId");
        String optionStr = (String) request.get("option");
        char option = optionStr.charAt(0);

        try {
            sessionDAO.saveAnswer(id, questionId, option);
            return ResponseEntity.ok("Answer recorded.");
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error: " + e.getMessage()));
        }
    }

    // Shared cheat flag store accessible by ResultProcessor
    public static final ConcurrentHashMap<Integer, Boolean> cheatFlags = new ConcurrentHashMap<>();

    @PostMapping("/{id}/submit")
    public ResponseEntity<?> submitExam(@PathVariable int id, @RequestBody(required = false) Map<String, Object> body) {
        StudentSession session = sessionRegistry.get(id);
        if (session == null) {
            return ResponseEntity.status(404).body(Map.of("message", "Active session not found."));
        }

        // Check if the frontend flagged cheating
        if (body != null && Boolean.TRUE.equals(body.get("cheatFlag"))) {
            cheatFlags.put(id, true);
            System.out.printf("  [Anti-Cheat] ⚠️ Session %d flagged for CHEATING.%n", id);
        }
        
        session.manualSubmit();
        return ResponseEntity.ok("Exam submitted successfully.");
    }

    @GetMapping("/{id}/status")
    public ResponseEntity<?> getSessionStatus(@PathVariable int id) {
        try {
            com.exam.model.ExamSession session = sessionDAO.getSessionBySessionId(id);
            if (session == null) {
                return ResponseEntity.status(404).body(Map.of("message", "Session not found."));
            }

            int durationMins = examDAO.getDurationMins(session.getExamId());
            long startedEpoch = session.getStartedAt().atZone(java.time.ZoneId.systemDefault()).toEpochSecond();
            long nowEpoch = java.time.LocalDateTime.now().atZone(java.time.ZoneId.systemDefault()).toEpochSecond();
            
            long remainingSeconds = (durationMins * 60L) - (nowEpoch - startedEpoch);
            if (remainingSeconds < 0) remainingSeconds = 0;

            Map<String, Object> status = new java.util.HashMap<>();
            status.put("submitted", session.getStatus() != com.exam.model.ExamSession.Status.IN_PROGRESS);
            status.put("status", session.getStatus());
            status.put("examId", session.getExamId());
            status.put("startTime", session.getStartedAt().toString());
            status.put("duration", durationMins);
            status.put("remainingSeconds", remainingSeconds);
            
            return ResponseEntity.ok(status);
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error: " + e.getMessage()));
        }
    }
    
    @GetMapping("/{id}/analytics")
    public ResponseEntity<?> getAnalytics(@PathVariable int id, @RequestParam int examId, @RequestParam int score) {
        try {
            double percentile = sessionDAO.getPercentile(examId, score);
            java.util.List<Map<String, Object>> topicBreakdown = sessionDAO.getTopicBreakdown(id);

            Map<String, Object> analytics = new java.util.HashMap<>();
            analytics.put("percentile", percentile);
            analytics.put("topics", topicBreakdown);
            
            return ResponseEntity.ok(analytics);
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error: " + e.getMessage()));
        }
    }

    @PostMapping("/{id}/log")
    public ResponseEntity<?> logActivity(@PathVariable int id, @RequestBody Map<String, String> request) {
        if (!sessionRegistry.isActive(id)) {
            return ResponseEntity.status(404).body(Map.of("message", "Active session not found."));
        }
        try {
            String action = request.get("action");
            if (action != null && !action.trim().isEmpty()) {
                sessionDAO.logActivity(id, action);
                System.out.printf("  [Anti-Cheat] ⚠️ Session %d flagged: %s%n", id, action);
            }
            return ResponseEntity.ok(Map.of("message", "Logged successfully."));
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error: " + e.getMessage()));
        }
    }

    @PostMapping("/{id}/save")
    public ResponseEntity<?> saveState(@PathVariable int id, @RequestBody Map<String, Object> request) {
        if (!sessionRegistry.isActive(id)) {
            return ResponseEntity.status(404).body(Map.of("message", "Active session not found."));
        }
        try {
            String savedState = (String) request.get("savedState");
            Integer remainingTime = null;
            if (request.get("remainingTime") instanceof Number) {
                remainingTime = ((Number) request.get("remainingTime")).intValue();
            }
            
            if (savedState != null && remainingTime != null) {
                sessionDAO.saveState(id, savedState, remainingTime);
            }
            return ResponseEntity.ok(Map.of("message", "State saved successfully."));
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error: " + e.getMessage()));
        }
    }
}
