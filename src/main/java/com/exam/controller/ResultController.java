package com.exam.controller;

import com.exam.dao.SessionDAO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/results")
@CrossOrigin(originPatterns = "*", allowCredentials = "true")
public class ResultController {


    @Autowired
    private SessionDAO sessionDAO;

    @GetMapping("/student/{id}")
    public ResponseEntity<?> getStudentResults(@PathVariable int id) {
        try {
            List<String[]> results = sessionDAO.getStudentResults(id);
            return ResponseEntity.ok(results);
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error: " + e.getMessage()));
        }
    }
}
