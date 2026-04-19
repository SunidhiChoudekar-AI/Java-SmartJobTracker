package com.jobtracker.dao;

import java.sql.*;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:jobtracker.db";
    private static DatabaseManager instance;
    private Connection connection;

    private DatabaseManager() {}

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) instance = new DatabaseManager();
        return instance;
    }

    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(DB_URL);
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("PRAGMA journal_mode=WAL");
                stmt.execute("PRAGMA foreign_keys=ON");
            }
        }
        return connection;
    }

    public void initialize() {
        try {
            Class.forName("org.sqlite.JDBC");
            Connection conn = getConnection();
            Statement stmt = conn.createStatement();

            // Users table
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    email TEXT UNIQUE NOT NULL,
                    password TEXT NOT NULL,
                    created_at TEXT DEFAULT (datetime('now'))
                )
            """);

            // User profiles table (for scraper context)
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS user_profiles (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    experience_level TEXT DEFAULT 'Fresher',
                    skills TEXT DEFAULT '',
                    preferred_roles TEXT DEFAULT '',
                    preferred_locations TEXT DEFAULT '',
                    FOREIGN KEY (user_id) REFERENCES users(id)
                )
            """);

            // Applications table
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS applications (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    company TEXT NOT NULL,
                    role TEXT NOT NULL,
                    type TEXT DEFAULT 'Internship',
                    status TEXT DEFAULT 'Applied',
                    applied_date TEXT,
                    deadline TEXT,
                    notes TEXT,
                    job_url TEXT,
                    location TEXT,
                    created_at TEXT DEFAULT (datetime('now')),
                    updated_at TEXT DEFAULT (datetime('now')),
                    FOREIGN KEY (user_id) REFERENCES users(id)
                )
            """);

            // Scraped jobs table
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS scraped_jobs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    title TEXT,
                    company TEXT,
                    location TEXT,
                    description TEXT,
                    job_url TEXT,
                    source TEXT,
                    salary TEXT,
                    scraped_at TEXT DEFAULT (datetime('now')),
                    FOREIGN KEY (user_id) REFERENCES users(id)
                )
            """);

            stmt.close();
            System.out.println("[DB] Database initialized successfully.");
        } catch (Exception e) {
            System.err.println("[DB] Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
