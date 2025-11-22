package com.example.demo20;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    // --- LOCAL POSTGRESQL CONNECTION DETAILS ---
    // Host: localhost (or 127.0.0.1)
    // Port: 5432 (Standard PostgreSQL port)
    // Database: postgres (Standard default database)
    private static final String URL = "jdbc:postgresql://localhost:5432/postgres";

    // Default system user
    private static final String USER = "postgres";

    // !!! REPLACE [YOUR_PASSWORD] with the password you set during installation !!!
    private static final String PASS = "123";

    public static Connection getConnection() throws SQLException {
        // The secure connection is no longer needed on the local machine
        return DriverManager.getConnection(URL, USER, PASS);
    }
}