-- Synthetic visit data for Visit Analytics (JFreeChart) and Visitors Report (JasperReports)
-- Covers all 5 visitor categories: Mahasiswa, Peneliti, Wartawan, Akademisi, Umum
-- Spread across November 2026 and December 2026 (including CURDATE())

-- Ensure diverse visitor categories on existing demo members
UPDATE users SET visitor_category = 'Mahasiswa' WHERE member_code IN ('MEMBER-1001', 'MEM-0019');
UPDATE users SET visitor_category = 'Peneliti'  WHERE member_code = 'MEMBER-1002';
UPDATE users SET visitor_category = 'Wartawan'  WHERE member_code = 'MEMBER-1003';
UPDATE users SET visitor_category = 'Akademisi' WHERE member_code = 'MEMBER-1004';
UPDATE users SET visitor_category = 'Umum'      WHERE member_code IN ('MEMBER-1005', 'MEM-0007');

-- December 2026 visits (40 synthetic records across all 5 categories)
INSERT INTO visits (user_id, member_code, visitor_category, visit_date, check_in_time)
SELECT u.user_id, u.member_code, v.cat, v.vdate, v.vtime
FROM (
    -- Today (2026-12-01) - 12 visits
    SELECT 'MEMBER-1001' AS mcode, 'Mahasiswa' AS cat, '2026-12-01' AS vdate, '08:30:00' AS vtime UNION ALL
    SELECT 'MEM-0019',    'Mahasiswa', '2026-12-01', '08:45:00' UNION ALL
    SELECT 'MEMBER-1002', 'Peneliti',  '2026-12-01', '09:10:00' UNION ALL
    SELECT 'MEMBER-1004', 'Akademisi', '2026-12-01', '09:35:00' UNION ALL
    SELECT 'MEMBER-1003', 'Wartawan',  '2026-12-01', '10:05:00' UNION ALL
    SELECT 'MEM-0007',    'Umum',      '2026-12-01', '10:20:00' UNION ALL
    SELECT 'MEMBER-1001', 'Mahasiswa', '2026-12-01', '11:00:00' UNION ALL
    SELECT 'MEMBER-1005', 'Umum',      '2026-12-01', '11:30:00' UNION ALL
    SELECT 'MEMBER-1002', 'Peneliti',  '2026-12-01', '13:15:00' UNION ALL
    SELECT 'MEM-0019',    'Mahasiswa', '2026-12-01', '14:00:00' UNION ALL
    SELECT 'MEMBER-1004', 'Akademisi', '2026-12-01', '14:40:00' UNION ALL
    SELECT 'MEMBER-1001', 'Mahasiswa', '2026-12-01', '15:25:00' UNION ALL

    -- Additional December 2026 dates (for monthly analytics & report distribution)
    SELECT 'MEMBER-1001', 'Mahasiswa', '2026-12-02', '09:00:00' UNION ALL
    SELECT 'MEM-0019',    'Mahasiswa', '2026-12-02', '09:20:00' UNION ALL
    SELECT 'MEMBER-1002', 'Peneliti',  '2026-12-02', '10:15:00' UNION ALL
    SELECT 'MEMBER-1004', 'Akademisi', '2026-12-02', '11:10:00' UNION ALL
    SELECT 'MEMBER-1003', 'Wartawan',  '2026-12-02', '13:30:00' UNION ALL
    SELECT 'MEM-0007',    'Umum',      '2026-12-02', '14:20:00' UNION ALL
    SELECT 'MEMBER-1001', 'Mahasiswa', '2026-12-03', '08:50:00' UNION ALL
    SELECT 'MEM-0019',    'Mahasiswa', '2026-12-03', '09:40:00' UNION ALL
    SELECT 'MEMBER-1002', 'Peneliti',  '2026-12-03', '10:30:00' UNION ALL
    SELECT 'MEMBER-1004', 'Akademisi', '2026-12-03', '13:05:00' UNION ALL
    SELECT 'MEMBER-1005', 'Umum',      '2026-12-03', '14:50:00' UNION ALL
    SELECT 'MEMBER-1001', 'Mahasiswa', '2026-12-04', '09:15:00' UNION ALL
    SELECT 'MEM-0019',    'Mahasiswa', '2026-12-04', '10:00:00' UNION ALL
    SELECT 'MEMBER-1002', 'Peneliti',  '2026-12-04', '11:25:00' UNION ALL
    SELECT 'MEMBER-1003', 'Wartawan',  '2026-12-04', '13:45:00' UNION ALL
    SELECT 'MEMBER-1004', 'Akademisi', '2026-12-04', '15:10:00' UNION ALL
    SELECT 'MEM-0007',    'Umum',      '2026-12-05', '09:30:00' UNION ALL
    SELECT 'MEMBER-1001', 'Mahasiswa', '2026-12-05', '10:45:00' UNION ALL
    SELECT 'MEMBER-1002', 'Peneliti',  '2026-12-05', '11:50:00' UNION ALL
    SELECT 'MEM-0019',    'Mahasiswa', '2026-12-05', '13:20:00' UNION ALL
    SELECT 'MEMBER-1004', 'Akademisi', '2026-12-05', '14:35:00' UNION ALL
    SELECT 'MEMBER-1003', 'Wartawan',  '2026-12-06', '09:50:00' UNION ALL
    SELECT 'MEMBER-1001', 'Mahasiswa', '2026-12-06', '10:30:00' UNION ALL
    SELECT 'MEMBER-1005', 'Umum',      '2026-12-06', '11:40:00' UNION ALL
    SELECT 'MEMBER-1002', 'Peneliti',  '2026-12-06', '13:55:00' UNION ALL
    SELECT 'MEM-0019',    'Mahasiswa', '2026-12-07', '08:55:00' UNION ALL
    SELECT 'MEMBER-1001', 'Mahasiswa', '2026-12-07', '10:10:00' UNION ALL
    SELECT 'MEMBER-1004', 'Akademisi', '2026-12-07', '14:15:00' UNION ALL

    -- November 2026 visits (15 synthetic records for month-over-month comparison)
    SELECT 'MEMBER-1001', 'Mahasiswa', '2026-11-25', '09:00:00' UNION ALL
    SELECT 'MEM-0019',    'Mahasiswa', '2026-11-25', '10:15:00' UNION ALL
    SELECT 'MEMBER-1002', 'Peneliti',  '2026-11-25', '11:30:00' UNION ALL
    SELECT 'MEMBER-1004', 'Akademisi', '2026-11-26', '09:20:00' UNION ALL
    SELECT 'MEMBER-1003', 'Wartawan',  '2026-11-26', '13:10:00' UNION ALL
    SELECT 'MEM-0007',    'Umum',      '2026-11-26', '15:00:00' UNION ALL
    SELECT 'MEMBER-1001', 'Mahasiswa', '2026-11-27', '08:40:00' UNION ALL
    SELECT 'MEMBER-1002', 'Peneliti',  '2026-11-27', '10:50:00' UNION ALL
    SELECT 'MEMBER-1004', 'Akademisi', '2026-11-27', '14:05:00' UNION ALL
    SELECT 'MEM-0019',    'Mahasiswa', '2026-11-28', '09:30:00' UNION ALL
    SELECT 'MEMBER-1003', 'Wartawan',  '2026-11-29', '10:20:00' UNION ALL
    SELECT 'MEMBER-1005', 'Umum',      '2026-11-29', '13:40:00' UNION ALL
    SELECT 'MEMBER-1001', 'Mahasiswa', '2026-11-30', '09:10:00' UNION ALL
    SELECT 'MEMBER-1002', 'Peneliti',  '2026-11-30', '11:45:00' UNION ALL
    SELECT 'MEMBER-1004', 'Akademisi', '2026-11-30', '15:20:00'
) v
JOIN users u ON u.member_code = v.mcode;
