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

-- 3. TRANSACTIONS TABLE
CREATE TABLE IF NOT EXISTS transactions (
    transaction_id INT AUTO_INCREMENT PRIMARY KEY,
    book_id INT NOT NULL,
    user_id INT NOT NULL,
    issue_date DATE NOT NULL,
    due_date DATE NOT NULL,
    return_date DATE NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'Issued' CHECK(status IN ('Issued', 'Returned', 'Lost')),
    FOREIGN KEY (book_id) REFERENCES books(book_id) ON DELETE RESTRICT,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE RESTRICT,
    INDEX idx_tx_status_due (status, due_date),
    INDEX idx_tx_user (user_id),
    INDEX idx_tx_book (book_id)
);

-- 4. FINES TABLE
CREATE TABLE IF NOT EXISTS fines (
    fine_id INT AUTO_INCREMENT PRIMARY KEY,
    transaction_id INT NOT NULL UNIQUE,
    amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00 CHECK (amount >= 0),
    status VARCHAR(50) NOT NULL DEFAULT 'Unpaid' CHECK(status IN ('Unpaid', 'Paid')),
    fine_type VARCHAR(20) NOT NULL DEFAULT 'Overdue' CHECK(fine_type IN ('Overdue', 'Lost')),
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (transaction_id) REFERENCES transactions(transaction_id) ON DELETE CASCADE,
    INDEX idx_fines_status (status)
);

-- 5. SETTINGS TABLE
CREATE TABLE IF NOT EXISTS settings (
    `key` VARCHAR(255) PRIMARY KEY,
    value VARCHAR(255) NOT NULL
);

-- 6. VISITS TABLE (Visitor Check-in)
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

-- 7. DISCUSSION ROOM BOOKINGS TABLE (Capacity: 8 people)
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

-- Seed default settings
INSERT IGNORE INTO settings (`key`, value) VALUES ('fine_rate', '5000');
INSERT IGNORE INTO settings (`key`, value) VALUES ('borrow_duration', '7');
INSERT IGNORE INTO settings (`key`, value) VALUES ('max_borrow_limit', '3');
INSERT IGNORE INTO settings (`key`, value) VALUES ('block_borrow_with_unpaid_fines', 'true');
