package com.exam.dao;

import com.exam.model.Coordinator;
import com.exam.util.PasswordUtil;

import java.sql.*;

public class CoordinatorDAO {

    public Coordinator login(String email, String plainPassword) throws SQLException {
        String sql = "SELECT * FROM coordinators WHERE email = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String stored = rs.getString("password_hash");
                    if (PasswordUtil.verify(plainPassword, stored)) {
                        return new Coordinator(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("email"),
                            rs.getInt("branch_id")
                        );
                    }
                }
            }
        }
        return null;
    }

    public String getBranchName(int branchId) throws SQLException {
        String sql = "SELECT name FROM branches WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, branchId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("name") : "Unknown";
            }
        }
    }
}
