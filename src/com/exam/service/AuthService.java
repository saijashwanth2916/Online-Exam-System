package com.exam.service;

import com.exam.dao.CoordinatorDAO;
import com.exam.dao.StudentDAO;
import com.exam.model.Coordinator;
import com.exam.model.Student;
import com.exam.util.ConsoleUtil;

import java.sql.SQLException;

/**
 * Handles student registration/login and coordinator login.
 */
public class AuthService {

    private final StudentDAO     studentDAO     = new StudentDAO();
    private final CoordinatorDAO coordinatorDAO = new CoordinatorDAO();

    // ── STUDENT ──────────────────────────────────────────────────────────

    public Student studentRegister() {
        ConsoleUtil.header("STUDENT REGISTRATION");
        try {
            String name     = ConsoleUtil.prompt("  Full Name      : ");
            String email    = ConsoleUtil.prompt("  Email          : ");
            String rollNo   = ConsoleUtil.prompt("  Roll Number    : ");
            int    branchId = ConsoleUtil.promptInt("  Branch ID      : ");
            String pass     = ConsoleUtil.prompt("  Password       : ");

            if (name.isEmpty() || email.isEmpty() || rollNo.isEmpty() || pass.isEmpty()) {
                System.out.println("  ✗ All fields are required.");
                return null;
            }

            int id = studentDAO.register(name, email, rollNo, pass, branchId);
            if (id > 0) {
                System.out.println("\n  ✅ Registration successful! Student ID: " + id);
                System.out.println("  ⚠️  Your account must be verified by your branch coordinator.");
                System.out.println("     Contact: " + coordinatorDAO.getBranchName(branchId) + " branch office.");
                return studentDAO.findById(id);
            } else {
                System.out.println("  ✗ Registration failed. Email or Roll No may already exist.");
            }
        } catch (SQLException e) {
            if (e.getMessage().contains("Duplicate")) {
                System.out.println("  ✗ Email or Roll Number already registered.");
            } else {
                System.out.println("  ✗ Database error: " + e.getMessage());
            }
        }
        return null;
    }

    public Student studentLogin() {
        ConsoleUtil.header("STUDENT LOGIN");
        try {
            String email = ConsoleUtil.prompt("  Email    : ");
            String pass  = ConsoleUtil.prompt("  Password : ");

            Student s = studentDAO.login(email, pass);
            if (s == null) {
                System.out.println("  ✗ Invalid email or password.");
                return null;
            }
            if (!s.isVerified()) {
                System.out.println("  ⚠️  Your account has NOT been verified by the coordinator yet.");
                System.out.println("     Please contact your examination branch.");
                return null;
            }
            System.out.printf("%n  ✅ Welcome back, %s! [%s]%n", s.getName(), s.getRollNo());
            return s;

        } catch (SQLException e) {
            System.out.println("  ✗ Database error: " + e.getMessage());
            return null;
        }
    }

    // ── COORDINATOR ──────────────────────────────────────────────────────

    public Coordinator coordinatorLogin() {
        ConsoleUtil.header("COORDINATOR LOGIN");
        try {
            String email = ConsoleUtil.prompt("  Email    : ");
            String pass  = ConsoleUtil.prompt("  Password : ");

            Coordinator c = coordinatorDAO.login(email, pass);
            if (c == null) {
                System.out.println("  ✗ Invalid credentials.");
                return null;
            }
            String branch = coordinatorDAO.getBranchName(c.getBranchId());
            System.out.printf("%n  ✅ Welcome, %s! [%s Department]%n", c.getName(), branch);
            return c;

        } catch (SQLException e) {
            System.out.println("  ✗ Database error: " + e.getMessage());
            return null;
        }
    }
}
