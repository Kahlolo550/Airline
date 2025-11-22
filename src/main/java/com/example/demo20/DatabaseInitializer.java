package com.example.demo20;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseInitializer {

    /**
     * Executes the SQL commands to create all necessary tables if they do not exist,
     * including the critical migration for all necessary columns.
     */
    public static void initializeDatabase() {
        System.out.println("Attempting to initialize database tables...");

        // Array of SQL commands to create core tables
        String[] createTableSQL = {
                // Ensure the public schema exists (PostgreSQL specific)
                "CREATE SCHEMA IF NOT EXISTS public;",

                // 1. customer_details
                "CREATE TABLE IF NOT EXISTS public.customer_details ("
                        + "cust_code SERIAL PRIMARY KEY,"
                        + "t_date DATE NOT NULL,"
                        + "cust_name VARCHAR(100) NOT NULL,"
                        + "father_name VARCHAR(100),"
                        + "gender VARCHAR(10),"
                        + "d_o_b DATE,"
                        + "address TEXT,"
                        + "tel_no VARCHAR(20) NOT NULL,"
                        + "profession VARCHAR(100),"
                        + "security VARCHAR(100),"
                        + "concession VARCHAR(50),"
                        + "fare_paid DECIMAL(10, 2),"
                        + "seat_type VARCHAR(20)"
                        + ");",

                // 2. FLIGHTINFORMATION (Basic structure)
                "CREATE TABLE IF NOT EXISTS public.FLIGHTINFORMATION ("
                        + "F_CODE INTEGER PRIMARY KEY,"
                        + "F_NAME VARCHAR(100) NOT NULL,"
                        + "C_CODE VARCHAR(10),"
                        + "T_EXE_SEATNO INTEGER,"
                        + "T_ECO_SEATNO INTEGER"
                        + ");",

                // 3. FLEETINFORMATION
                "CREATE TABLE IF NOT EXISTS public.FLEETINFORMATION ("
                        + "NO_AIRCRAFT VARCHAR(50) PRIMARY KEY,"
                        + "CLUB_PRE_CAPACITY INTEGER,"
                        + "ECO_CAPACITY INTEGER,"
                        + "ENGINE_TYPE VARCHAR(100),"
                        + "CRUISESPEED VARCHAR(50),"
                        + "AIR_LENGTH VARCHAR(50),"
                        + "WING_SPAM VARCHAR(50)"
                        + ");",

                // 4. FARE (References FLIGHTINFORMATION on F_CODE) - Note: This table structure seems redundant with the flight table if used for scheduling.
                "CREATE TABLE IF NOT EXISTS public.FARE ("
                        + "ROUTE_CODE VARCHAR(50) PRIMARY KEY,"
                        + "S_PLACE VARCHAR(100) NOT NULL,"
                        + "VIA VARCHAR(100),"
                        + "D_PLACE VARCHAR(100) NOT NULL,"
                        + "D_TIME TIME,"
                        + "A_TIME TIME,"
                        + "F_CODE INTEGER REFERENCES public.FLIGHTINFORMATION(F_CODE),"
                        + "C_CODE VARCHAR(10),"
                        + "FARE DECIMAL(10, 2)"
                        + ");",

                // 5. CANCELATION
                "CREATE TABLE IF NOT EXISTS public.CANCELATION ("
                        + "CUST_CODE INTEGER REFERENCES public.customer_details(cust_code),"
                        + "CLASS VARCHAR(20),"
                        + "S_NO INTEGER,"
                        + "DAYS_LEFT INTEGER,"
                        + "HOURS_LEFT INTEGER,"
                        + "BASIC_AMMOUNT DECIMAL(10, 2),"
                        + "CANCEL_AMMOUNT DECIMAL(10, 2),"
                        + "id SERIAL UNIQUE,"
                        + "PRIMARY KEY (CUST_CODE, id)"
                        + ");",

                // 6. RESERVED_SEAT (References FLIGHTINFORMATION on F_CODE)
                "CREATE TABLE IF NOT EXISTS public.RESERVED_SEAT ("
                        + "F_CODE INTEGER REFERENCES public.FLIGHTINFORMATION(F_CODE),"
                        + "T_DATE DATE NOT NULL,"
                        + "T_RES_ECO_SEAT INTEGER,"
                        + "T_RES_EXE_SEAT INTEGER,"
                        + "WAITING_NO INTEGER,"
                        + "PRIMARY KEY (F_CODE, T_DATE)"
                        + ");"
        };

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            for (String sql : createTableSQL) {
                stmt.execute(sql);
            }

            // 🚨 CRITICAL MIGRATIONS 🚨
            addStatusColumn(conn);
            addFlightDetailColumns(conn);

            System.out.println("Database initialization successful: All tables and migrations ensured.");

        } catch (SQLException e) {
            System.err.println("Database initialization FAILED. Check connection credentials and running database server.");
            e.printStackTrace();
        }
    }

    /**
     * Checks if the 'status' column exists in 'customer_details' and adds it if missing.
     */
    private static void addStatusColumn(Connection conn) {
        // Query to check the existence of the column 'status' in table 'customer_details'
        String checkSql = "SELECT column_name FROM information_schema.columns WHERE table_name = 'customer_details' AND column_name = 'status'";

        try (PreparedStatement pstmt = conn.prepareStatement(checkSql);
             ResultSet rs = pstmt.executeQuery()) {

            if (!rs.next()) {
                // If the column does not exist, execute the ALTER TABLE command
                String alterSql = "ALTER TABLE public.customer_details ADD COLUMN status VARCHAR(20) DEFAULT 'Booked'";
                try (Statement alterStmt = conn.createStatement()) {
                    alterStmt.executeUpdate(alterSql);
                    System.out.println("Migration applied: Added 'status' column to customer_details.");
                }
            }
        } catch (SQLException e) {
            System.err.println("Error running 'status' column migration: " + e.getMessage());
        }
    }

    /**
     * Checks for and adds ROUTE, D_TIME, and A_TIME columns to FLIGHTINFORMATION.
     */
    private static void addFlightDetailColumns(Connection conn) {
        String[][] flightColumns = {
                {"ROUTE", "VARCHAR(255)"},
                {"D_TIME", "TIME"},
                {"A_TIME", "TIME"}
        };

        try (Statement stmt = conn.createStatement()) {
            for (String[] column : flightColumns) {
                String columnName = column[0];
                String dataType = column[1];

                String checkSql = "SELECT column_name FROM information_schema.columns WHERE table_name = 'flightinformation' AND column_name = ?";

                try (PreparedStatement pstmt = conn.prepareStatement(checkSql)) {
                    pstmt.setString(1, columnName.toLowerCase()); // PostgreSQL columns are typically lowercase
                    try (ResultSet rs = pstmt.executeQuery()) {

                        if (!rs.next()) {
                            String alterSql = String.format("ALTER TABLE public.FLIGHTINFORMATION ADD COLUMN %s %s", columnName, dataType);
                            stmt.executeUpdate(alterSql);
                            System.out.println("Migration applied: Added '" + columnName + "' column to FLIGHTINFORMATION.");
                        }
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Error running FLIGHTINFORMATION column migration: " + e.getMessage());
        }
    }
}