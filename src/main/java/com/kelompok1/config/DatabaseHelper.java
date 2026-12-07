package com.kelompok1.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseHelper {
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/perpustakaan?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DB_URL = System.getenv("DB_URL") != null ? System.getenv("DB_URL") : DEFAULT_URL;
    private static final String DB_USER = System.getenv("DB_USER") != null ? System.getenv("DB_USER") : "root";
    private static final String DB_PASSWORD = System.getenv("DB_PASSWORD") != null ? System.getenv("DB_PASSWORD") : "";

    private static volatile HikariDataSource dataSource;

    private static synchronized HikariDataSource getOrInitDataSource() throws SQLException {
        if (dataSource != null && !dataSource.isClosed()) {
            return dataSource;
        }
        try {
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(DB_URL);
            config.setUsername(DB_USER);
            config.setPassword(DB_PASSWORD);
            config.setMaximumPoolSize(10);
            config.setMinimumIdle(2);
            config.setIdleTimeout(30000);
            config.setMaxLifetime(1800000);
            config.setConnectionTimeout(5000);
            dataSource = new HikariDataSource(config);
            return dataSource;
        } catch (Exception e) {
            throw new SQLException("Tidak dapat terhubung ke server MySQL (" + DB_URL + "): " + e.getMessage(), e);
        }
    }

    public static synchronized void resetDataSource() {
        if (dataSource != null) {
            try {
                dataSource.close();
            } catch (Exception ignored) {}
            dataSource = null;
        }
    }

    public static Connection getConnection() throws SQLException {
        return getOrInitDataSource().getConnection();
    }

    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && conn.isValid(3);
        } catch (SQLException e) {
            resetDataSource();
            return false;
        }
    }

    public static String getConnectionSummary() {
        return DB_URL + " (user: " + DB_USER + ")";
    }

    public static void initializeDatabase() throws SQLException {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {

            // 1. USERS TABLE
            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "user_id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "username VARCHAR(255) NOT NULL UNIQUE, " +
                    "password_hash TEXT NOT NULL, " +
                    "full_name TEXT NOT NULL, " +
                    "email VARCHAR(255) NOT NULL UNIQUE, " +
                    "phone TEXT, " +
                    "role VARCHAR(50) NOT NULL DEFAULT 'Member' CHECK(role IN ('Admin', 'Member')), " +
                    "status VARCHAR(50) NOT NULL DEFAULT 'Active' CHECK(status IN ('Active', 'Suspended')), " +
                    "address TEXT, " +
                    "member_code VARCHAR(50) UNIQUE, " +
                    "visitor_category VARCHAR(50) NOT NULL DEFAULT 'Umum' CHECK(visitor_category IN ('Mahasiswa', 'Peneliti', 'Wartawan', 'Akademisi', 'Umum')), " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ");");

            executeIgnoreError(stmt, "ALTER TABLE users ADD COLUMN member_code VARCHAR(50) UNIQUE;");
            executeIgnoreError(stmt, "ALTER TABLE users ADD COLUMN address TEXT;");
            executeIgnoreError(stmt, "ALTER TABLE users ADD COLUMN visitor_category VARCHAR(50) NOT NULL DEFAULT 'Umum';");
            executeIgnoreError(stmt, "ALTER TABLE users ADD COLUMN created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP;");

            // 2. BOOKS TABLE
            stmt.execute("CREATE TABLE IF NOT EXISTS books (" +
                    "book_id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "series_title VARCHAR(500), " +
                    "title VARCHAR(500) NOT NULL, " +
                    "author VARCHAR(500), " +
                    "call_number VARCHAR(100), " +
                    "publisher VARCHAR(100), " +
                    "`collation` VARCHAR(255), " +
                    "language VARCHAR(50), " +
                    "isbn VARCHAR(100), " +
                    "classification VARCHAR(100), " +
                    "edition VARCHAR(100), " +
                    "total_copies INT DEFAULT 3, " +
                    "available_copies INT DEFAULT 3, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ");");
            executeIgnoreError(stmt, "ALTER TABLE books ADD COLUMN created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP;");

            // Drop deprecated borrowing, fines, and settings tables if they exist
            stmt.execute("DROP TABLE IF EXISTS fines;");
            stmt.execute("DROP TABLE IF EXISTS transactions;");
            stmt.execute("DROP TABLE IF EXISTS settings;");

            // 3. VISITS TABLE (Visitor Check-in)
            stmt.execute("CREATE TABLE IF NOT EXISTS visits (" +
                    "visit_id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "user_id INT NOT NULL, " +
                    "member_code VARCHAR(50), " +
                    "visitor_category VARCHAR(50) NOT NULL DEFAULT 'Umum' CHECK(visitor_category IN ('Mahasiswa', 'Peneliti', 'Wartawan', 'Akademisi', 'Umum')), " +
                    "visit_date DATE NOT NULL, " +
                    "check_in_time TIME NOT NULL, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE" +
                    ");");

            // 4. DISCUSSION ROOM BOOKINGS TABLE (Capacity: 8 people)
            stmt.execute("CREATE TABLE IF NOT EXISTS room_bookings (" +
                    "booking_id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "user_id INT NOT NULL, " +
                    "member_code VARCHAR(50), " +
                    "room_name VARCHAR(100) NOT NULL DEFAULT 'Ruang Diskusi (Kapasitas 8 Orang)', " +
                    "booking_date DATE NOT NULL, " +
                    "start_time TIME NOT NULL, " +
                    "end_time TIME NOT NULL, " +
                    "participant_count INT NOT NULL DEFAULT 1 CHECK (participant_count BETWEEN 1 AND 8), " +
                    "purpose VARCHAR(255), " +
                    "status VARCHAR(30) NOT NULL DEFAULT 'Booked' CHECK(status IN ('Booked', 'In Use', 'Completed', 'Cancelled')), " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE" +
                    ");");

            // Helpful indexes for query performance (ignored if already exist)
            executeIgnoreError(stmt, "CREATE INDEX idx_books_isbn ON books (isbn);");
            executeIgnoreError(stmt, "CREATE INDEX idx_books_title ON books (title(191));");
            executeIgnoreError(stmt, "CREATE INDEX idx_visits_date ON visits (visit_date);");
            executeIgnoreError(stmt, "CREATE INDEX idx_visits_category ON visits (visitor_category);");
            executeIgnoreError(stmt, "CREATE INDEX idx_visits_user ON visits (user_id);");
            executeIgnoreError(stmt, "CREATE INDEX idx_room_bookings_date ON room_bookings (booking_date, start_time, end_time);");
            executeIgnoreError(stmt, "CREATE INDEX idx_room_bookings_user ON room_bookings (user_id);");

            // Insert default admin ONLY if not already present (preserves custom admin password!)
            String adminHash = com.kelompok1.service.UserService.hashPassword("admin123");
            stmt.execute("INSERT IGNORE INTO users (username, password_hash, full_name, email, phone, role, status) " +
                    "VALUES ('admin', '" + adminHash + "', 'System Administrator', 'admin@library.com', '000000', 'Admin', 'Active');");

            // Auto-fill member_code for existing users
            stmt.execute("UPDATE users SET member_code = CONCAT('MEM-', LPAD(CAST(user_id AS CHAR), 4, '0')) WHERE member_code IS NULL;");

            System.out.println("Database initialized successfully.");
        }
    }

    private static void executeIgnoreError(Statement stmt, String sql) {
        try {
            stmt.execute(sql);
        } catch (SQLException ignored) {
            // Column, index, or alteration already applied
        }
    }
}
