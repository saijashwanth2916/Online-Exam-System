package com.exam.controller;


import com.exam.dao.ExamDAO;
import com.exam.model.Exam;
import com.exam.model.Question;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/exams")
@CrossOrigin(originPatterns = "*", allowCredentials = "true")
public class ExamController {


    @Autowired
    private ExamDAO examDAO;

    @GetMapping
    public ResponseEntity<?> getActiveExams(@RequestParam(required = false) String branchId) {
        if (branchId == null || branchId.equals("undefined") || branchId.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid branch selection. Please re-login."));
        }
        try {
            int bid = Integer.parseInt(branchId);
            List<Exam> exams = examDAO.findActiveExamsForBranch(bid);
            return ResponseEntity.ok(exams);
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error: " + e.getMessage()));
        }
    }

    @GetMapping("/{id}/questions")
    public ResponseEntity<?> getQuestions(@PathVariable int id) {
        try {
            List<Question> questions = examDAO.findQuestions(id);
            // Hide correct answers for safety in a real app, 
            // but here we keep it simple as per instructions.
            return ResponseEntity.ok(questions);
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error: " + e.getMessage()));
        }
    }
}
