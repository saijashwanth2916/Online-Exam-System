package com.exam.dao;

import com.exam.model.Student;
import com.exam.util.PasswordUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StudentDAO {

    /** Register a new student (unverified). Returns generated id or -1 on failure. */
    public int register(String name, String email, String rollNo,
                        String plainPassword, int branchId) throws SQLException {
        String sql = "INSERT INTO students (name, email, roll_no, password_hash, branch_id) VALUES (?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, email.toLowerCase());
            ps.setString(3, rollNo.toUpperCase());
            ps.setString(4, PasswordUtil.hash(plainPassword));
            ps.setInt(5, branchId);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    /** Authenticate student by email + password. Returns Student or null. */
    public Student login(String email, String plainPassword) throws SQLException {
        String sql = "SELECT * FROM students WHERE email = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    if (PasswordUtil.verify(plainPassword, storedHash)) {
                        return mapRow(rs);
                    }
                }
            }
        }
        return null;
    }

    /** Fetch student by id. */
    public Student findById(int id) throws SQLException {
        String sql = "SELECT * FROM students WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /** List all unverified students in a branch (for coordinator approval). */
    public List<Student> findUnverifiedByBranch(int branchId) throws SQLException {
        String sql = "SELECT * FROM students WHERE branch_id = ? AND verified = FALSE";
        List<Student> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, branchId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    /** List all students in a branch. */
    public List<Student> findByBranch(int branchId) throws SQLException {
        String sql = "SELECT * FROM students WHERE branch_id = ?";
        List<Student> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, branchId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    /** Coordinator verifies a student. */
    public boolean verify(int studentId) throws SQLException {
        String sql = "UPDATE students SET verified = TRUE WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            return ps.executeUpdate() > 0;
        }
    }

    /** Revoke verification. */
    public boolean revoke(int studentId) throws SQLException {
        String sql = "UPDATE students SET verified = FALSE WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            return ps.executeUpdate() > 0;
        }
    }

    private Student mapRow(ResultSet rs) throws SQLException {
        return new Student(
            rs.getInt("id"),
            rs.getString("name"),
            rs.getString("email"),
            rs.getString("roll_no"),
            rs.getInt("branch_id"),
            rs.getBoolean("verified")
        );
    }
}
