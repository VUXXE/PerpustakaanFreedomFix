package com.kelompok1.service;

import com.kelompok1.config.DatabaseHelper;
import com.kelompok1.model.DailyStats;
import com.kelompok1.model.Transaction;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TransactionService {

    public static class IssueResult {
        public final boolean success;
        public final int transactionId;
        public final String message;

        private IssueResult(boolean success, int transactionId, String message) {
            this.success = success;
            this.transactionId = transactionId;
            this.message = message;
        }

        public static IssueResult ok(int txId) {
            return new IssueResult(true, txId, "Buku berhasil dipinjamkan.");
        }

        public static IssueResult fail(String message) {
            return new IssueResult(false, -1, message);
        }
    }

    public static class ReturnResult {
        public final boolean success;
        public final double fineAmount;
        public final String message;

        private ReturnResult(boolean success, double fineAmount, String message) {
            this.success = success;
            this.fineAmount = fineAmount;
            this.message = message;
        }

        public static ReturnResult ok(double fineAmount) {
            return new ReturnResult(true, fineAmount, "Buku berhasil dikembalikan.");
        }

        public static ReturnResult fail(String message) {
            return new ReturnResult(false, 0.0, message);
        }
    }

    public static class RenewResult {
        public final boolean success;
        public final String newDueDate;
        public final String message;

        private RenewResult(boolean success, String newDueDate, String message) {
            this.success = success;
            this.newDueDate = newDueDate;
            this.message = message;
        }

        public static RenewResult ok(String newDueDate) {
            return new RenewResult(true, newDueDate, "Masa peminjaman berhasil diperpanjang hingga " + newDueDate + ".");
        }

        public static RenewResult fail(String message) {
            return new RenewResult(false, null, message);
        }
    }

    /**
     * Backward-compatible wrapper returning the new transaction_id, or -1 on failure.
     */
    public int issueBook(int userId, int bookId, int daysToBorrow) {
        IssueResult res = issueBookChecked(userId, bookId, daysToBorrow);
        return res.success ? res.transactionId : -1;
    }

    /**
     * Enforces all library circulation rules inside a single atomic DB transaction:
     * 1) Member exists and is Active
     * 2) Active loans < max_borrow_limit
     * 3) No unpaid fines if block_borrow_with_unpaid_fines is enabled
     * 4) Member does not already hold an active copy of the same book
     * 5) Book has available copies > 0
     */
    public IssueResult issueBookChecked(int userId, int bookId, int daysToBorrow) {
        if (daysToBorrow <= 0) {
            return IssueResult.fail("Durasi peminjaman harus minimal 1 hari.");
        }

        String checkUser = "SELECT status FROM users WHERE user_id = ?";
        String checkLoans = "SELECT COUNT(*) FROM transactions WHERE user_id = ? AND status = 'Issued'";
        String checkDuplicate = "SELECT COUNT(*) FROM transactions WHERE user_id = ? AND book_id = ? AND status = 'Issued'";
        String checkUnpaidFines = "SELECT COALESCE(SUM(f.amount), 0) FROM fines f JOIN transactions t ON f.transaction_id = t.transaction_id WHERE t.user_id = ? AND f.status = 'Unpaid'";
        String getSetting = "SELECT value FROM settings WHERE `key` = ?";
        String updateBook = "UPDATE books SET available_copies = available_copies - 1 WHERE book_id = ? AND available_copies > 0";
        String insertTx = "INSERT INTO transactions (book_id, user_id, issue_date, due_date, status) VALUES (?, ?, ?, ?, 'Issued')";

        try (Connection conn = DatabaseHelper.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1. Validate user status
                try (PreparedStatement ps = conn.prepareStatement(checkUser)) {
                    ps.setInt(1, userId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return IssueResult.fail("Anggota tidak ditemukan.");
                        }
                        if (!"Active".equalsIgnoreCase(rs.getString("status"))) {
                            conn.rollback();
                            return IssueResult.fail("Akun anggota sedang ditangguhkan dan tidak dapat meminjam buku.");
                        }
                    }
                }

                // 2. Validate borrow limit
                int maxLimit = 3;
                try (PreparedStatement ps = conn.prepareStatement(getSetting)) {
                    ps.setString(1, "max_borrow_limit");
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            maxLimit = Integer.parseInt(rs.getString("value"));
                        }
                    }
                } catch (NumberFormatException ignored) {}

                try (PreparedStatement ps = conn.prepareStatement(checkLoans)) {
                    ps.setInt(1, userId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getInt(1) >= maxLimit) {
                            conn.rollback();
                            return IssueResult.fail("Batas maksimal peminjaman tercapai (" + rs.getInt(1) + "/" + maxLimit + " buku).");
                        }
                    }
                }

                // 3. Validate unpaid fines block rule
                boolean blockWithFines = true;
                try (PreparedStatement ps = conn.prepareStatement(getSetting)) {
                    ps.setString(1, "block_borrow_with_unpaid_fines");
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            blockWithFines = Boolean.parseBoolean(rs.getString("value"));
                        }
                    }
                }

                if (blockWithFines) {
                    try (PreparedStatement ps = conn.prepareStatement(checkUnpaidFines)) {
                        ps.setInt(1, userId);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next() && rs.getDouble(1) > 0) {
                                double unpaid = rs.getDouble(1);
                                conn.rollback();
                                return IssueResult.fail("Anggota memiliki denda belum lunas sebesar Rp " + String.format("%,.0f", unpaid) + ". Lunasi terlebih dahulu.");
                            }
                        }
                    }
                }

                // 4. Prevent borrowing two copies of the exact same book simultaneously
                try (PreparedStatement ps = conn.prepareStatement(checkDuplicate)) {
                    ps.setInt(1, userId);
                    ps.setInt(2, bookId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            conn.rollback();
                            return IssueResult.fail("Anggota sedang meminjam buku yang sama. Kembalikan terlebih dahulu sebelum meminjam lagi.");
                        }
                    }
                }

                // 5. Decrement available copies atomically
                try (PreparedStatement bkStmt = conn.prepareStatement(updateBook)) {
                    bkStmt.setInt(1, bookId);
                    int affectedRows = bkStmt.executeUpdate();
                    if (affectedRows == 0) {
                        conn.rollback();
                        return IssueResult.fail("Stok buku sedang kosong atau buku tidak ditemukan.");
                    }
                }

                // 6. Insert transaction
                LocalDate today = LocalDate.now();
                LocalDate dueDate = today.plusDays(daysToBorrow);
                DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE;

                int txId = -1;
                try (PreparedStatement txStmt = conn.prepareStatement(insertTx, Statement.RETURN_GENERATED_KEYS)) {
                    txStmt.setInt(1, bookId);
                    txStmt.setInt(2, userId);
                    txStmt.setString(3, today.format(formatter));
                    txStmt.setString(4, dueDate.format(formatter));
                    txStmt.executeUpdate();

                    try (ResultSet generatedKeys = txStmt.getGeneratedKeys()) {
                        if (generatedKeys.next()) {
                            txId = generatedKeys.getInt(1);
                        }
                    }
                }

                conn.commit();
                return txId > 0 ? IssueResult.ok(txId) : IssueResult.fail("Gagal mencatat transaksi baru.");
            } catch (SQLException ex) {
                conn.rollback();
                ex.printStackTrace();
                return IssueResult.fail("Kesalahan database: " + ex.getMessage());
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return IssueResult.fail("Gagal terhubung ke database: " + e.getMessage());
        }
    }

    /**
     * Backward-compatible returnBook method.
     */
    public boolean returnBook(int transactionId, int bookId) {
        return returnBookChecked(transactionId, bookId).success;
    }

    /**
     * Atomically returns an active ('Issued') loan, restores stock (capped at total_copies),
     * and freezes any overdue fine at today's return date.
     */
    public ReturnResult returnBookChecked(int transactionId, int bookId) {
        String selectTx = "SELECT due_date, status, book_id FROM transactions WHERE transaction_id = ? FOR UPDATE";
        String updateTx = "UPDATE transactions SET return_date = ?, status = 'Returned' WHERE transaction_id = ? AND status = 'Issued'";
        String updateBook = "UPDATE books SET available_copies = LEAST(total_copies, available_copies + 1) WHERE book_id = ?";
        String getRate = "SELECT value FROM settings WHERE `key` = 'fine_rate'";
        String upsertFine = "INSERT INTO fines (transaction_id, amount, status, fine_type) VALUES (?, ?, 'Unpaid', 'Overdue') " +
                            "ON DUPLICATE KEY UPDATE amount = VALUES(amount), updated_at = CURRENT_TIMESTAMP";

        try (Connection conn = DatabaseHelper.getConnection()) {
            conn.setAutoCommit(false);
            try {
                LocalDate dueDate;
                int actualBookId = bookId;
                try (PreparedStatement ps = conn.prepareStatement(selectTx)) {
                    ps.setInt(1, transactionId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return ReturnResult.fail("Transaksi tidak ditemukan.");
                        }
                        if (!"Issued".equalsIgnoreCase(rs.getString("status"))) {
                            conn.rollback();
                            return ReturnResult.fail("Transaksi ini sudah tidak berstatus Dipinjam.");
                        }
                        String dueStr = rs.getString("due_date");
                        dueDate = LocalDate.parse(dueStr.substring(0, Math.min(10, dueStr.length())));
                        actualBookId = rs.getInt("book_id");
                    }
                }

                LocalDate today = LocalDate.now();
                double fineRate = 5000.0;
                try (PreparedStatement ps = conn.prepareStatement(getRate);
                     ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        fineRate = Double.parseDouble(rs.getString("value"));
                    }
                } catch (NumberFormatException ignored) {}

                double fineAmount = FineService.calculateOverdueFine(dueDate, today, fineRate);

                try (PreparedStatement txStmt = conn.prepareStatement(updateTx)) {
                    txStmt.setString(1, today.format(DateTimeFormatter.ISO_LOCAL_DATE));
                    txStmt.setInt(2, transactionId);
                    int updated = txStmt.executeUpdate();
                    if (updated == 0) {
                        conn.rollback();
                        return ReturnResult.fail("Transaksi sudah dikembalikan sebelumnya.");
                    }
                }

                try (PreparedStatement bkStmt = conn.prepareStatement(updateBook)) {
                    bkStmt.setInt(1, actualBookId);
                    bkStmt.executeUpdate();
                }

                if (fineAmount > 0) {
                    try (PreparedStatement fnStmt = conn.prepareStatement(upsertFine)) {
                        fnStmt.setInt(1, transactionId);
                        fnStmt.setDouble(2, fineAmount);
                        fnStmt.executeUpdate();
                    }
                }

                conn.commit();
                return ReturnResult.ok(fineAmount);
            } catch (Exception ex) {
                conn.rollback();
                ex.printStackTrace();
                return ReturnResult.fail("Gagal memproses pengembalian: " + ex.getMessage());
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return ReturnResult.fail("Gagal terhubung ke database: " + e.getMessage());
        }
    }

    /**
     * Extends due_date of an active, non-overdue transaction by extraDays.
     */
    public RenewResult renewBook(int transactionId, int extraDays) {
        if (extraDays <= 0) {
            return RenewResult.fail("Jumlah hari perpanjangan harus lebih dari 0.");
        }

        String selectTx = "SELECT due_date, status FROM transactions WHERE transaction_id = ? FOR UPDATE";
        String updateTx = "UPDATE transactions SET due_date = ? WHERE transaction_id = ? AND status = 'Issued'";

        try (Connection conn = DatabaseHelper.getConnection()) {
            conn.setAutoCommit(false);
            try {
                LocalDate currentDueDate;
                try (PreparedStatement ps = conn.prepareStatement(selectTx)) {
                    ps.setInt(1, transactionId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return RenewResult.fail("Transaksi tidak ditemukan.");
                        }
                        if (!"Issued".equalsIgnoreCase(rs.getString("status"))) {
                            conn.rollback();
                            return RenewResult.fail("Hanya transaksi berstatus Dipinjam yang dapat diperpanjang.");
                        }
                        String dueStr = rs.getString("due_date");
                        currentDueDate = LocalDate.parse(dueStr.substring(0, Math.min(10, dueStr.length())));
                    }
                }

                if (currentDueDate.isBefore(LocalDate.now())) {
                    conn.rollback();
                    return RenewResult.fail("Buku yang sudah melewati tenggat waktu tidak dapat diperpanjang.");
                }

                LocalDate newDue = currentDueDate.plusDays(extraDays);
                String newDueStr = newDue.format(DateTimeFormatter.ISO_LOCAL_DATE);

                try (PreparedStatement ps = conn.prepareStatement(updateTx)) {
                    ps.setString(1, newDueStr);
                    ps.setInt(2, transactionId);
                    ps.executeUpdate();
                }

                conn.commit();
                return RenewResult.ok(newDueStr);
            } catch (Exception ex) {
                conn.rollback();
                ex.printStackTrace();
                return RenewResult.fail("Gagal memperpanjang peminjaman: " + ex.getMessage());
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return RenewResult.fail("Gagal terhubung ke database: " + e.getMessage());
        }
    }

    public List<Transaction> getTransactionsByUser(int userId, int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        List<Transaction> list = new ArrayList<>();
        String sql = "SELECT t.*, b.title as bookTitle, u.full_name as memberName, u.member_code as memberCode " +
                     "FROM transactions t " +
                     "JOIN books b ON t.book_id = b.book_id " +
                     "JOIN users u ON t.user_id = u.user_id " +
                     "WHERE t.user_id = ? ORDER BY t.transaction_id DESC LIMIT ? OFFSET ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, pageSize);
            pstmt.setInt(3, offset);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSet(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public int getTransactionsByUserCount(int userId) {
        String sql = "SELECT COUNT(*) FROM transactions WHERE user_id = ?";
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

    public List<Transaction> getAllTransactions(int page, int pageSize) {
        return getTransactions(null, "All", page, pageSize);
    }

    public List<Transaction> searchTransactions(String query, int page, int pageSize) {
        return getTransactions(query, "All", page, pageSize);
    }

    public List<Transaction> getTransactions(String query, String statusFilter, int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        List<Transaction> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT t.*, b.title as bookTitle, u.full_name as memberName, u.member_code as memberCode " +
            "FROM transactions t " +
            "JOIN books b ON t.book_id = b.book_id " +
            "JOIN users u ON t.user_id = u.user_id WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, query, statusFilter);
        sql.append(" ORDER BY t.transaction_id DESC LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add(offset);

        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
            bindParams(pstmt, params);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSet(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public int getTransactionsCount(String query, String statusFilter) {
        StringBuilder sql = new StringBuilder(
            "SELECT COUNT(*) FROM transactions t " +
            "JOIN books b ON t.book_id = b.book_id " +
            "JOIN users u ON t.user_id = u.user_id WHERE 1=1"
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
            if ("Overdue".equalsIgnoreCase(statusFilter)) {
                sql.append(" AND t.status = 'Issued' AND CAST(t.due_date AS DATE) < CURDATE()");
            } else {
                sql.append(" AND t.status = ?");
                params.add(statusFilter);
            }
        }
        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND (b.title LIKE ? OR b.isbn LIKE ? OR u.full_name LIKE ? OR u.member_code LIKE ? OR t.status LIKE ?)");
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

    public int getCountByStatus(String status) {
        String sql = "SELECT COUNT(*) FROM transactions WHERE status = ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, status);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    public int getOverdueCount() {
        String sql = "SELECT COUNT(*) FROM transactions WHERE status = 'Issued' AND CAST(due_date AS DATE) < CURDATE()";
        try (Connection conn = DatabaseHelper.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    public int getLostCount() {
        return getCountByStatus("Lost");
    }

    /**
     * Returns the MOST RECENT 7 active dates (ordered chronologically ASC for charting),
     * counting total checkouts issued on that date vs returned transactions.
     */
    public List<DailyStats> getCheckoutStats() {
        List<DailyStats> stats = new ArrayList<>();
        String sql =
            "SELECT date, borrowed, returned FROM (" +
            "  SELECT DATE_FORMAT(CAST(issue_date AS DATE), '%Y-%m-%d') AS date, " +
            "         COUNT(*) AS borrowed, " +
            "         SUM(CASE WHEN status = 'Returned' THEN 1 ELSE 0 END) AS returned " +
            "  FROM transactions " +
            "  GROUP BY DATE_FORMAT(CAST(issue_date AS DATE), '%Y-%m-%d') " +
            "  ORDER BY date DESC LIMIT 7" +
            ") AS recent_days " +
            "ORDER BY date ASC";
        try (Connection conn = DatabaseHelper.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String dateStr = rs.getString(1);
                if (dateStr == null || dateStr.trim().isEmpty()) {
                    dateStr = "Unknown";
                }
                stats.add(new DailyStats(dateStr, rs.getInt(2), rs.getInt(3)));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return stats;
    }

    public List<Transaction> getRecentCheckouts(int limit) {
        List<Transaction> list = new ArrayList<>();
        String sql = "SELECT t.*, b.title as bookTitle, u.full_name as memberName, u.member_code as memberCode " +
                     "FROM transactions t " +
                     "JOIN books b ON t.book_id = b.book_id " +
                     "JOIN users u ON t.user_id = u.user_id " +
                     "ORDER BY t.issue_date DESC, t.transaction_id DESC LIMIT ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, limit);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSet(rs));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public List<Map<String, Object>> getOverdueHistory(int limit) {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT u.user_id, u.member_code, b.title, b.isbn, t.due_date, COALESCE(f.amount, 0) as fineAmount " +
                     "FROM transactions t " +
                     "JOIN books b ON t.book_id = b.book_id " +
                     "JOIN users u ON t.user_id = u.user_id " +
                     "LEFT JOIN fines f ON t.transaction_id = f.transaction_id " +
                     "WHERE t.status = 'Issued' AND CAST(t.due_date AS DATE) < CURDATE() " +
                     "ORDER BY t.due_date ASC LIMIT ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, limit);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("memberId", rs.getString("member_code"));
                    map.put("title", rs.getString("title"));
                    map.put("isbn", rs.getString("isbn") != null ? rs.getString("isbn") : "-");
                    map.put("dueDate", rs.getString("due_date"));
                    map.put("fine", String.format("Rp %,.0f", rs.getDouble("fineAmount")));
                    list.add(map);
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public int getActiveLoansCount(int userId) {
        String sql = "SELECT COUNT(*) FROM transactions WHERE user_id = ? AND status = 'Issued'";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    /**
     * Marks an active ('Issued') transaction as Lost, decrements total_copies,
     * and upserts a 'Lost' replacement fine safely even if an overdue fine already exists.
     */
    public boolean markBookAsLost(int transactionId, int bookId, double fineAmount) {
        if (fineAmount < 0) {
            return false;
        }
        String updateTx = "UPDATE transactions SET status = 'Lost' WHERE transaction_id = ? AND status = 'Issued'";
        String updateBook = "UPDATE books SET total_copies = GREATEST(0, total_copies - 1), " +
                            "available_copies = LEAST(available_copies, GREATEST(0, total_copies - 1)) WHERE book_id = ?";
        String upsertFine = "INSERT INTO fines (transaction_id, amount, status, fine_type) VALUES (?, ?, 'Unpaid', 'Lost') " +
                            "ON DUPLICATE KEY UPDATE amount = VALUES(amount), status = 'Unpaid', fine_type = 'Lost', updated_at = CURRENT_TIMESTAMP";

        try (Connection conn = DatabaseHelper.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement txStmt = conn.prepareStatement(updateTx);
                 PreparedStatement bkStmt = conn.prepareStatement(updateBook);
                 PreparedStatement fnStmt = conn.prepareStatement(upsertFine)) {

                txStmt.setInt(1, transactionId);
                int affected = txStmt.executeUpdate();
                if (affected == 0) {
                    conn.rollback();
                    return false;
                }

                bkStmt.setInt(1, bookId);
                bkStmt.executeUpdate();

                fnStmt.setInt(1, transactionId);
                fnStmt.setDouble(2, fineAmount);
                fnStmt.executeUpdate();

                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                ex.printStackTrace();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private Transaction mapResultSet(ResultSet rs) throws SQLException {
        Transaction tx = new Transaction();
        tx.setTransactionId(rs.getInt("transaction_id"));
        tx.setBookId(rs.getInt("book_id"));
        tx.setUserId(rs.getInt("user_id"));
        tx.setIssueDate(rs.getString("issue_date"));
        tx.setDueDate(rs.getString("due_date"));
        tx.setReturnDate(rs.getString("return_date"));
        tx.setStatus(rs.getString("status"));
        tx.setBookTitle(rs.getString("bookTitle"));
        tx.setMemberName(rs.getString("memberName"));
        tx.setMemberCode(rs.getString("memberCode"));
        return tx;
    }
}
