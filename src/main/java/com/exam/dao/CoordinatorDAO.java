package com.exam.dao;

import com.exam.model.Coordinator;
import com.exam.util.PasswordUtil;
import org.springframework.stereotype.Repository;

import java.sql.*;

@Repository
public class CoordinatorDAO {

    public Coordinator login(String email, String plainPassword) throws SQLException {
        String sql = "SELECT * FROM coordinators WHERE email = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String stored = rs.getString("password_hash");
                    String inputHash = PasswordUtil.hash(plainPassword);
                    System.out.println("  [DAO] Comparing hashes: ");
                    System.out.println("    Input Hash : " + inputHash);
                    System.out.println("    Stored Hash: " + stored);
                    
                    if (PasswordUtil.verify(plainPassword, stored)) {
                        return new Coordinator(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("email")
                        );
                    }
                }
            }
        }
        return null;
    }

    public int createCoordinator(String name, String email, String password, int branchId) throws SQLException {
        String sql = "INSERT INTO coordinators (name, email, password_hash, branch_id) VALUES (?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, email.trim().toLowerCase());
            ps.setString(3, PasswordUtil.hash(password));
            ps.setInt(4, branchId);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return -1;
    }
}

