package com.kelompok1.util;

import com.kelompok1.config.DatabaseHelper;
import com.kelompok1.service.UserService;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Generates realistic, idempotent synthetic data across users, books, visits,
 * and room_bookings spanning daily, monthly, and multi-year time ranges.
 */
public class DataPopulator {

    private static final long RANDOM_SEED = 20261207L;

    private record MemberSeed(
            String username, String fullName, String email, String phone,
            String status, String address, String memberCode, String visitorCategory,
            LocalDate createdDate
    ) {}

    private record BookSeed(
            String title, String author, String callNumber, String publisher,
            String language, String isbn, String classification, String edition,
            int totalCopies, int availableCopies, LocalDate createdDate
    ) {}

    private record MemberRef(int userId, String memberCode, String visitorCategory) {}

    public static void main(String[] args) {
        boolean reset = args != null && args.length > 0 && "--reset".equalsIgnoreCase(args[0]);
        System.out.println("Starting synthetic data population (reset=" + reset + ")...");
        try {
            populateAll(reset);
            System.out.println("Synthetic data population completed!");
        } catch (Exception e) {
            System.err.println("Error populating synthetic data: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void populateAll(boolean reset) throws SQLException {
        DatabaseHelper.initializeDatabase();
        try (Connection conn = DatabaseHelper.getConnection()) {
            if (reset) {
                resetSyntheticData(conn);
            }
            populateForDate(conn, LocalDate.now(), false);
        }
    }

    /**
     * Called automatically during application startup so that daily, monthly,
     * yearly, and all-time reports always have non-empty synthetic data regardless
     * of the current calendar date.
     */
    public static void ensureStartupSyntheticData() throws SQLException {
        try (Connection conn = DatabaseHelper.getConnection()) {
            populateForDate(conn, LocalDate.now(), true);
        }
    }

    static void populateForDate(Connection conn, LocalDate today, boolean recordLiveVisit) throws SQLException {
        Random rng = new Random(RANDOM_SEED);
        int insertedUsers = insertSyntheticMembers(conn, today);
        insertedUsers += ensureDailyMembers(conn, today);
        int insertedBooks = insertSyntheticBooks(conn, today);
        insertedBooks += ensureDailyBooks(conn, today);
        List<MemberRef> activeMembers = loadActiveMembers(conn);
        int insertedVisits = insertSyntheticVisits(conn, activeMembers, today, rng, recordLiveVisit);
        int insertedBookings = insertSyntheticBookings(conn, activeMembers, today, rng);

        System.out.printf(
                "Synthetic data ready (%s): +%d users, +%d books, +%d visits, +%d room_bookings.%n",
                today, insertedUsers, insertedBooks, insertedVisits, insertedBookings
        );
    }

    private static void resetSyntheticData(Connection conn) throws SQLException {
        System.out.println("Resetting previous synthetic records...");
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("SET FOREIGN_KEY_CHECKS = 0");
            stmt.execute("DELETE FROM visits");
            stmt.execute("DELETE FROM room_bookings");
            stmt.execute("DELETE FROM users WHERE role = 'Member' AND member_code LIKE 'MEM-10%'");
            stmt.execute("DELETE FROM books");
            stmt.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
    }

    private static int insertSyntheticMembers(Connection conn, LocalDate today) throws SQLException {
        String passwordHash = UserService.hashPassword("member123");
        List<MemberSeed> seeds = buildMemberSeeds(today);
        String sql = "INSERT IGNORE INTO users " +
                "(username, password_hash, full_name, email, phone, role, status, address, member_code, visitor_category, created_at) " +
                "VALUES (?, ?, ?, ?, ?, 'Member', ?, ?, ?, ?, ?)";

        int count = 0;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (MemberSeed m : seeds) {
                ps.setString(1, m.username());
                ps.setString(2, passwordHash);
                ps.setString(3, m.fullName());
                ps.setString(4, m.email());
                ps.setString(5, m.phone());
                ps.setString(6, m.status());
                ps.setString(7, m.address());
                ps.setString(8, m.memberCode());
                ps.setString(9, m.visitorCategory());
                ps.setTimestamp(10, Timestamp.valueOf(LocalDateTime.of(m.createdDate(), LocalTime.of(9, 30))));
                count += ps.executeUpdate();
            }
        }
        return count;
    }

    private static int insertSyntheticBooks(Connection conn, LocalDate today) throws SQLException {
        Set<String> existingTitles = new HashSet<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT LOWER(title) FROM books")) {
            while (rs.next()) {
                existingTitles.add(rs.getString(1));
            }
        }

        List<BookSeed> seeds = buildBookSeeds(today);
        String sql = "INSERT INTO books " +
                "(title, author, call_number, publisher, language, isbn, classification, edition, total_copies, available_copies, created_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        int count = 0;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (BookSeed b : seeds) {
                if (existingTitles.contains(b.title().toLowerCase())) {
                    continue;
                }
                ps.setString(1, b.title());
                ps.setString(2, b.author());
                ps.setString(3, b.callNumber());
                ps.setString(4, b.publisher());
                ps.setString(5, b.language());
                ps.setString(6, b.isbn());
                ps.setString(7, b.classification());
                ps.setString(8, b.edition());
                ps.setInt(9, b.totalCopies());
                ps.setInt(10, b.availableCopies());
                ps.setTimestamp(11, Timestamp.valueOf(LocalDateTime.of(b.createdDate(), LocalTime.of(10, 0))));
                count += ps.executeUpdate();
                existingTitles.add(b.title().toLowerCase());
            }
        }
        return count;
    }

    private static int ensureDailyMembers(Connection conn, LocalDate today) throws SQLException {
        int existingToday = 0;
        String countSql = "SELECT COUNT(*) FROM users WHERE role = 'Member' AND DATE(created_at) = ?";
        try (PreparedStatement ps = conn.prepareStatement(countSql)) {
            ps.setDate(1, Date.valueOf(today));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    existingToday = rs.getInt(1);
                }
            }
        }
        if (existingToday >= 2) {
            return 0;
        }

        int nextMemberNum = 2001;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT COALESCE(MAX(CAST(SUBSTRING(member_code, 5) AS UNSIGNED)), 2000) " +
                     "FROM users WHERE member_code REGEXP '^MEM-[0-9]+$'")) {
            if (rs.next()) {
                nextMemberNum = Math.max(2001, rs.getInt(1) + 1);
            }
        }

        String[] names = {
                "Raka Pratama", "Nisa Permata", "Bayu Nugraha", "Sari Melati",
                "Teguh Santoso", "Wulan Safitri", "Rizky Fadillah", "Intan Kusuma",
                "Galih Permana", "Vina Oktaviani", "Daffa Hidayat", "Nadia Azhari"
        };
        String[] categories = {"Mahasiswa", "Peneliti", "Wartawan", "Akademisi", "Umum"};
        String passwordHash = UserService.hashPassword("member123");
        String dateTag = today.format(DateTimeFormatter.BASIC_ISO_DATE);

        String insertSql = "INSERT IGNORE INTO users " +
                "(username, password_hash, full_name, email, phone, role, status, address, member_code, visitor_category, created_at) " +
                "VALUES (?, ?, ?, ?, ?, 'Member', 'Active', ?, ?, ?, ?)";

        int needed = 2 - existingToday;
        int inserted = 0;
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            for (int i = 0; i < needed; i++) {
                int idx = existingToday + i + 1;
                String fullName = names[(today.getDayOfYear() + i) % names.length];
                String username = "anggota_" + dateTag + "_" + idx;
                String email = "anggota." + dateTag + "." + idx + "@example.com";
                String phone = String.format("0812%08d", (today.getDayOfYear() * 100 + idx) % 100_000_000);
                String memberCode = String.format("MEM-%04d", nextMemberNum + i);
                String category = categories[(today.getDayOfYear() + i) % categories.length];

                ps.setString(1, username);
                ps.setString(2, passwordHash);
                ps.setString(3, fullName);
                ps.setString(4, email);
                ps.setString(5, phone);
                ps.setString(6, "Jl. Kebebasan No. " + (10 + idx) + ", Jakarta");
                ps.setString(7, memberCode);
                ps.setString(8, category);
                ps.setTimestamp(9, Timestamp.valueOf(LocalDateTime.of(today, LocalTime.of(8 + i, 15))));
                inserted += ps.executeUpdate();
            }
        }
        return inserted;
    }

    private static int ensureDailyBooks(Connection conn, LocalDate today) throws SQLException {
        int existingToday = 0;
        String countSql = "SELECT COUNT(*) FROM books WHERE DATE(created_at) = ?";
        try (PreparedStatement ps = conn.prepareStatement(countSql)) {
            ps.setDate(1, Date.valueOf(today));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    existingToday = rs.getInt(1);
                }
            }
        }
        if (existingToday >= 2) {
            return 0;
        }

        Set<String> existingTitles = new HashSet<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT LOWER(title) FROM books")) {
            while (rs.next()) {
                existingTitles.add(rs.getString(1));
            }
        }

        BookSeed[] pool = {
                new BookSeed("Etika Protestan dan Semangat Kapitalisme", "Max Weber", "SOC-002", "Narasi", "Indonesia", "978-979-168-501-6", "306.6", "Kedua", 3, 2, today),
                new BookSeed("Republik", "Plato", "PHI-004", "Basabasi", "Indonesia", "978-602-6651-82-2", "321.07", "Pertama", 4, 3, today),
                new BookSeed("Sejarah Filsafat Barat", "Bertrand Russell", "PHI-005", "Pustaka Pelajar", "Indonesia", "978-979-9483-91-1", "190", "Ketiga", 2, 2, today),
                new BookSeed("Pengantar Ilmu Politik", "Miriam Budiardjo", "POL-004", "Gramedia Pustaka Utama", "Indonesia", "978-979-22-3608-8", "320", "Revisi", 5, 4, today),
                new BookSeed("Arsitektur Perangkat Lunak Modern", "Martin Fowler", "COMP-004", "Addison-Wesley", "English", "978-0321815736", "005.12", "First", 2, 1, today),
                new BookSeed("Jalan Demokrasi Indonesia", "Hendra Wijaya", "POL-005", "Freedom Press", "Indonesia", "978-602-9910-12-4", "320.9598", "Pertama", 3, 0, today)
        };

        String insertSql = "INSERT INTO books " +
                "(title, author, call_number, publisher, language, isbn, classification, edition, total_copies, available_copies, created_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        int needed = 2 - existingToday;
        int inserted = 0;
        String dateTag = today.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            for (int i = 0; i < needed; i++) {
                BookSeed b = pool[(today.getDayOfYear() + i) % pool.length];
                String title = b.title();
                if (existingTitles.contains(title.toLowerCase())) {
                    title = title + " (" + dateTag + " #" + (existingToday + i + 1) + ")";
                }
                ps.setString(1, title);
                ps.setString(2, b.author());
                ps.setString(3, b.callNumber());
                ps.setString(4, b.publisher());
                ps.setString(5, b.language());
                ps.setString(6, b.isbn());
                ps.setString(7, b.classification());
                ps.setString(8, b.edition());
                ps.setInt(9, b.totalCopies());
                ps.setInt(10, b.availableCopies());
                ps.setTimestamp(11, Timestamp.valueOf(LocalDateTime.of(today, LocalTime.of(9, 10 + i))));
                inserted += ps.executeUpdate();
                existingTitles.add(title.toLowerCase());
            }
        }
        return inserted;
    }

    private static List<MemberRef> loadActiveMembers(Connection conn) throws SQLException {
        List<MemberRef> list = new ArrayList<>();
        String sql = "SELECT user_id, member_code, visitor_category FROM users " +
                "WHERE role = 'Member' AND status = 'Active' ORDER BY user_id";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new MemberRef(
                        rs.getInt("user_id"),
                        rs.getString("member_code"),
                        rs.getString("visitor_category")
                ));
            }
        }
        return list;
    }

    private static int insertSyntheticVisits(
            Connection conn, List<MemberRef> members, LocalDate today, Random rng, boolean recordLiveVisit) throws SQLException {
        if (members.isEmpty()) {
            return 0;
        }

        Set<String> existingKeys = new HashSet<>();
        Map<LocalDate, Integer> countByDate = new HashMap<>();
        Map<String, Integer> countByYearMonth = new HashMap<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT user_id, visit_date, check_in_time FROM visits")) {
            while (rs.next()) {
                Date sqlDate = rs.getDate(2);
                LocalDate ld = sqlDate.toLocalDate();
                existingKeys.add(rs.getInt(1) + "|" + sqlDate + "|" + rs.getTime(3));
                countByDate.merge(ld, 1, Integer::sum);
                countByYearMonth.merge(ld.getYear() + "-" + ld.getMonthValue(), 1, Integer::sum);
            }
        }

        String sql = "INSERT INTO visits (user_id, member_code, visitor_category, visit_date, check_in_time, created_at) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        int count = 0;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            // 0. Always record one fresh live check-in on startup so new launches always generate activity
            if (recordLiveVisit) {
                LocalTime nowTime = LocalTime.now().truncatedTo(ChronoUnit.SECONDS);
                int idx = Math.floorMod((int) (System.currentTimeMillis() / 1000L), members.size());
                MemberRef liveMember = members.get(idx);
                count += addVisitIfAbsent(ps, existingKeys, liveMember, today, nowTime);
            }

            // 1. Today: ensure at least 14 visits across all categories
            int existingToday = countByDate.getOrDefault(today, 0);
            for (int i = existingToday; i < 14; i++) {
                MemberRef m = members.get((i * 3 + today.getDayOfYear()) % members.size());
                LocalTime t = LocalTime.of(8 + (i / 2), (i % 2 == 0) ? 15 : 40);
                count += addVisitIfAbsent(ps, existingKeys, m, today, t);
            }

            // 2. Earlier days in current month (only if that day has no visits yet)
            LocalDate monthStart = today.withDayOfMonth(1);
            for (LocalDate d = monthStart; d.isBefore(today); d = d.plusDays(1)) {
                int dailyVisits = 2 + rng.nextInt(3);
                if (countByDate.getOrDefault(d, 0) > 0) {
                    continue;
                }
                for (int i = 0; i < dailyVisits; i++) {
                    MemberRef m = members.get(rng.nextInt(members.size()));
                    LocalTime t = LocalTime.of(9 + rng.nextInt(8), rng.nextInt(60));
                    count += addVisitIfAbsent(ps, existingKeys, m, d, t);
                }
            }

            // 3. Earlier months in current year (Jan .. month-1)
            for (int month = 1; month < today.getMonthValue(); month++) {
                int monthVisits = 10 + rng.nextInt(5);
                if (countByYearMonth.getOrDefault(today.getYear() + "-" + month, 0) >= monthVisits) {
                    continue;
                }
                for (int i = 0; i < monthVisits; i++) {
                    int maxDay = LocalDate.of(today.getYear(), month, 1).lengthOfMonth();
                    LocalDate d = LocalDate.of(today.getYear(), month, 1 + rng.nextInt(maxDay));
                    MemberRef m = members.get(rng.nextInt(members.size()));
                    LocalTime t = LocalTime.of(8 + rng.nextInt(9), rng.nextInt(60));
                    count += addVisitIfAbsent(ps, existingKeys, m, d, t);
                }
            }

            // 4. Previous 2 years (year - 1 and year - 2)
            for (int yearOffset = 1; yearOffset <= 2; yearOffset++) {
                int yr = today.getYear() - yearOffset;
                int perMonth = yearOffset == 1 ? 7 : 5;
                for (int month = 1; month <= 12; month++) {
                    if (countByYearMonth.getOrDefault(yr + "-" + month, 0) >= perMonth) {
                        continue;
                    }
                    int maxDay = LocalDate.of(yr, month, 1).lengthOfMonth();
                    for (int i = 0; i < perMonth; i++) {
                        LocalDate d = LocalDate.of(yr, month, 1 + rng.nextInt(maxDay));
                        MemberRef m = members.get(rng.nextInt(members.size()));
                        LocalTime t = LocalTime.of(8 + rng.nextInt(9), rng.nextInt(60));
                        count += addVisitIfAbsent(ps, existingKeys, m, d, t);
                    }
                }
            }
            ps.executeBatch();
        }
        return count;
    }

    private static int addVisitIfAbsent(
            PreparedStatement ps, Set<String> existingKeys,
            MemberRef member, LocalDate date, LocalTime time) throws SQLException {
        Time sqlTime = Time.valueOf(time);
        String key = member.userId() + "|" + Date.valueOf(date) + "|" + sqlTime;
        if (existingKeys.contains(key)) {
            return 0;
        }
        ps.setInt(1, member.userId());
        ps.setString(2, member.memberCode());
        ps.setString(3, member.visitorCategory() != null ? member.visitorCategory() : "Umum");
        ps.setDate(4, Date.valueOf(date));
        ps.setTime(5, sqlTime);
        ps.setTimestamp(6, Timestamp.valueOf(LocalDateTime.of(date, time)));
        ps.addBatch();
        existingKeys.add(key);
        return 1;
    }

    private static int insertSyntheticBookings(
            Connection conn, List<MemberRef> members, LocalDate today, Random rng) throws SQLException {
        if (members.isEmpty()) {
            return 0;
        }

        Map<LocalDate, List<int[]>> occupiedByDate = new HashMap<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT booking_date, start_time, end_time FROM room_bookings")) {
            while (rs.next()) {
                LocalDate d = rs.getDate(1).toLocalDate();
                int s = rs.getTime(2).toLocalTime().getHour();
                int e = rs.getTime(3).toLocalTime().getHour();
                occupiedByDate.computeIfAbsent(d, k -> new ArrayList<>()).add(new int[]{s, e});
            }
        }

        String[] purposes = {
                "Diskusi Skripsi Politik", "Kajian Kebijakan Publik", "Bedah Buku Filsafat",
                "Rapat Riset Mahasiswa", "Diskusi Jurnalistik", "Forum Akademik",
                "Kelompok Belajar Sejarah", "Workshop Metodologi Riset"
        };

        String sql = "INSERT INTO room_bookings " +
                "(user_id, member_code, room_name, booking_date, start_time, end_time, participant_count, purpose, status, created_at) " +
                "VALUES (?, ?, 'Ruang Diskusi (Kapasitas 8 Orang)', ?, ?, ?, ?, ?, ?, ?)";

        int count = 0;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            // Today: morning completed, mid-day in use, afternoon booked
            count += addBookingIfFree(ps, occupiedByDate, members.get(0), today, 8, 10, 5, purposes[0], "Completed");
            count += addBookingIfFree(ps, occupiedByDate, members.get(1 % members.size()), today, 10, 12, 4, purposes[1], "In Use");
            count += addBookingIfFree(ps, occupiedByDate, members.get(2 % members.size()), today, 15, 17, 6, purposes[2], "Booked");

            // Upcoming H+1 .. H+7
            for (int d = 1; d <= 7; d++) {
                LocalDate date = today.plusDays(d);
                MemberRef m1 = members.get((d * 2) % members.size());
                count += addBookingIfFree(ps, occupiedByDate, m1, date, 9, 11, 3 + (d % 5), purposes[d % purposes.length], "Booked");
                if (d % 2 == 1) {
                    MemberRef m2 = members.get((d * 3 + 1) % members.size());
                    count += addBookingIfFree(ps, occupiedByDate, m2, date, 14, 16, 4 + (d % 4), purposes[(d + 2) % purposes.length], "Booked");
                }
            }

            // Past days in current month
            for (int d = 1; d < today.getDayOfMonth(); d += 2) {
                LocalDate date = today.withDayOfMonth(d);
                MemberRef m = members.get(rng.nextInt(members.size()));
                String status = (d % 6 == 0) ? "Cancelled" : "Completed";
                count += addBookingIfFree(ps, occupiedByDate, m, date, 10, 12, 2 + rng.nextInt(7), purposes[rng.nextInt(purposes.length)], status);
            }

            // Earlier months in current year
            for (int month = 1; month < today.getMonthValue(); month++) {
                for (int slot = 0; slot < 2; slot++) {
                    LocalDate date = LocalDate.of(today.getYear(), month, 5 + slot * 12);
                    MemberRef m = members.get(rng.nextInt(members.size()));
                    String status = (month % 4 == 0 && slot == 1) ? "Cancelled" : "Completed";
                    count += addBookingIfFree(ps, occupiedByDate, m, date, 9 + slot * 4, 11 + slot * 4, 3 + rng.nextInt(6), purposes[rng.nextInt(purposes.length)], status);
                }
            }

            // Previous 2 years
            for (int yearOffset = 1; yearOffset <= 2; yearOffset++) {
                int yr = today.getYear() - yearOffset;
                for (int month = 2; month <= 12; month += 2) {
                    LocalDate date = LocalDate.of(yr, month, 10 + yearOffset * 3);
                    MemberRef m = members.get(rng.nextInt(members.size()));
                    String status = (month == 6) ? "Cancelled" : "Completed";
                    count += addBookingIfFree(ps, occupiedByDate, m, date, 13, 15, 3 + rng.nextInt(6), purposes[rng.nextInt(purposes.length)], status);
                }
            }

            ps.executeBatch();
        }
        return count;
    }

    private static int addBookingIfFree(
            PreparedStatement ps, Map<LocalDate, List<int[]>> occupiedByDate,
            MemberRef member, LocalDate date, int startHour, int endHour,
            int participants, String purpose, String status) throws SQLException {
        List<int[]> slots = occupiedByDate.computeIfAbsent(date, k -> new ArrayList<>());
        for (int[] existing : slots) {
            if (startHour < existing[1] && endHour > existing[0]) {
                return 0;
            }
        }
        ps.setInt(1, member.userId());
        ps.setString(2, member.memberCode());
        ps.setDate(3, Date.valueOf(date));
        ps.setTime(4, Time.valueOf(LocalTime.of(startHour, 0)));
        ps.setTime(5, Time.valueOf(LocalTime.of(endHour, 0)));
        ps.setInt(6, participants);
        ps.setString(7, purpose);
        ps.setString(8, status);
        ps.setTimestamp(9, Timestamp.valueOf(LocalDateTime.of(date.minusDays(1), LocalTime.of(10, 0))));
        ps.addBatch();
        slots.add(new int[]{startHour, endHour});
        return 1;
    }

    private static List<MemberSeed> buildMemberSeeds(LocalDate today) {
        return List.of(
                new MemberSeed("budi_s", "Budi Santoso", "budi@example.com", "081234567890", "Active", "Jl. Merdeka No. 10, Jakarta", "MEM-1001", "Mahasiswa", today.minusDays(700)),
                new MemberSeed("siti_a", "Siti Aminah", "siti@example.com", "081298765432", "Active", "Jl. Melati No. 5, Bandung", "MEM-1002", "Peneliti", today.minusDays(640)),
                new MemberSeed("andi_r", "Andi Rahman", "andi@example.com", "085612345678", "Active", "Jl. Pahlawan No. 2, Surabaya", "MEM-1003", "Wartawan", today.minusDays(580)),
                new MemberSeed("rara_k", "Rara Kirana", "rara@example.com", "087812345678", "Active", "Jl. Kenangan No. 99, Yogyakarta", "MEM-1004", "Akademisi", today.minusDays(510)),
                new MemberSeed("joko_w", "Joko Widodo", "joko@example.com", "081198765432", "Active", "Jl. Raya Bogor No. 12, Bogor", "MEM-1005", "Umum", today.minusDays(450)),
                new MemberSeed("nadia_p", "Nadia Putri", "nadia.putri@example.com", "081211223344", "Active", "Jl. Proklamasi No. 41, Jakarta Pusat", "MEM-1006", "Mahasiswa", today.minusDays(390)),
                new MemberSeed("dimas_a", "Dimas Anggara", "dimas.anggara@example.com", "081322334455", "Active", "Jl. Cikini Raya No. 18, Jakarta Pusat", "MEM-1007", "Peneliti", today.minusDays(350)),
                new MemberSeed("laras_w", "Larasati Wijaya", "laras.wijaya@example.com", "081533445566", "Active", "Jl. Tebet Barat No. 22, Jakarta Selatan", "MEM-1008", "Wartawan", today.minusDays(310)),
                new MemberSeed("fajar_n", "Fajar Nugroho", "fajar.nugroho@example.com", "081644556677", "Active", "Jl. Salemba Tengah No. 7, Jakarta Pusat", "MEM-1009", "Akademisi", today.minusDays(275)),
                new MemberSeed("tiara_m", "Tiara Maharani", "tiara.maharani@example.com", "081755667788", "Active", "Jl. Kemang Timur No. 14, Jakarta Selatan", "MEM-1010", "Mahasiswa", today.minusDays(240)),
                new MemberSeed("reza_h", "Reza Hakim", "reza.hakim@example.com", "081866778899", "Active", "Jl. Rawamangun Muka No. 3, Jakarta Timur", "MEM-1011", "Mahasiswa", today.minusDays(210)),
                new MemberSeed("ayu_l", "Ayu Lestari", "ayu.lestari@example.com", "081977889900", "Suspended", "Jl. Slipi Jaya No. 9, Jakarta Barat", "MEM-1012", "Umum", today.minusDays(180)),
                new MemberSeed("bagas_p", "Bagas Pratama", "bagas.pratama@example.com", "082188990011", "Active", "Jl. Diponegoro No. 25, Jakarta Pusat", "MEM-1013", "Peneliti", today.minusDays(150)),
                new MemberSeed("citra_d", "Citra Dewi", "citra.dewi@example.com", "082299001122", "Active", "Jl. Matraman Raya No. 60, Jakarta Timur", "MEM-1014", "Wartawan", today.minusDays(120)),
                new MemberSeed("hendra_k", "Hendra Kusuma", "hendra.kusuma@example.com", "082300112233", "Active", "Jl. Fatmawati No. 33, Jakarta Selatan", "MEM-1015", "Akademisi", today.minusDays(90)),
                new MemberSeed("maya_s", "Maya Sari", "maya.sari@example.com", "085211223344", "Active", "Jl. Margonda Raya No. 88, Depok", "MEM-1016", "Mahasiswa", today.minusDays(60)),
                new MemberSeed("arif_b", "Arif Budiman", "arif.budiman@example.com", "085322334455", "Active", "Jl. Kalibata Selatan No. 11, Jakarta Selatan", "MEM-1017", "Peneliti", today.minusDays(45)),
                new MemberSeed("putri_a", "Putri Andini", "putri.andini@example.com", "085733445566", "Suspended", "Jl. Bintaro Utama No. 4, Tangerang Selatan", "MEM-1018", "Umum", today.minusDays(30)),
                new MemberSeed("ilham_r", "Ilham Ramadhan", "ilham.ramadhan@example.com", "085844556677", "Active", "Jl. Cempaka Putih No. 19, Jakarta Pusat", "MEM-1019", "Mahasiswa", today.minusDays(14)),
                new MemberSeed("salsa_n", "Salsa Nabila", "salsa.nabila@example.com", "087755667788", "Active", "Jl. Menteng Dalam No. 5, Jakarta Selatan", "MEM-1020", "Akademisi", today.minusDays(7)),
                new MemberSeed("yoga_p", "Yoga Pratama", "yoga.pratama@example.com", "087866778899", "Active", "Jl. Pondok Indah No. 12, Jakarta Selatan", "MEM-1021", "Wartawan", today.minusDays(2)),
                new MemberSeed("kartika_w", "Kartika Wulandari", "kartika.w@example.com", "089677889900", "Active", "Jl. Pramuka No. 27, Jakarta Timur", "MEM-1022", "Mahasiswa", today),
                new MemberSeed("faris_m", "Faris Maulana", "faris.maulana@example.com", "089788990011", "Active", "Jl. Kebon Sirih No. 16, Jakarta Pusat", "MEM-1023", "Peneliti", today),
                new MemberSeed("dina_f", "Dina Fitria", "dina.fitria@example.com", "089899001122", "Active", "Jl. Kuningan Barat No. 8, Jakarta Selatan", "MEM-1024", "Umum", today)
        );
    }

    private static List<BookSeed> buildBookSeeds(LocalDate today) {
        return List.of(
                new BookSeed("Laskar Pelangi", "Andrea Hirata", "IND-FIC-001", "Bentang Pustaka", "Indonesia", "978-979-3062-79-2", "899.221", "Pertama", 5, 5, today.minusDays(650)),
                new BookSeed("Bumi Manusia", "Pramoedya Ananta Toer", "IND-FIC-002", "Hasta Mitra", "Indonesia", "978-979-97312-3-4", "899.221", "Revisi", 3, 3, today.minusDays(600)),
                new BookSeed("Clean Code", "Robert C. Martin", "COMP-001", "Prentice Hall", "English", "978-0132350884", "005.13", "First", 2, 2, today.minusDays(540)),
                new BookSeed("Filosofi Teras", "Henry Manampiring", "PHI-001", "Kompas Ilmu", "Indonesia", "978-602-412-518-9", "100", "Cetakan ke-12", 4, 4, today.minusDays(480)),
                new BookSeed("Sapiens: Riwayat Singkat Umat Manusia", "Yuval Noah Harari", "HIS-001", "KPG", "Indonesia", "978-602-424-697-6", "900", "Ketiga", 6, 6, today.minusDays(420)),
                new BookSeed("Harry Potter dan Batu Bertuah", "J.K. Rowling", "FIC-003", "Gramedia", "Indonesia", "978-979-22-6815-7", "823", "Pertama", 2, 2, today.minusDays(365)),
                new BookSeed("Atomic Habits", "James Clear", "SELF-001", "Gramedia Pustaka Utama", "Indonesia", "978-602-06-3317-6", "158.1", "Revisi", 10, 10, today.minusDays(320)),
                new BookSeed("Dune", "Frank Herbert", "FIC-004", "Chilton Books", "English", "978-0441172719", "813", "First", 1, 1, today.minusDays(290)),
                new BookSeed("The Origins of Political Order", "Francis Fukuyama", "POL-001", "Farrar, Straus and Giroux", "English", "978-0374533229", "320.1", "First", 3, 2, today.minusDays(260)),
                new BookSeed("Political Order and Political Decay", "Francis Fukuyama", "POL-002", "Farrar, Straus and Giroux", "English", "978-0374535629", "320.3", "First", 2, 0, today.minusDays(240)),
                new BookSeed("Why Nations Fail", "Daron Acemoglu & James A. Robinson", "ECO-001", "Crown Business", "English", "978-0307719225", "338.9", "First", 4, 3, today.minusDays(210)),
                new BookSeed("The Open Society and Its Enemies", "Karl Popper", "PHI-002", "Routledge", "English", "978-0415610216", "321.8", "One-Volume", 2, 2, today.minusDays(180)),
                new BookSeed("On Liberty", "John Stuart Mill", "PHI-003", "Penguin Classics", "English", "978-0140432077", "323.44", "Classic", 3, 3, today.minusDays(150)),
                new BookSeed("Democracy in America", "Alexis de Tocqueville", "POL-003", "University of Chicago Press", "English", "978-0226805368", "320.973", "Critical", 2, 1, today.minusDays(120)),
                new BookSeed("Imagined Communities", "Benedict Anderson", "SOC-001", "Verso", "English", "978-1784786755", "320.54", "Revised", 3, 0, today.minusDays(95)),
                new BookSeed("Nusantara: Sejarah Indonesia", "Bernard H.M. Vlekke", "HIS-002", "KPG", "Indonesia", "978-979-91-0117-4", "959.8", "Keenam", 4, 4, today.minusDays(75)),
                new BookSeed("Sejarah Indonesia Modern 1200-2008", "M.C. Ricklefs", "HIS-003", "Serambi Ilmu Semesta", "Indonesia", "978-979-024-115-2", "959.8", "Keempat", 3, 2, today.minusDays(60)),
                new BookSeed("Di Bawah Bendera Revolusi", "Soekarno", "HIS-004", "Panitia Penerbit", "Indonesia", "978-979-95123-0-7", "959.803", "Edisi Lengkap", 2, 2, today.minusDays(45)),
                new BookSeed("Tan Malaka: Dari Penjara ke Penjara", "Tan Malaka", "BIO-001", "Narasi", "Indonesia", "978-979-168-341-8", "923.2", "Cetakan ke-5", 3, 3, today.minusDays(35)),
                new BookSeed("Pulang", "Leila S. Chudori", "IND-FIC-003", "KPG", "Indonesia", "978-979-91-0515-8", "899.221", "Kesepuluh", 4, 3, today.minusDays(25)),
                new BookSeed("Cantik Itu Luka", "Eka Kurniawan", "IND-FIC-004", "Gramedia Pustaka Utama", "Indonesia", "978-602-03-1258-3", "899.221", "Revisi", 3, 0, today.minusDays(18)),
                new BookSeed("1984", "George Orwell", "FIC-005", "Penguin Books", "English", "978-0141036144", "823.912", "Modern Classics", 5, 4, today.minusDays(12)),
                new BookSeed("Thinking, Fast and Slow", "Daniel Kahneman", "PSY-001", "Farrar, Straus and Giroux", "English", "978-0374533557", "153.4", "Paperback", 3, 3, today.minusDays(6)),
                new BookSeed("Designing Data-Intensive Applications", "Martin Kleppmann", "COMP-002", "O'Reilly Media", "English", "978-1449373320", "005.74", "First", 2, 2, today.minusDays(2)),
                new BookSeed("Effective Java", "Joshua Bloch", "COMP-003", "Addison-Wesley", "English", "978-0134685991", "005.133", "Third", 3, 3, today)
        );
    }
}
