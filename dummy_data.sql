-- Synthetic seed dataset for Perpustakaan Freedom
-- Covers users, books, visits, and room_bookings across daily, monthly, and yearly periods.
-- Password for all seeded members (when hashed with BCrypt below): member123

INSERT IGNORE INTO users (username, password_hash, full_name, email, phone, role, status, address, member_code, visitor_category, created_at) VALUES
('budi_s', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Budi Santoso', 'budi@example.com', '081234567890', 'Member', 'Active', 'Jl. Merdeka No. 10, Jakarta', 'MEM-1001', 'Mahasiswa', DATE_SUB(NOW(), INTERVAL 700 DAY)),
('siti_a', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Siti Aminah', 'siti@example.com', '081298765432', 'Member', 'Active', 'Jl. Melati No. 5, Bandung', 'MEM-1002', 'Peneliti', DATE_SUB(NOW(), INTERVAL 640 DAY)),
('andi_r', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Andi Rahman', 'andi@example.com', '085612345678', 'Member', 'Active', 'Jl. Pahlawan No. 2, Surabaya', 'MEM-1003', 'Wartawan', DATE_SUB(NOW(), INTERVAL 580 DAY)),
('rara_k', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Rara Kirana', 'rara@example.com', '087812345678', 'Member', 'Active', 'Jl. Kenangan No. 99, Yogyakarta', 'MEM-1004', 'Akademisi', DATE_SUB(NOW(), INTERVAL 510 DAY)),
('joko_w', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Joko Widodo', 'joko@example.com', '081198765432', 'Member', 'Active', 'Jl. Raya Bogor No. 12, Bogor', 'MEM-1005', 'Umum', DATE_SUB(NOW(), INTERVAL 450 DAY)),
('nadia_p', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Nadia Putri', 'nadia.putri@example.com', '081211223344', 'Member', 'Active', 'Jl. Proklamasi No. 41, Jakarta Pusat', 'MEM-1006', 'Mahasiswa', DATE_SUB(NOW(), INTERVAL 390 DAY)),
('dimas_a', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Dimas Anggara', 'dimas.anggara@example.com', '081322334455', 'Member', 'Active', 'Jl. Cikini Raya No. 18, Jakarta Pusat', 'MEM-1007', 'Peneliti', DATE_SUB(NOW(), INTERVAL 350 DAY)),
('laras_w', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Larasati Wijaya', 'laras.wijaya@example.com', '081533445566', 'Member', 'Active', 'Jl. Tebet Barat No. 22, Jakarta Selatan', 'MEM-1008', 'Wartawan', DATE_SUB(NOW(), INTERVAL 310 DAY)),
('fajar_n', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Fajar Nugroho', 'fajar.nugroho@example.com', '081644556677', 'Member', 'Active', 'Jl. Salemba Tengah No. 7, Jakarta Pusat', 'MEM-1009', 'Akademisi', DATE_SUB(NOW(), INTERVAL 275 DAY)),
('tiara_m', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Tiara Maharani', 'tiara.maharani@example.com', '081755667788', 'Member', 'Active', 'Jl. Kemang Timur No. 14, Jakarta Selatan', 'MEM-1010', 'Mahasiswa', DATE_SUB(NOW(), INTERVAL 240 DAY)),
('reza_h', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Reza Hakim', 'reza.hakim@example.com', '081866778899', 'Member', 'Active', 'Jl. Rawamangun Muka No. 3, Jakarta Timur', 'MEM-1011', 'Mahasiswa', DATE_SUB(NOW(), INTERVAL 210 DAY)),
('ayu_l', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Ayu Lestari', 'ayu.lestari@example.com', '081977889900', 'Member', 'Suspended', 'Jl. Slipi Jaya No. 9, Jakarta Barat', 'MEM-1012', 'Umum', DATE_SUB(NOW(), INTERVAL 180 DAY)),
('bagas_p', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Bagas Pratama', 'bagas.pratama@example.com', '082188990011', 'Member', 'Active', 'Jl. Diponegoro No. 25, Jakarta Pusat', 'MEM-1013', 'Peneliti', DATE_SUB(NOW(), INTERVAL 150 DAY)),
('citra_d', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Citra Dewi', 'citra.dewi@example.com', '082299001122', 'Member', 'Active', 'Jl. Matraman Raya No. 60, Jakarta Timur', 'MEM-1014', 'Wartawan', DATE_SUB(NOW(), INTERVAL 120 DAY)),
('hendra_k', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Hendra Kusuma', 'hendra.kusuma@example.com', '082300112233', 'Member', 'Active', 'Jl. Fatmawati No. 33, Jakarta Selatan', 'MEM-1015', 'Akademisi', DATE_SUB(NOW(), INTERVAL 90 DAY)),
('maya_s', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Maya Sari', 'maya.sari@example.com', '085211223344', 'Member', 'Active', 'Jl. Margonda Raya No. 88, Depok', 'MEM-1016', 'Mahasiswa', DATE_SUB(NOW(), INTERVAL 60 DAY)),
('arif_b', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Arif Budiman', 'arif.budiman@example.com', '085322334455', 'Member', 'Active', 'Jl. Kalibata Selatan No. 11, Jakarta Selatan', 'MEM-1017', 'Peneliti', DATE_SUB(NOW(), INTERVAL 45 DAY)),
('putri_a', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Putri Andini', 'putri.andini@example.com', '085733445566', 'Member', 'Suspended', 'Jl. Bintaro Utama No. 4, Tangerang Selatan', 'MEM-1018', 'Umum', DATE_SUB(NOW(), INTERVAL 30 DAY)),
('ilham_r', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Ilham Ramadhan', 'ilham.ramadhan@example.com', '085844556677', 'Member', 'Active', 'Jl. Cempaka Putih No. 19, Jakarta Pusat', 'MEM-1019', 'Mahasiswa', DATE_SUB(NOW(), INTERVAL 14 DAY)),
('salsa_n', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Salsa Nabila', 'salsa.nabila@example.com', '087755667788', 'Member', 'Active', 'Jl. Menteng Dalam No. 5, Jakarta Selatan', 'MEM-1020', 'Akademisi', DATE_SUB(NOW(), INTERVAL 7 DAY)),
('yoga_p', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Yoga Pratama', 'yoga.pratama@example.com', '087866778899', 'Member', 'Active', 'Jl. Pondok Indah No. 12, Jakarta Selatan', 'MEM-1021', 'Wartawan', DATE_SUB(NOW(), INTERVAL 2 DAY)),
('kartika_w', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Kartika Wulandari', 'kartika.w@example.com', '089677889900', 'Member', 'Active', 'Jl. Pramuka No. 27, Jakarta Timur', 'MEM-1022', 'Mahasiswa', NOW()),
('faris_m', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Faris Maulana', 'faris.maulana@example.com', '089788990011', 'Member', 'Active', 'Jl. Kebon Sirih No. 16, Jakarta Pusat', 'MEM-1023', 'Peneliti', NOW()),
('dina_f', '$2a$10$r9T9VdG/3pT.wG3Yc3H2A.pP/K5sN7qA0yK7J4mR2xJ9dJ3lFzN1W', 'Dina Fitria', 'dina.fitria@example.com', '089899001122', 'Member', 'Active', 'Jl. Kuningan Barat No. 8, Jakarta Selatan', 'MEM-1024', 'Umum', NOW());

INSERT INTO books (title, author, call_number, publisher, language, isbn, classification, edition, total_copies, available_copies, created_at)
SELECT * FROM (
    SELECT 'Laskar Pelangi' AS title, 'Andrea Hirata' AS author, 'IND-FIC-001' AS call_number, 'Bentang Pustaka' AS publisher, 'Indonesia' AS language, '978-979-3062-79-2' AS isbn, '899.221' AS classification, 'Pertama' AS edition, 5 AS total_copies, 5 AS available_copies, DATE_SUB(NOW(), INTERVAL 650 DAY) AS created_at
    UNION ALL SELECT 'Bumi Manusia', 'Pramoedya Ananta Toer', 'IND-FIC-002', 'Hasta Mitra', 'Indonesia', '978-979-97312-3-4', '899.221', 'Revisi', 3, 3, DATE_SUB(NOW(), INTERVAL 600 DAY)
    UNION ALL SELECT 'Clean Code', 'Robert C. Martin', 'COMP-001', 'Prentice Hall', 'English', '978-0132350884', '005.13', 'First', 2, 2, DATE_SUB(NOW(), INTERVAL 540 DAY)
    UNION ALL SELECT 'Filosofi Teras', 'Henry Manampiring', 'PHI-001', 'Kompas Ilmu', 'Indonesia', '978-602-412-518-9', '100', 'Cetakan ke-12', 4, 4, DATE_SUB(NOW(), INTERVAL 480 DAY)
    UNION ALL SELECT 'Sapiens: Riwayat Singkat Umat Manusia', 'Yuval Noah Harari', 'HIS-001', 'KPG', 'Indonesia', '978-602-424-697-6', '900', 'Ketiga', 6, 6, DATE_SUB(NOW(), INTERVAL 420 DAY)
    UNION ALL SELECT 'Harry Potter dan Batu Bertuah', 'J.K. Rowling', 'FIC-003', 'Gramedia', 'Indonesia', '978-979-22-6815-7', '823', 'Pertama', 2, 2, DATE_SUB(NOW(), INTERVAL 365 DAY)
    UNION ALL SELECT 'Atomic Habits', 'James Clear', 'SELF-001', 'Gramedia Pustaka Utama', 'Indonesia', '978-602-06-3317-6', '158.1', 'Revisi', 10, 10, DATE_SUB(NOW(), INTERVAL 320 DAY)
    UNION ALL SELECT 'Dune', 'Frank Herbert', 'FIC-004', 'Chilton Books', 'English', '978-0441172719', '813', 'First', 1, 1, DATE_SUB(NOW(), INTERVAL 290 DAY)
    UNION ALL SELECT 'The Origins of Political Order', 'Francis Fukuyama', 'POL-001', 'Farrar, Straus and Giroux', 'English', '978-0374533229', '320.1', 'First', 3, 2, DATE_SUB(NOW(), INTERVAL 260 DAY)
    UNION ALL SELECT 'Political Order and Political Decay', 'Francis Fukuyama', 'POL-002', 'Farrar, Straus and Giroux', 'English', '978-0374535629', '320.3', 'First', 2, 0, DATE_SUB(NOW(), INTERVAL 240 DAY)
    UNION ALL SELECT 'Why Nations Fail', 'Daron Acemoglu & James A. Robinson', 'ECO-001', 'Crown Business', 'English', '978-0307719225', '338.9', 'First', 4, 3, DATE_SUB(NOW(), INTERVAL 210 DAY)
    UNION ALL SELECT 'The Open Society and Its Enemies', 'Karl Popper', 'PHI-002', 'Routledge', 'English', '978-0415610216', '321.8', 'One-Volume', 2, 2, DATE_SUB(NOW(), INTERVAL 180 DAY)
    UNION ALL SELECT 'On Liberty', 'John Stuart Mill', 'PHI-003', 'Penguin Classics', 'English', '978-0140432077', '323.44', 'Classic', 3, 3, DATE_SUB(NOW(), INTERVAL 150 DAY)
    UNION ALL SELECT 'Democracy in America', 'Alexis de Tocqueville', 'POL-003', 'University of Chicago Press', 'English', '978-0226805368', '320.973', 'Critical', 2, 1, DATE_SUB(NOW(), INTERVAL 120 DAY)
    UNION ALL SELECT 'Imagined Communities', 'Benedict Anderson', 'SOC-001', 'Verso', 'English', '978-1784786755', '320.54', 'Revised', 3, 0, DATE_SUB(NOW(), INTERVAL 95 DAY)
    UNION ALL SELECT 'Nusantara: Sejarah Indonesia', 'Bernard H.M. Vlekke', 'HIS-002', 'KPG', 'Indonesia', '978-979-91-0117-4', '959.8', 'Keenam', 4, 4, DATE_SUB(NOW(), INTERVAL 75 DAY)
    UNION ALL SELECT 'Sejarah Indonesia Modern 1200-2008', 'M.C. Ricklefs', 'HIS-003', 'Serambi Ilmu Semesta', 'Indonesia', '978-979-024-115-2', '959.8', 'Keempat', 3, 2, DATE_SUB(NOW(), INTERVAL 60 DAY)
    UNION ALL SELECT 'Di Bawah Bendera Revolusi', 'Soekarno', 'HIS-004', 'Panitia Penerbit', 'Indonesia', '978-979-95123-0-7', '959.803', 'Edisi Lengkap', 2, 2, DATE_SUB(NOW(), INTERVAL 45 DAY)
    UNION ALL SELECT 'Tan Malaka: Dari Penjara ke Penjara', 'Tan Malaka', 'BIO-001', 'Narasi', 'Indonesia', '978-979-168-341-8', '923.2', 'Cetakan ke-5', 3, 3, DATE_SUB(NOW(), INTERVAL 35 DAY)
    UNION ALL SELECT 'Pulang', 'Leila S. Chudori', 'IND-FIC-003', 'KPG', 'Indonesia', '978-979-91-0515-8', '899.221', 'Kesepuluh', 4, 3, DATE_SUB(NOW(), INTERVAL 25 DAY)
    UNION ALL SELECT 'Cantik Itu Luka', 'Eka Kurniawan', 'IND-FIC-004', 'Gramedia Pustaka Utama', 'Indonesia', '978-602-03-1258-3', '899.221', 'Revisi', 3, 0, DATE_SUB(NOW(), INTERVAL 18 DAY)
    UNION ALL SELECT '1984', 'George Orwell', 'FIC-005', 'Penguin Books', 'English', '978-0141036144', '823.912', 'Modern Classics', 5, 4, DATE_SUB(NOW(), INTERVAL 12 DAY)
    UNION ALL SELECT 'Thinking, Fast and Slow', 'Daniel Kahneman', 'PSY-001', 'Farrar, Straus and Giroux', 'English', '978-0374533557', '153.4', 'Paperback', 3, 3, DATE_SUB(NOW(), INTERVAL 6 DAY)
    UNION ALL SELECT 'Designing Data-Intensive Applications', 'Martin Kleppmann', 'COMP-002', 'O''Reilly Media', 'English', '978-1449373320', '005.74', 'First', 2, 2, DATE_SUB(NOW(), INTERVAL 2 DAY)
    UNION ALL SELECT 'Effective Java', 'Joshua Bloch', 'COMP-003', 'Addison-Wesley', 'English', '978-0134685991', '005.133', 'Third', 3, 3, NOW()) AS tmp
WHERE NOT EXISTS (
    SELECT 1 FROM books b WHERE b.title = tmp.title
);

-- Synthetic visits spanning today, this month, earlier months, and previous years
INSERT INTO visits (user_id, member_code, visitor_category, visit_date, check_in_time)
SELECT u.user_id, u.member_code, u.visitor_category, v.visit_date, v.check_in_time
FROM (
    SELECT 'MEM-1001' AS mc, CURDATE() AS visit_date, '08:30:00' AS check_in_time
    UNION ALL SELECT 'MEM-1002', CURDATE(), '09:05:00'
    UNION ALL SELECT 'MEM-1003', CURDATE(), '09:40:00'
    UNION ALL SELECT 'MEM-1004', CURDATE(), '10:15:00'
    UNION ALL SELECT 'MEM-1005', CURDATE(), '11:00:00'
    UNION ALL SELECT 'MEM-1006', CURDATE(), '13:20:00'
    UNION ALL SELECT 'MEM-1007', CURDATE(), '14:10:00'
    UNION ALL SELECT 'MEM-1008', CURDATE(), '15:05:00'
    UNION ALL SELECT 'MEM-1010', DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:15:00'
    UNION ALL SELECT 'MEM-1011', DATE_SUB(CURDATE(), INTERVAL 1 DAY), '10:30:00'
    UNION ALL SELECT 'MEM-1013', DATE_SUB(CURDATE(), INTERVAL 2 DAY), '11:20:00'
    UNION ALL SELECT 'MEM-1014', DATE_SUB(CURDATE(), INTERVAL 3 DAY), '13:45:00'
    UNION ALL SELECT 'MEM-1015', DATE_SUB(CURDATE(), INTERVAL 4 DAY), '14:50:00'
    UNION ALL SELECT 'MEM-1016', DATE_SUB(CURDATE(), INTERVAL 5 DAY), '09:50:00'
    UNION ALL SELECT 'MEM-1001', DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '10:00:00'
    UNION ALL SELECT 'MEM-1002', DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '11:30:00'
    UNION ALL SELECT 'MEM-1004', DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '09:25:00'
    UNION ALL SELECT 'MEM-1007', DATE_SUB(CURDATE(), INTERVAL 3 MONTH), '14:00:00'
    UNION ALL SELECT 'MEM-1008', DATE_SUB(CURDATE(), INTERVAL 4 MONTH), '15:15:00'
    UNION ALL SELECT 'MEM-1009', DATE_SUB(CURDATE(), INTERVAL 5 MONTH), '10:45:00'
    UNION ALL SELECT 'MEM-1001', DATE_SUB(CURDATE(), INTERVAL 1 YEAR), '09:30:00'
    UNION ALL SELECT 'MEM-1002', DATE_SUB(CURDATE(), INTERVAL 1 YEAR), '11:00:00'
    UNION ALL SELECT 'MEM-1003', DATE_SUB(CURDATE(), INTERVAL 1 YEAR), '13:15:00'
    UNION ALL SELECT 'MEM-1004', DATE_SUB(CURDATE(), INTERVAL 1 YEAR), '14:45:00'
    UNION ALL SELECT 'MEM-1005', DATE_SUB(CURDATE(), INTERVAL 1 YEAR), '15:30:00'
    UNION ALL SELECT 'MEM-1006', DATE_SUB(CURDATE(), INTERVAL 2 YEAR), '10:10:00'
    UNION ALL SELECT 'MEM-1007', DATE_SUB(CURDATE(), INTERVAL 2 YEAR), '13:20:00'
) v
JOIN users u ON u.member_code = v.mc
WHERE NOT EXISTS (
    SELECT 1 FROM visits ex
    WHERE ex.user_id = u.user_id AND ex.visit_date = v.visit_date AND ex.check_in_time = v.check_in_time
);

-- Synthetic discussion room bookings (non-overlapping Booked / In Use slots)
INSERT INTO room_bookings (user_id, member_code, room_name, booking_date, start_time, end_time, participant_count, purpose, status)
SELECT u.user_id, u.member_code, 'Ruang Diskusi (Kapasitas 8 Orang)', rb.booking_date, rb.start_time, rb.end_time, rb.participant_count, rb.purpose, rb.status
FROM (
    SELECT 'MEM-1001' AS mc, CURDATE() AS booking_date, '08:00:00' AS start_time, '10:00:00' AS end_time, 5 AS participant_count, 'Diskusi Skripsi Politik' AS purpose, 'Completed' AS status
    UNION ALL SELECT 'MEM-1002', CURDATE(), '10:00:00', '12:00:00', 4, 'Kajian Kebijakan Publik', 'In Use'
    UNION ALL SELECT 'MEM-1004', CURDATE(), '14:00:00', '16:00:00', 6, 'Bedah Buku Filsafat', 'Booked'
    UNION ALL SELECT 'MEM-1006', DATE_ADD(CURDATE(), INTERVAL 1 DAY), '09:00:00', '11:00:00', 5, 'Rapat Riset Mahasiswa', 'Booked'
    UNION ALL SELECT 'MEM-1007', DATE_ADD(CURDATE(), INTERVAL 2 DAY), '13:00:00', '15:00:00', 7, 'Seminar Internal Peneliti', 'Booked'
    UNION ALL SELECT 'MEM-1008', DATE_ADD(CURDATE(), INTERVAL 3 DAY), '10:00:00', '12:00:00', 3, 'Wawancara & Diskusi Media', 'Booked'
    UNION ALL SELECT 'MEM-1003', DATE_SUB(CURDATE(), INTERVAL 3 DAY), '09:00:00', '11:00:00', 4, 'Diskusi Jurnalistik', 'Completed'
    UNION ALL SELECT 'MEM-1009', DATE_SUB(CURDATE(), INTERVAL 10 DAY), '13:00:00', '15:00:00', 8, 'Forum Akademik Bulanan', 'Completed'
    UNION ALL SELECT 'MEM-1010', DATE_SUB(CURDATE(), INTERVAL 12 DAY), '15:00:00', '17:00:00', 3, 'Kelompok Belajar Sejarah', 'Cancelled'
    UNION ALL SELECT 'MEM-1013', DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '10:00:00', '13:00:00', 6, 'Workshop Metodologi Riset', 'Completed'
    UNION ALL SELECT 'MEM-1004', DATE_SUB(CURDATE(), INTERVAL 1 YEAR), '09:00:00', '12:00:00', 7, 'Simposium Akhir Tahun', 'Completed'
    UNION ALL SELECT 'MEM-1002', DATE_SUB(CURDATE(), INTERVAL 2 YEAR), '14:00:00', '16:00:00', 5, 'Kajian Literatur Klasik', 'Completed'
) rb
JOIN users u ON u.member_code = rb.mc
WHERE NOT EXISTS (
    SELECT 1 FROM room_bookings ex
    WHERE ex.booking_date = rb.booking_date AND ex.start_time = rb.start_time AND ex.end_time = rb.end_time
);
