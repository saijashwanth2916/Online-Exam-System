package com.exam.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Provides a single JDBC connection to exam_db.
 * Update DB_URL / USER / PASSWORD to match your environment.
 */
public class DBConnection {


    private static final String DB_URL = "jdbc:mysql://localhost:3306/exam_db?useSSL=false";
    private static final String USER    = "root";
    private static final String PASSWORD = "jashu@2916";   // ← change this

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("MySQL JDBC Driver not found. Add mysql-connector-j.jar to lib/", e);
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, USER, PASSWORD);
    }
}
