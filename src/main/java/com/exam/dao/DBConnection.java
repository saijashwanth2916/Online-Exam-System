package com.exam.dao;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Hardened DBConnection: Uses Spring-managed DataSource.
 * Maintains static accessor to ensure compatibility with existing DAOs.
 */
@Component
public class DBConnection {

    private static DataSource staticDataSource;

    @Autowired
    private DataSource dataSource;

    @PostConstruct
    public void init() {
        staticDataSource = dataSource;
        System.out.println("  [DBConnection] Static DataSource bridge initialized.");
    }

    /**
     * Replaces DriverManager.getConnection() with DataSource.getConnection()
     * handles connection pooling automatically via Spring Boot (HikariCP).
     */
    public static Connection getConnection() throws SQLException {
        if (staticDataSource == null) {
            throw new SQLException("DataSource not initialized. Ensure Spring context is active.");
        }
        return staticDataSource.getConnection();
    }
}
