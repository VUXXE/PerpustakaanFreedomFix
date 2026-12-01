CREATE DATABASE IF NOT EXISTS perpustakaan CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE perpustakaan;

-- 1. USERS TABLE
CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    full_name TEXT NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    phone TEXT,
    role VARCHAR(50) NOT NULL DEFAULT 'Member' CHECK(role IN ('Admin', 'Member')),
    status VARCHAR(50) NOT NULL DEFAULT 'Active' CHECK(status IN ('Active', 'Suspended')),
    address TEXT,
    member_code VARCHAR(50) UNIQUE,
    visitor_category VARCHAR(50) NOT NULL DEFAULT 'Umum' CHECK(visitor_category IN ('Mahasiswa', 'Peneliti', 'Wartawan', 'Akademisi', 'Umum')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. BOOKS TABLE
CREATE TABLE IF NOT EXISTS books (
    book_id INT AUTO_INCREMENT PRIMARY KEY,
    series_title VARCHAR(500),
    title VARCHAR(500) NOT NULL,
    author VARCHAR(500),
    call_number VARCHAR(100),
    publisher VARCHAR(100),
    `collation` VARCHAR(255),
    language VARCHAR(50),
    isbn VARCHAR(100),
    classification VARCHAR(100),
    edition VARCHAR(100),
    total_copies INT DEFAULT 3,
    available_copies INT DEFAULT 3,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_books_isbn (isbn),
    INDEX idx_books_title (title(191))
);

-- 3. VISITS TABLE (Visitor Check-in)
CREATE TABLE IF NOT EXISTS visits (
    visit_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    member_code VARCHAR(50),
    visitor_category VARCHAR(50) NOT NULL DEFAULT 'Umum' CHECK(visitor_category IN ('Mahasiswa', 'Peneliti', 'Wartawan', 'Akademisi', 'Umum')),
    visit_date DATE NOT NULL,
    check_in_time TIME NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    INDEX idx_visits_date (visit_date),
    INDEX idx_visits_category (visitor_category),
    INDEX idx_visits_user (user_id)
);

-- 4. DISCUSSION ROOM BOOKINGS TABLE (Capacity: 8 people)
CREATE TABLE IF NOT EXISTS room_bookings (
    booking_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    member_code VARCHAR(50),
    room_name VARCHAR(100) NOT NULL DEFAULT 'Ruang Diskusi (Kapasitas 8 Orang)',
    booking_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    participant_count INT NOT NULL DEFAULT 1 CHECK (participant_count BETWEEN 1 AND 8),
    purpose VARCHAR(255),
    status VARCHAR(30) NOT NULL DEFAULT 'Booked' CHECK(status IN ('Booked', 'In Use', 'Completed', 'Cancelled')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    INDEX idx_room_bookings_date (booking_date, start_time, end_time),
    INDEX idx_room_bookings_user (user_id)
);
