package com.exam.controller;

import com.exam.dao.StudentDAO;
import com.exam.model.Student;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(originPatterns = "*", allowCredentials = "true")
public class AuthController {


    @Autowired
    private StudentDAO studentDAO;

    @Autowired
    private com.exam.dao.CoordinatorDAO coordinatorDAO;

    @PostMapping("/admin-login")
    public ResponseEntity<?> adminLogin(@RequestBody Map<String, String> credentials) {
        String email = credentials.get("email");
        String password = credentials.get("password") != null ? credentials.get("password").trim() : "";

        try {
            System.out.println("  [Auth] Admin Login Attempt: " + email);
            com.exam.model.Coordinator coordinator = coordinatorDAO.login(email, password);
            if (coordinator != null) {
                System.out.println("  [Auth] Admin Login Success: " + email);
                return ResponseEntity.ok(Map.of(
                    "id", coordinator.getId(),
                    "name", coordinator.getName(),
                    "email", coordinator.getEmail(),
                    "admin", true
                ));
            } else {
                System.out.println("  [Auth] Admin Login Failed (Invalid Credentials): " + email);
                return ResponseEntity.status(401).body(Map.of("message", "Invalid admin credentials."));
            }
        } catch (SQLException e) {
            System.err.println("  [Auth] Admin Login Error: " + e.getMessage());
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credentials) {
        String email = credentials.get("email");
        String password = credentials.get("password");
        
        if (email == null || email.isEmpty() || password == null || password.isEmpty()) {
            return ResponseEntity.status(400).body(Map.of("message", "Email and password are required."));
        }
        
        try {
            Student student = studentDAO.login(email, password);
            if (student != null) {
                if (!student.isVerified()) {
                    return ResponseEntity.status(403).body(Map.of("message", "Account not yet verified."));
                }
                // Return only necessary production fields
                return ResponseEntity.ok(Map.of(
                    "id", student.getId(),
                    "name", student.getName(),
                    "email", student.getEmail(),
                    "rollNo", student.getRollNo(),
                    "branchId", student.getBranchId()
                ));
            } else {
                return ResponseEntity.status(401).body(Map.of("message", "Invalid email or password."));
            }
        } catch (SQLException e) {
            return ResponseEntity.status(500).body(Map.of("message", "Database error."));
        }
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Student student) {
        // Strict Validation
        if (student.getEmail() == null || !student.getEmail().matches("^[\\w-\\.]+@([\\w-]+\\.)+[\\w-]{2,4}$")) {
            throw new IllegalArgumentException("Invalid email format.");
        }
        if (student.getPassword() == null || student.getPassword().isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }
        if (student.getRollNo() == null || student.getRollNo().trim().isEmpty()) {
            throw new IllegalArgumentException("Roll number is required.");
        }

        try {
            // Safe Duplicate Check
            if (studentDAO.existsByEmail(student.getEmail())) {
                return ResponseEntity.status(400).body(Map.of("message", "Email already registered."));
            }
            if (studentDAO.existsByRollNo(student.getRollNo())) {
                return ResponseEntity.status(400).body(Map.of("message", "Roll number already registered."));
            }

            int result = studentDAO.register(student.getName(), student.getEmail(), student.getRollNo(), student.getPassword(), student.getBranchId(), student.getRegistrationNote());
            if (result > 0) {
                return ResponseEntity.ok(Map.of("message", "Registration successful."));
            } else {
                return ResponseEntity.status(500).body(Map.of("message", "Failed to register."));
            }
        } catch (SQLException e) {
            // Already handled in GlobalExceptionHandler, but kept for logic clarity
            throw new RuntimeException(e);
        }
    }
}
