package com.kelompok1.service;

import com.kelompok1.config.DatabaseHelper;
import com.kelompok1.model.Fine;
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class FineService {

    /**
     * Pure calculation helper for overdue fines.
     * Returns 0.0 when referenceDate is on or before dueDate, or if dailyRate <= 0.
     */
    public static double calculateOverdueFine(LocalDate dueDate, LocalDate referenceDate, double dailyRate) {
        if (dueDate == null || referenceDate == null || dailyRate <= 0) {
            return 0.0;
        }
        long overdueDays = ChronoUnit.DAYS.between(dueDate, referenceDate);
        return overdueDays > 0 ? overdueDays * dailyRate : 0.0;
    }

    public List<Fine> getFinesByUser(int userId, int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        List<Fine> fines = new ArrayList<>();
        String sql = "SELECT f.*, u.full_name as memberName, u.member_code as memberCode, b.title as bookTitle " +
                     "FROM fines f " +
                     "JOIN transactions t ON f.transaction_id = t.transaction_id " +
                     "JOIN users u ON t.user_id = u.user_id " +
                     "JOIN books b ON t.book_id = b.book_id " +
                     "WHERE t.user_id = ? ORDER BY f.fine_id DESC LIMIT ? OFFSET ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, pageSize);
            pstmt.setInt(3, offset);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    fines.add(mapResultSet(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return fines;
    }

    public int getFinesByUserCount(int userId) {
        String sql = "SELECT COUNT(*) FROM fines f JOIN transactions t ON f.transaction_id = t.transaction_id WHERE t.user_id = ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public List<Fine> getAllFines(int page, int pageSize) {
        return getFines(null, "All", page, pageSize);
    }

    public List<Fine> searchFines(String query, int page, int pageSize) {
        return getFines(query, "All", page, pageSize);
    }

    public List<Fine> getFines(String query, String statusFilter, int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        List<Fine> fines = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT f.*, u.full_name as memberName, u.member_code as memberCode, b.title as bookTitle " +
            "FROM fines f " +
            "JOIN transactions t ON f.transaction_id = t.transaction_id " +
            "JOIN users u ON t.user_id = u.user_id " +
            "JOIN books b ON t.book_id = b.book_id WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, query, statusFilter);
        sql.append(" ORDER BY f.fine_id DESC LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add(offset);

        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
            bindParams(pstmt, params);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    fines.add(mapResultSet(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return fines;
    }

    public int getFinesCount(String query, String statusFilter) {
        StringBuilder sql = new StringBuilder(
            "SELECT COUNT(*) FROM fines f " +
            "JOIN transactions t ON f.transaction_id = t.transaction_id " +
            "JOIN users u ON t.user_id = u.user_id " +
            "JOIN books b ON t.book_id = b.book_id WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, query, statusFilter);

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

    private void appendFilters(StringBuilder sql, List<Object> params, String query, String statusFilter) {
        if (statusFilter != null && !statusFilter.isBlank() && !"All".equalsIgnoreCase(statusFilter)) {
            sql.append(" AND f.status = ?");
            params.add(statusFilter);
        }
        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND (u.full_name LIKE ? OR u.member_code LIKE ? OR b.title LIKE ? OR f.status LIKE ? OR f.fine_type LIKE ?)");
            String q = "%" + query.trim() + "%";
            params.add(q);
            params.add(q);
            params.add(q);
            params.add(q);
            params.add(q);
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

    public boolean payFine(int fineId) {
        String sql = "UPDATE fines SET status = 'Paid', updated_at = CURRENT_TIMESTAMP WHERE fine_id = ? AND status = 'Unpaid'";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, fineId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Assesses overdue fines ONLY for active ('Issued') overdue loans.
     * Never overwrites 'Lost' replacement fines and never inflates already-returned loans.
     */
    public void assessFines() {
        String insertSql =
            "INSERT IGNORE INTO fines (transaction_id, amount, status, fine_type) " +
            "SELECT transaction_id, " +
            "       DATEDIFF(CURDATE(), CAST(due_date AS DATE)) * " +
            "       COALESCE((SELECT CAST(value AS DECIMAL(10,2)) FROM settings WHERE `key` = 'fine_rate'), 5000.0), " +
            "       'Unpaid', 'Overdue' " +
            "FROM transactions " +
            "WHERE status = 'Issued' AND CURDATE() > CAST(due_date AS DATE)";

        String updateSql =
            "UPDATE fines f " +
            "JOIN transactions t ON f.transaction_id = t.transaction_id " +
            "SET f.amount = DATEDIFF(CURDATE(), CAST(t.due_date AS DATE)) * " +
            "               COALESCE((SELECT CAST(value AS DECIMAL(10,2)) FROM settings WHERE `key` = 'fine_rate'), 5000.0), " +
            "    f.updated_at = CURRENT_TIMESTAMP " +
            "WHERE f.status = 'Unpaid' " +
            "  AND f.fine_type = 'Overdue' " +
            "  AND t.status = 'Issued' " +
            "  AND CURDATE() > CAST(t.due_date AS DATE)";

        try (Connection conn = DatabaseHelper.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(insertSql);
            stmt.executeUpdate(updateSql);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public double getTotalPendingFees() {
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM fines WHERE status = 'Unpaid'";
        try (Connection conn = DatabaseHelper.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return 0.0;
    }

    public double getTotalPendingFeesByUser(int userId) {
        String sql = "SELECT COALESCE(SUM(f.amount), 0) FROM fines f " +
                     "JOIN transactions t ON f.transaction_id = t.transaction_id " +
                     "WHERE f.status = 'Unpaid' AND t.user_id = ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getDouble(1);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0.0;
    }

    private Fine mapResultSet(ResultSet rs) throws SQLException {
        Fine fine = new Fine();
        fine.setFineId(rs.getInt("fine_id"));
        fine.setTransactionId(rs.getInt("transaction_id"));
        fine.setAmount(rs.getDouble("amount"));
        fine.setStatus(rs.getString("status"));
        try {
            fine.setFineType(rs.getString("fine_type"));
        } catch (SQLException ignored) {
            fine.setFineType("Overdue");
        }
        fine.setUpdatedAt(rs.getString("updated_at"));
        fine.setMemberName(rs.getString("memberName"));
        fine.setMemberCode(rs.getString("memberCode"));
        fine.setBookTitle(rs.getString("bookTitle"));
        return fine;
    }
}
