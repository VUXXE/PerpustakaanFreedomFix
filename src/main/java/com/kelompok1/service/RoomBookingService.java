package com.kelompok1.service;

import com.kelompok1.config.DatabaseHelper;
import com.kelompok1.model.RoomBooking;
import com.kelompok1.model.User;

import java.sql.*;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for reserving and managing the 8-person library discussion room.
 * Supports instant self-service booking for active members as well as walk-in bookings by staff.
 */
public class RoomBookingService {

    public static final LocalTime OPEN_TIME = LocalTime.of(8, 0);
    public static final LocalTime CLOSE_TIME = LocalTime.of(18, 0);
    public static final int MAX_DURATION_HOURS = 3;
    public static final int MAX_ADVANCE_DAYS = 7;
    public static final int MAX_ACTIVE_BOOKINGS_PER_MEMBER = 2;

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final VisitService visitService = new VisitService();

    public static class BookingResult {
        public final boolean success;
        public final String message;
        public final RoomBooking booking;

        public BookingResult(boolean success, String message, RoomBooking booking) {
            this.success = success;
            this.message = message;
            this.booking = booking;
        }
    }

    public static class RoomStatusSnapshot {
        public final boolean occupiedNow;
        public final String statusText;
        public final String detailText;

        public RoomStatusSnapshot(boolean occupiedNow, String statusText, String detailText) {
            this.occupiedNow = occupiedNow;
            this.statusText = statusText;
            this.detailText = detailText;
        }
    }

    public static boolean isValidParticipantCount(int count) {
        return count >= 1 && count <= RoomBooking.MAX_CAPACITY;
    }

    public static boolean isValidTimeRange(LocalTime startTime, LocalTime endTime) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            return false;
        }
        if (startTime.isBefore(OPEN_TIME) || endTime.isAfter(CLOSE_TIME)) {
            return false;
        }
        long minutes = Duration.between(startTime, endTime).toMinutes();
        return minutes > 0 && minutes <= MAX_DURATION_HOURS * 60L;
    }

    public static String validateDateAndTime(LocalDate bookingDate, LocalTime startTime, LocalTime endTime,
                                             LocalDate today, LocalTime now) {
        if (bookingDate == null) {
            return "Tanggal pemesanan tidak valid.";
        }
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            return "Jam selesai harus lebih besar dari jam mulai.";
        }
        if (startTime.isBefore(OPEN_TIME) || endTime.isAfter(CLOSE_TIME)) {
            return "Jam layanan Ruang Diskusi adalah " + OPEN_TIME.format(TIME_FMT)
                    + " hingga " + CLOSE_TIME.format(TIME_FMT) + ".";
        }
        long minutes = Duration.between(startTime, endTime).toMinutes();
        if (minutes > MAX_DURATION_HOURS * 60L) {
            return "Durasi maksimal reservasi adalah " + MAX_DURATION_HOURS + " jam per sesi.";
        }
        if (bookingDate.isBefore(today)) {
            return "Tanggal pemesanan tidak boleh di masa lalu.";
        }
        if (bookingDate.isAfter(today.plusDays(MAX_ADVANCE_DAYS))) {
            return "Reservasi hanya dapat dilakukan hingga " + MAX_ADVANCE_DAYS + " hari ke depan.";
        }
        if (bookingDate.equals(today) && now != null) {
            LocalTime firstSlotEnd = startTime.plusHours(1);
            if (!firstSlotEnd.isAfter(now) || !endTime.isAfter(now)) {
                return "Slot waktu yang dipilih sudah terlewat.";
            }
        }
        return null;
    }

    /**
     * Finds an active booking covering the 1-hour slot [slotStart, slotStart + 1h), if any.
     */
    public static RoomBooking findBlockingBooking(LocalTime slotStart, List<RoomBooking> activeDayBookings) {
        if (slotStart == null || activeDayBookings == null) return null;
        LocalTime slotEnd = slotStart.plusHours(1);
        for (RoomBooking b : activeDayBookings) {
            if (b == null) continue;
            if (!"Booked".equalsIgnoreCase(b.getStatus()) && !"In Use".equalsIgnoreCase(b.getStatus())) {
                continue;
            }
            try {
                LocalTime bs = LocalTime.parse(b.getStartTime());
                LocalTime be = LocalTime.parse(b.getEndTime());
                if (bs.isBefore(slotEnd) && be.isAfter(slotStart)) {
                    return b;
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    /**
     * Creates a booking from member code/ID input (primarily used by Admin desk for walk-in bookings).
     */
    public BookingResult createBooking(
            String memberInput,
            LocalDate bookingDate,
            LocalTime startTime,
            LocalTime endTime,
            int participantCount,
            String purpose
    ) {
        if (memberInput == null || memberInput.trim().isEmpty()) {
            return new BookingResult(false, "Masukkan atau scan Kode/ID Anggota pemesan.", null);
        }

        String dateTimeError = validateDateAndTime(bookingDate, startTime, endTime, LocalDate.now(), LocalTime.now());
        if (dateTimeError != null) {
            return new BookingResult(false, dateTimeError, null);
        }

        if (!isValidParticipantCount(participantCount)) {
            return new BookingResult(false,
                    "Kapasitas Ruang Diskusi adalah 1 hingga " + RoomBooking.MAX_CAPACITY + " orang.", null);
        }

        User member = visitService.resolveMember(memberInput.trim());
        if (member == null) {
            return new BookingResult(false,
                    "Anggota dengan kode/ID \"" + memberInput.trim() + "\" tidak ditemukan.", null);
        }

        return insertBookingForMember(member, bookingDate, startTime, endTime, participantCount, purpose, false, "Booked");
    }

    /**
     * Admin desk booking or internal room block: allows any duration within operating hours,
     * any future date, optional internal library block (without member code), and choosing
     * initial status ('Booked' or 'In Use').
     */
    public BookingResult createAdminBooking(
            String memberInput,
            boolean internalBlock,
            LocalDate bookingDate,
            LocalTime startTime,
            LocalTime endTime,
            int participantCount,
            String purpose,
            String initialStatus
    ) {
        if (bookingDate == null || bookingDate.isBefore(LocalDate.now())) {
            return new BookingResult(false, "Tanggal pemesanan tidak boleh di masa lalu.", null);
        }
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            return new BookingResult(false, "Jam selesai harus lebih besar dari jam mulai.", null);
        }
        if (startTime.isBefore(OPEN_TIME) || endTime.isAfter(CLOSE_TIME)) {
            return new BookingResult(false, "Jam layanan Ruang Diskusi adalah "
                    + OPEN_TIME.format(TIME_FMT) + " hingga " + CLOSE_TIME.format(TIME_FMT) + ".", null);
        }
        if (!isValidParticipantCount(participantCount)) {
            return new BookingResult(false,
                    "Kapasitas Ruang Diskusi adalah 1 hingga " + RoomBooking.MAX_CAPACITY + " orang.", null);
        }
        String status = "In Use".equalsIgnoreCase(initialStatus) ? "In Use" : "Booked";

        User targetUser;
        if (internalBlock) {
            targetUser = findAdminUser();
            if (targetUser == null) {
                return new BookingResult(false, "Akun Admin tidak ditemukan untuk blokir internal.", null);
            }
        } else {
            if (memberInput == null || memberInput.trim().isEmpty()) {
                return new BookingResult(false, "Masukkan atau scan Kode/ID Anggota pemesan.", null);
            }
            targetUser = visitService.resolveMember(memberInput.trim());
            if (targetUser == null) {
                return new BookingResult(false,
                        "Anggota dengan kode/ID \"" + memberInput.trim() + "\" tidak ditemukan.", null);
            }
        }

        String effectivePurpose = (purpose == null || purpose.isBlank())
                ? (internalBlock ? "Kegiatan Internal Perpustakaan" : "Rapat / Diskusi Kelompok")
                : purpose.trim();

        return insertBookingForMember(targetUser, bookingDate, startTime, endTime, participantCount, effectivePurpose, false, status);
    }

    public static String formatReservationCode(int bookingId) {
        return bookingId > 0 ? String.format("RSV-%04d", bookingId) : "-";
    }

    public static int parseReservationId(String input) {
        if (input == null) {
            return -1;
        }
        String trimmed = input.trim().toUpperCase();
        if (!trimmed.matches("^RSV-?\\d+$")) {
            return -1;
        }
        String digits = trimmed.startsWith("RSV-") ? trimmed.substring(4) : trimmed.substring(3);
        try {
            int id = Integer.parseInt(digits);
            return id > 0 ? id : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * Checks in a member's scheduled booking for today via reservation QR code (RSV-XXXX)
     * or member code/ID, transitioning Booked -> In Use.
     */
    public BookingResult checkInMemberToday(String memberInput) {
        if (memberInput == null || memberInput.trim().isEmpty()) {
            return new BookingResult(false, "Scan QR atau masukkan Kode Reservasi / Kode Anggota.", null);
        }
        String trimmed = memberInput.trim();
        int reservationId = parseReservationId(trimmed);
        if (reservationId > 0) {
            return checkInByReservationId(reservationId);
        }

        User member = visitService.resolveMember(trimmed);
        if (member == null) {
            return new BookingResult(false,
                    "Kode reservasi atau anggota \"" + trimmed + "\" tidak ditemukan.", null);
        }

        String findSql = "SELECT rb.*, u.full_name FROM room_bookings rb " +
                "JOIN users u ON rb.user_id = u.user_id " +
                "WHERE rb.user_id = ? AND rb.booking_date = " + DatabaseHelper.todaySql() + " AND rb.status = 'Booked' " +
                "ORDER BY rb.start_time ASC LIMIT 1";
        String updateSql = "UPDATE room_bookings SET status = 'In Use' WHERE booking_id = ? AND status = 'Booked'";

        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement findStmt = conn.prepareStatement(findSql)) {
            findStmt.setInt(1, member.getUserId());
            try (ResultSet rs = findStmt.executeQuery()) {
                if (!rs.next()) {
                    return new BookingResult(false,
                            "Tidak ada jadwal 'Terjadwal' hari ini untuk " + member.getFullName() + ".", null);
                }
                RoomBooking b = mapRow(rs);
                try (PreparedStatement updStmt = conn.prepareStatement(updateSql)) {
                    updStmt.setInt(1, b.getBookingId());
                    if (updStmt.executeUpdate() > 0) {
                        b.setStatus("In Use");
                        return new BookingResult(true,
                                "Check-in berhasil: " + b.getBookerName() + " (" + b.getStartTime() + "–" + b.getEndTime() + ") sekarang Sedang Dipakai.",
                                b);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return new BookingResult(false, "Kesalahan database: " + e.getMessage(), null);
        }
        return new BookingResult(false, "Gagal memproses check-in ruang diskusi.", null);
    }

    private BookingResult checkInByReservationId(int bookingId) {
        String code = formatReservationCode(bookingId);
        String findSql = "SELECT rb.*, u.full_name, (rb.booking_date = " + DatabaseHelper.todaySql() + ") AS is_today " +
                "FROM room_bookings rb " +
                "JOIN users u ON rb.user_id = u.user_id " +
                "WHERE rb.booking_id = ? LIMIT 1";
        String updateSql = "UPDATE room_bookings SET status = 'In Use' WHERE booking_id = ? AND status = 'Booked'";

        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement findStmt = conn.prepareStatement(findSql)) {
            findStmt.setInt(1, bookingId);
            try (ResultSet rs = findStmt.executeQuery()) {
                if (!rs.next()) {
                    return new BookingResult(false, "Reservasi " + code + " tidak ditemukan.", null);
                }
                RoomBooking b = mapRow(rs);
                boolean isToday = rs.getBoolean("is_today");
                if ("In Use".equalsIgnoreCase(b.getStatus())) {
                    return new BookingResult(false, "Reservasi " + code + " sudah berstatus Sedang Dipakai.", b);
                }
                if (!"Booked".equalsIgnoreCase(b.getStatus())) {
                    return new BookingResult(false,
                            "Reservasi " + code + " berstatus " + formatStatusIndo(b.getStatus()) + " dan tidak dapat check-in.", b);
                }
                if (!isToday) {
                    return new BookingResult(false,
                            "Reservasi " + code + " dijadwalkan untuk " + b.getBookingDate() + ", bukan hari ini.", b);
                }
                try (PreparedStatement updStmt = conn.prepareStatement(updateSql)) {
                    updStmt.setInt(1, bookingId);
                    if (updStmt.executeUpdate() > 0) {
                        b.setStatus("In Use");
                        return new BookingResult(true,
                                "Check-in berhasil (" + code + "): " + b.getBookerName() + " (" + b.getStartTime() + "–" + b.getEndTime() + ") sekarang Sedang Dipakai.",
                                b);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return new BookingResult(false, "Kesalahan database: " + e.getMessage(), null);
        }
        return new BookingResult(false, "Gagal memproses check-in reservasi " + code + ".", null);
    }

    private User findAdminUser() {
        String sql = "SELECT * FROM users WHERE role = 'Admin' ORDER BY user_id ASC LIMIT 1";
        try (Connection conn = DatabaseHelper.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                User u = new User();
                u.setUserId(rs.getInt("user_id"));
                u.setMemberCode(rs.getString("member_code"));
                u.setFullName(rs.getString("full_name"));
                u.setStatus(rs.getString("status"));
                return u;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Instant self-service booking for a logged-in member (enforces active booking quota).
     */
    public BookingResult createMemberBooking(
            User member,
            LocalDate bookingDate,
            LocalTime startTime,
            LocalTime endTime,
            int participantCount,
            String purpose
    ) {
        if (member == null || member.getUserId() <= 0) {
            return new BookingResult(false, "Sesi anggota tidak valid.", null);
        }

        String dateTimeError = validateDateAndTime(bookingDate, startTime, endTime, LocalDate.now(), LocalTime.now());
        if (dateTimeError != null) {
            return new BookingResult(false, dateTimeError, null);
        }

        if (!isValidParticipantCount(participantCount)) {
            return new BookingResult(false,
                    "Kapasitas Ruang Diskusi adalah 1 hingga " + RoomBooking.MAX_CAPACITY + " orang.", null);
        }

        return insertBookingForMember(member, bookingDate, startTime, endTime, participantCount, purpose, true, "Booked");
    }

    private BookingResult insertBookingForMember(
            User member,
            LocalDate bookingDate,
            LocalTime startTime,
            LocalTime endTime,
            int participantCount,
            String purpose,
            boolean enforceMemberQuota,
            String initialStatus
    ) {
        if (!"Active".equalsIgnoreCase(member.getStatus())) {
            return new BookingResult(false,
                    "Akun anggota " + member.getFullName() + " berstatus " + member.getStatus() + " (tidak aktif).", null);
        }

        String effectivePurpose = (purpose == null || purpose.isBlank())
                ? "Rapat / Diskusi Kelompok"
                : purpose.trim();

        String quotaSql = "SELECT COUNT(*) FROM room_bookings " +
                "WHERE user_id = ? AND booking_date >= " + DatabaseHelper.todaySql() + " AND status IN ('Booked', 'In Use')";

        String conflictSql = "SELECT COUNT(*) FROM room_bookings " +
                "WHERE booking_date = ? AND status IN ('Booked', 'In Use') " +
                "AND start_time < ? AND end_time > ?";

        String insertSql = "INSERT INTO room_bookings " +
                "(user_id, member_code, room_name, booking_date, start_time, end_time, participant_count, purpose, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseHelper.getConnection()) {
            if (enforceMemberQuota) {
                try (PreparedStatement quotaStmt = conn.prepareStatement(quotaSql)) {
                    quotaStmt.setInt(1, member.getUserId());
                    try (ResultSet rs = quotaStmt.executeQuery()) {
                        if (rs.next() && rs.getInt(1) >= MAX_ACTIVE_BOOKINGS_PER_MEMBER) {
                            return new BookingResult(false,
                                    "Anda sudah memiliki " + MAX_ACTIVE_BOOKINGS_PER_MEMBER +
                                    " reservasi aktif. Batalkan atau selesaikan terlebih dahulu sebelum memesan lagi.", null);
                        }
                    }
                }
            }

            try (PreparedStatement conflictStmt = conn.prepareStatement(conflictSql)) {
                conflictStmt.setString(1, bookingDate.toString());
                conflictStmt.setString(2, Time.valueOf(endTime).toString());
                conflictStmt.setString(3, Time.valueOf(startTime).toString());
                try (ResultSet rs = conflictStmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        return new BookingResult(false,
                                "Ruang Diskusi sudah dipesan pada rentang waktu tersebut.", null);
                    }
                }
            }

            try (PreparedStatement pstmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                pstmt.setInt(1, member.getUserId());
                pstmt.setString(2, member.getMemberCode());
                pstmt.setString(3, RoomBooking.DEFAULT_ROOM_NAME);
                pstmt.setString(4, bookingDate.toString());
                pstmt.setString(5, Time.valueOf(startTime).toString());
                pstmt.setString(6, Time.valueOf(endTime).toString());
                pstmt.setInt(7, participantCount);
                pstmt.setString(8, effectivePurpose);
                pstmt.setString(9, initialStatus);

                int affected = pstmt.executeUpdate();
                if (affected > 0) {
                    RoomBooking b = new RoomBooking();
                    try (ResultSet keys = pstmt.getGeneratedKeys()) {
                        if (keys.next()) {
                            b.setBookingId(keys.getInt(1));
                        }
                    }
                    b.setUserId(member.getUserId());
                    b.setMemberCode(member.getMemberCode());
                    b.setBookerName(member.getFullName());
                    b.setBookingDate(bookingDate.toString());
                    b.setStartTime(startTime.format(TIME_FMT));
                    b.setEndTime(endTime.format(TIME_FMT));
                    b.setParticipantCount(participantCount);
                    b.setPurpose(effectivePurpose);
                    b.setStatus(initialStatus);

                    String msg = String.format("Reservasi berhasil: %s (%d orang) pada %s %s–%s",
                            member.getFullName(), participantCount, b.getBookingDate(), b.getStartTime(), b.getEndTime());
                    return new BookingResult(true, msg, b);
                }
                return new BookingResult(false, "Gagal menyimpan reservasi ruang diskusi.", null);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return new BookingResult(false, "Kesalahan database: " + e.getMessage(), null);
        }
    }

    public List<RoomBooking> getActiveBookingsForDate(LocalDate date) {
        List<RoomBooking> list = new ArrayList<>();
        if (date == null) return list;

        String sql = "SELECT rb.*, u.full_name FROM room_bookings rb " +
                "JOIN users u ON rb.user_id = u.user_id " +
                "WHERE rb.booking_date = ? AND rb.status IN ('Booked', 'In Use') " +
                "ORDER BY rb.start_time ASC";

        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, date.toString());
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<RoomBooking> getBookingsByUser(int userId) {
        List<RoomBooking> list = new ArrayList<>();
        String sql = "SELECT rb.*, u.full_name FROM room_bookings rb " +
                "JOIN users u ON rb.user_id = u.user_id " +
                "WHERE rb.user_id = ? " +
                "ORDER BY CASE WHEN rb.status IN ('In Use', 'Booked') AND rb.booking_date >= " + DatabaseHelper.todaySql() + " THEN 0 ELSE 1 END, " +
                "rb.booking_date DESC, rb.start_time ASC, rb.booking_id DESC";

        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public BookingResult cancelMemberBooking(int bookingId, int userId) {
        if (bookingId <= 0 || userId <= 0) {
            return new BookingResult(false, "Data reservasi tidak valid.", null);
        }
        String sql = "UPDATE room_bookings SET status = 'Cancelled' " +
                "WHERE booking_id = ? AND user_id = ? AND status = 'Booked'";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, bookingId);
            pstmt.setInt(2, userId);
            if (pstmt.executeUpdate() > 0) {
                return new BookingResult(true, "Reservasi berhasil dibatalkan.", null);
            }
            return new BookingResult(false, "Reservasi tidak dapat dibatalkan (mungkin sudah dipakai atau selesai).", null);
        } catch (SQLException e) {
            e.printStackTrace();
            return new BookingResult(false, "Kesalahan database: " + e.getMessage(), null);
        }
    }

    public RoomStatusSnapshot getCurrentRoomStatus() {
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        List<RoomBooking> todayBookings = getActiveBookingsForDate(today);
        return computeRoomStatus(todayBookings, now);
    }

    public static RoomStatusSnapshot computeRoomStatus(List<RoomBooking> todayActiveBookings, LocalTime now) {
        if (now.isBefore(OPEN_TIME) || !now.isBefore(CLOSE_TIME)) {
            return new RoomStatusSnapshot(
                    false,
                    "Di Luar Jam Layanan",
                    "Jam layanan ruang diskusi " + OPEN_TIME.format(TIME_FMT) + "–" + CLOSE_TIME.format(TIME_FMT)
            );
        }
        RoomBooking currentBooking = null;
        RoomBooking nextBooking = null;
        for (RoomBooking b : todayActiveBookings) {
            if (b == null) continue;
            if (!"Booked".equalsIgnoreCase(b.getStatus()) && !"In Use".equalsIgnoreCase(b.getStatus())) {
                continue;
            }
            try {
                LocalTime bs = LocalTime.parse(b.getStartTime());
                LocalTime be = LocalTime.parse(b.getEndTime());
                if ("In Use".equalsIgnoreCase(b.getStatus()) || (!now.isBefore(bs) && now.isBefore(be))) {
                    currentBooking = b;
                    break;
                }
                if (bs.isAfter(now) && nextBooking == null) {
                    nextBooking = b;
                }
            } catch (Exception ignored) {
            }
        }
        if (currentBooking != null) {
            boolean inUse = "In Use".equalsIgnoreCase(currentBooking.getStatus());
            return new RoomStatusSnapshot(
                    true,
                    inUse ? "Sedang Dipakai" : "Terjadwal Sekarang",
                    "Sesi aktif hingga " + currentBooking.getEndTime()
            );
        }
        if (nextBooking != null) {
            return new RoomStatusSnapshot(
                    false,
                    "Tersedia Sekarang",
                    "Jadwal berikutnya pukul " + nextBooking.getStartTime() + "–" + nextBooking.getEndTime()
            );
        }
        return new RoomStatusSnapshot(
                false,
                "Tersedia Sekarang",
                "Belum ada jadwal tersisa hari ini"
        );
    }

    public List<RoomBooking> getBookings(String dateFilter, String query) {
        List<RoomBooking> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT rb.*, u.full_name FROM room_bookings rb " +
                "JOIN users u ON rb.user_id = u.user_id WHERE 1=1 "
        );
        List<Object> params = new ArrayList<>();

        if ("Today".equalsIgnoreCase(dateFilter)) {
            sql.append("AND rb.booking_date = " + DatabaseHelper.todaySql() + " ");
        } else if ("Upcoming".equalsIgnoreCase(dateFilter)) {
            sql.append("AND rb.booking_date >= " + DatabaseHelper.todaySql() + " AND rb.status IN ('Booked', 'In Use') ");
        }

        if (query != null && !query.isBlank()) {
            sql.append("AND (u.full_name LIKE ? OR rb.member_code LIKE ? OR rb.purpose LIKE ?) ");
            String pattern = "%" + query.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        sql.append("ORDER BY rb.booking_date DESC, rb.start_time ASC, rb.booking_id DESC");

        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                pstmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean updateStatus(int bookingId, String newStatus) {
        String sql = "UPDATE room_bookings SET status = ? WHERE booking_id = ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, newStatus);
            pstmt.setInt(2, bookingId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public int getActiveBookingsTodayCount() {
        String sql = "SELECT COUNT(*) FROM room_bookings WHERE booking_date = " + DatabaseHelper.todaySql() + " AND status IN ('Booked', 'In Use')";
        try (Connection conn = DatabaseHelper.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public static String formatStatusIndo(String status) {
        if (status == null) return "-";
        return switch (status) {
            case "Booked" -> "Terjadwal";
            case "In Use" -> "Sedang Dipakai";
            case "Completed" -> "Selesai";
            case "Cancelled" -> "Dibatalkan";
            default -> status;
        };
    }

    private RoomBooking mapRow(ResultSet rs) throws SQLException {
        RoomBooking b = new RoomBooking();
        b.setBookingId(rs.getInt("booking_id"));
        b.setUserId(rs.getInt("user_id"));
        b.setMemberCode(rs.getString("member_code"));
        b.setBookerName(rs.getString("full_name"));
        b.setRoomName(rs.getString("room_name"));
        b.setBookingDate(rs.getString("booking_date"));
        b.setStartTime(LocalTime.parse(rs.getString("start_time")).format(TIME_FMT));
        b.setEndTime(LocalTime.parse(rs.getString("end_time")).format(TIME_FMT));
        b.setParticipantCount(rs.getInt("participant_count"));
        b.setPurpose(rs.getString("purpose"));
        b.setStatus(rs.getString("status"));
        return b;
    }
}
