package com.kelompok1.util;

import com.kelompok1.config.DatabaseHelper;
import java.sql.Connection;
import java.sql.Statement;

public class DataPopulator {
    public static void main(String[] args) {
        System.out.println("Starting full dummy data population...");

        try (Connection conn = DatabaseHelper.getConnection();
             Statement stmt = conn.createStatement()) {
            
            // 0. Reset existing dummy data (optional but requested)
            System.out.println("Resetting previous dummy data...");
            stmt.execute("SET FOREIGN_KEY_CHECKS = 0");
            stmt.execute("DELETE FROM users WHERE role = 'Member'");
            stmt.execute("DELETE FROM books WHERE title IN ('Laskar Pelangi', 'Bumi Manusia', 'Clean Code', 'Filosofi Teras', 'Sapiens: Riwayat Singkat Umat Manusia', 'Harry Potter dan Batu Bertuah', 'Atomic Habits', 'Dune')");
            stmt.execute("SET FOREIGN_KEY_CHECKS = 1");
            System.out.println("Previous data cleared.");

            // 1. Insert Users
            String[] userQueries = {
                "INSERT IGNORE INTO users (username, password_hash, full_name, email, phone, role, status, address, member_code) VALUES ('budi_s', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Budi Santoso', 'budi@example.com', '081234567890', 'Member', 'Active', 'Jl. Merdeka No. 10, Jakarta', 'MEM-1001')",
                "INSERT IGNORE INTO users (username, password_hash, full_name, email, phone, role, status, address, member_code) VALUES ('siti_a', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Siti Aminah', 'siti@example.com', '081298765432', 'Member', 'Active', 'Jl. Melati No. 5, Bandung', 'MEM-1002')",
                "INSERT IGNORE INTO users (username, password_hash, full_name, email, phone, role, status, address, member_code) VALUES ('andi_r', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Andi Rahman', 'andi@example.com', '085612345678', 'Member', 'Active', 'Jl. Pahlawan No. 2, Surabaya', 'MEM-1003')",
                "INSERT IGNORE INTO users (username, password_hash, full_name, email, phone, role, status, address, member_code) VALUES ('rara_k', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Rara Kirana', 'rara@example.com', '087812345678', 'Member', 'Active', 'Jl. Kenangan No. 99, Yogyakarta', 'MEM-1004')",
                "INSERT IGNORE INTO users (username, password_hash, full_name, email, phone, role, status, address, member_code) VALUES ('joko_w', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Joko Widodo', 'joko@example.com', '081198765432', 'Member', 'Active', 'Jl. Raya Bogor No. 12, Bogor', 'MEM-1005')"
            };
            
            for (String q : userQueries) {
                stmt.execute(q);
            }
            System.out.println("Inserted users successfully.");
            
            // 2. Insert Books
            String[] bookQueries = {
                "INSERT IGNORE INTO books (title, author, call_number, publisher, language, isbn, classification, edition, total_copies, available_copies) VALUES ('Laskar Pelangi', 'Andrea Hirata', 'IND-FIC-001', 'Bentang Pustaka', 'Indonesia', '978-979-3062-79-2', '899.221', 'Pertama', 5, 5)",
                "INSERT IGNORE INTO books (title, author, call_number, publisher, language, isbn, classification, edition, total_copies, available_copies) VALUES ('Bumi Manusia', 'Pramoedya Ananta Toer', 'IND-FIC-002', 'Hasta Mitra', 'Indonesia', '978-979-97312-3-4', '899.221', 'Revisi', 3, 3)",
                "INSERT IGNORE INTO books (title, author, call_number, publisher, language, isbn, classification, edition, total_copies, available_copies) VALUES ('Clean Code', 'Robert C. Martin', 'COMP-001', 'Prentice Hall', 'English', '978-0132350884', '005.13', 'First', 2, 2)",
                "INSERT IGNORE INTO books (title, author, call_number, publisher, language, isbn, classification, edition, total_copies, available_copies) VALUES ('Filosofi Teras', 'Henry Manampiring', 'PHI-001', 'Kompas Ilmu', 'Indonesia', '978-602-412-518-9', '100', 'Cetakan ke-12', 4, 4)",
                "INSERT IGNORE INTO books (title, author, call_number, publisher, language, isbn, classification, edition, total_copies, available_copies) VALUES ('Sapiens: Riwayat Singkat Umat Manusia', 'Yuval Noah Harari', 'HIS-001', 'KPG', 'Indonesia', '978-602-424-697-6', '900', 'Ketiga', 6, 6)",
                "INSERT IGNORE INTO books (title, author, call_number, publisher, language, isbn, classification, edition, total_copies, available_copies) VALUES ('Harry Potter dan Batu Bertuah', 'J.K. Rowling', 'FIC-003', 'Gramedia', 'Indonesia', '978-979-22-6815-7', '823', 'Pertama', 2, 2)",
                "INSERT IGNORE INTO books (title, author, call_number, publisher, language, isbn, classification, edition, total_copies, available_copies) VALUES ('Atomic Habits', 'James Clear', 'SELF-001', 'Gramedia Pustaka Utama', 'Indonesia', '978-602-06-3317-6', '158.1', 'Revisi', 10, 10)",
                "INSERT IGNORE INTO books (title, author, call_number, publisher, language, isbn, classification, edition, total_copies, available_copies) VALUES ('Dune', 'Frank Herbert', 'FIC-004', 'Chilton Books', 'English', '978-0441172719', '813', 'First', 1, 1)"
            };
            
            for (String q : bookQueries) {
                stmt.execute(q);
            }
            System.out.println("Inserted books successfully.");
            System.out.println("Dummy data population completed!");
            
        } catch (Exception e) {
            System.err.println("Error populating data: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
