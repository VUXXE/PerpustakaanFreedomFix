package com.kelompok1.service;

import com.kelompok1.config.DatabaseHelper;
import com.kelompok1.model.User;
import com.kelompok1.model.Visit;
import com.kelompok1.report.ReportPeriod;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Service for daily visitor check-in recording and monthly visitor background statistics.
 */
public class VisitService {

    private final UserService userService = new UserService();

    public static class CheckInResult {
        public final boolean success;
        public final String message;
        public final Visit visit;

        public CheckInResult(boolean success, String message, Visit visit) {
            this.success = success;
            this.message = message;
            this.visit = visit;
        }
    }

    public static boolean isValidVisitorCategory(String category) {
        if (category == null || category.isBlank()) {
            return false;
        }
        for (String valid : User.VISITOR_CATEGORIES) {
            if (valid.equals(category)) {
                return true;
            }
        }
        return false;
    }

    public static String normalizeVisitorCategory(String category) {
        if (category == null || category.isBlank()) {
            return "Umum";
        }
        for (String valid : User.VISITOR_CATEGORIES) {
            if (valid.equalsIgnoreCase(category.trim())) {
                return valid;
            }
        }
        return null;
    }

    /**
     * Records a visitor check-in by member code (or username/numeric user ID).
     * Automatically records current date and time, and resolves visitor category.
     */
    public CheckInResult checkIn(String memberInput, String categoryOverride) {
        if (memberInput == null || memberInput.trim().isEmpty()) {
            return new CheckInResult(false, "Masukkan atau scan Kode/ID Anggota terlebih dahulu.", null);
        }

        String normalizedOverride = null;
        if (categoryOverride != null && !categoryOverride.isBlank()) {
            normalizedOverride = normalizeVisitorCategory(categoryOverride);
            if (normalizedOverride == null) {
                return new CheckInResult(false, "Kategori pengunjung tidak valid: " + categoryOverride, null);
            }
        }

        User user = resolveMember(memberInput.trim());
        if (user == null) {
            return new CheckInResult(false, "Anggota dengan kode/ID \"" + memberInput.trim() + "\" tidak ditemukan.", null);
        }

        if (!"Active".equalsIgnoreCase(user.getStatus())) {
            return new CheckInResult(false, "Kartu anggota " + user.getFullName() + " berstatus " + user.getStatus() + " (tidak aktif).", null);
        }

        String effectiveCategory = normalizedOverride != null
                ? normalizedOverride
                : (isValidVisitorCategory(user.getVisitorCategory()) ? user.getVisitorCategory() : "Umum");

        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();

        String sql = "INSERT INTO visits (user_id, member_code, visitor_category, visit_date, check_in_time) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, user.getUserId());
            pstmt.setString(2, user.getMemberCode());
            pstmt.setString(3, effectiveCategory);
            pstmt.setString(4, today.toString());
            pstmt.setString(5, Time.valueOf(now).toString());

            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                Visit visit = new Visit();
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        visit.setVisitId(rs.getInt(1));
                    }
                }
                visit.setUserId(user.getUserId());
                visit.setMemberCode(user.getMemberCode());
                visit.setVisitorName(user.getFullName());
                visit.setVisitorCategory(effectiveCategory);
                visit.setVisitDate(today.toString());
                visit.setCheckInTime(now.format(DateTimeFormatter.ofPattern("HH:mm:ss")));

                String msg = String.format("Kunjungan tercatat: %s (%s) — %s %s",
                        user.getFullName(), effectiveCategory, visit.getVisitDate(), visit.getCheckInTime());
                return new CheckInResult(true, msg, visit);
            }
            return new CheckInResult(false, "Gagal menyimpan data kunjungan.", null);
        } catch (SQLException e) {
            e.printStackTrace();
            return new CheckInResult(false, "Kesalahan database: " + e.getMessage(), null);
        }
    }

    public User resolveMember(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        String trimmed = input.trim();
        User user = userService.getUserByMemberCode(trimmed);
        if (user != null) {
            return user;
        }
        // Fallback: numeric user ID
        if (trimmed.matches("\\d+")) {
            try {
                user = userService.getUserById(Integer.parseInt(trimmed));
                if (user != null) {
                    return user;
                }
            } catch (NumberFormatException ignored) {}
        }
        // Fallback: exact username match
        String sql = "SELECT * FROM users WHERE username = ? LIMIT 1";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, trimmed);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    User u = new User();
                    u.setUserId(rs.getInt("user_id"));
                    u.setMemberCode(rs.getString("member_code"));
                    u.setUsername(rs.getString("username"));
                    u.setFullName(rs.getString("full_name"));
                    u.setEmail(rs.getString("email"));
                    u.setPhone(rs.getString("phone"));
                    u.setRole(rs.getString("role"));
                    u.setStatus(rs.getString("status"));
                    u.setAddress(rs.getString("address"));
                    u.setVisitorCategory(rs.getString("visitor_category"));
                    return u;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Visit> getVisits(String query, String dateFilter, int page, int pageSize) {
        int offset = Math.max(0, (page - 1) * pageSize);
        List<Visit> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT v.*, u.full_name FROM visits v " +
                "JOIN users u ON v.user_id = u.user_id WHERE 1=1 "
        );
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, query, dateFilter);
        sql.append("ORDER BY v.visit_date DESC, v.check_in_time DESC, v.visit_id DESC LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add(offset);

        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
            bindParams(pstmt, params);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToVisit(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public int getVisitsCount(String query, String dateFilter) {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM visits v JOIN users u ON v.user_id = u.user_id WHERE 1=1 "
        );
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, query, dateFilter);

        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
            bindParams(pstmt, params);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public int getTodayVisitsCount() {
        String sql = "SELECT COUNT(*) FROM visits WHERE visit_date = " + DatabaseHelper.todaySql();
        try (Connection conn = DatabaseHelper.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public int getMonthVisitsCount(int month, int year) {
        String sql = "SELECT COUNT(*) FROM visits WHERE CAST(SUBSTR(visit_date, 6, 2) AS SIGNED) = ? AND CAST(SUBSTR(visit_date, 1, 4) AS SIGNED) = ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, month);
            pstmt.setInt(2, year);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public String getTopCategoryToday() {
        String sql = "SELECT visitor_category, COUNT(*) AS cnt FROM visits " +
                     "WHERE visit_date = " + DatabaseHelper.todaySql() + " GROUP BY visitor_category ORDER BY cnt DESC LIMIT 1";
        try (Connection conn = DatabaseHelper.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getString("visitor_category") + " (" + rs.getInt("cnt") + ")";
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "-";
    }

    /**
     * Returns visit counts per category for a given month and year,
     * pre-populated with all 5 standard categories in consistent order.
     */
    public Map<String, Integer> getMonthlyCategoryBreakdown(int month, int year) {
        return getCategoryBreakdown(ReportPeriod.forMonth(month, year));
    }

    /**
     * Returns visit counts per category for the given report period (All, Day, Month, or Year),
     * pre-populated with all 5 standard categories in consistent order.
     */
    public Map<String, Integer> getCategoryBreakdown(ReportPeriod period) {
        ReportPeriod effective = period != null ? period : ReportPeriod.all();
        Map<String, Integer> breakdown = new LinkedHashMap<>();
        for (String cat : User.VISITOR_CATEGORIES) {
            breakdown.put(cat, 0);
        }

        StringBuilder sql = new StringBuilder("SELECT visitor_category, COUNT(*) AS cnt FROM visits ");
        switch (effective.getType()) {
            case DAY -> sql.append("WHERE visit_date = ? ");
            case MONTH -> sql.append("WHERE CAST(SUBSTR(visit_date, 6, 2) AS SIGNED) = ? AND CAST(SUBSTR(visit_date, 1, 4) AS SIGNED) = ? ");
            case YEAR -> sql.append("WHERE CAST(SUBSTR(visit_date, 1, 4) AS SIGNED) = ? ");
            case ALL -> { /* no date filter */ }
        }
        sql.append("GROUP BY visitor_category ORDER BY cnt DESC");

        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
            switch (effective.getType()) {
                case DAY -> pstmt.setString(1, effective.getDate().toString());
                case MONTH -> {
                    pstmt.setInt(1, effective.getMonth());
                    pstmt.setInt(2, effective.getYear());
                }
                case YEAR -> pstmt.setInt(1, effective.getYear());
                case ALL -> { /* no parameters */ }
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String cat = rs.getString("visitor_category");
                    int cnt = rs.getInt("cnt");
                    breakdown.put(cat, cnt);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return breakdown;
    }

    private void appendFilters(StringBuilder sql, List<Object> params, String query, String dateFilter) {
        if (query != null && !query.trim().isEmpty()) {
            String q = "%" + query.trim() + "%";
            sql.append("AND (u.full_name LIKE ? OR v.member_code LIKE ? OR v.visitor_category LIKE ?) ");
            params.add(q);
            params.add(q);
            params.add(q);
        }
        if ("Today".equals(dateFilter)) {
            sql.append("AND v.visit_date = " + DatabaseHelper.todaySql() + " ");
        } else if ("ThisMonth".equals(dateFilter)) {
            sql.append("AND SUBSTR(v.visit_date, 1, 7) = SUBSTR(" + DatabaseHelper.todaySql() + ", 1, 7) ");
        }
    }

    private void bindParams(PreparedStatement pstmt, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object p = params.get(i);
            if (p instanceof Integer) {
                pstmt.setInt(i + 1, (Integer) p);
            } else {
                pstmt.setString(i + 1, String.valueOf(p));
            }
        }
    }

    private Visit mapResultSetToVisit(ResultSet rs) throws SQLException {
        Visit v = new Visit();
        v.setVisitId(rs.getInt("visit_id"));
        v.setUserId(rs.getInt("user_id"));
        v.setMemberCode(rs.getString("member_code"));
        v.setVisitorName(rs.getString("full_name"));
        v.setVisitorCategory(rs.getString("visitor_category"));
        v.setVisitDate(rs.getString("visit_date"));
        v.setCheckInTime(rs.getString("check_in_time"));
        v.setCreatedAt(rs.getString("created_at"));
        return v;
    }
}
