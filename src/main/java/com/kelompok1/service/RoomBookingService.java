package com.kelompok1.service;

import com.kelompok1.config.DatabaseHelper;
import com.kelompok1.model.RoomBooking;
import com.kelompok1.model.User;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for reserving and managing the 8-person library discussion room.
 */
public class RoomBookingService {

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

    public static boolean isValidParticipantCount(int count) {
        return count >= 1 && count <= RoomBooking.MAX_CAPACITY;
    }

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
        if (bookingDate == null) {
            return new BookingResult(false, "Tanggal pemesanan tidak valid.", null);
        }
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            return new BookingResult(false, "Jam selesai harus lebih besar dari jam mulai.", null);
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
        if (!"Active".equalsIgnoreCase(member.getStatus())) {
            return new BookingResult(false,
                    "Akun anggota " + member.getFullName() + " berstatus " + member.getStatus() + " (tidak aktif).", null);
        }

        String effectivePurpose = (purpose == null || purpose.isBlank())
                ? "Rapat / Diskusi Kelompok"
                : purpose.trim();

        String conflictSql = "SELECT COUNT(*) FROM room_bookings " +
                "WHERE booking_date = ? AND status IN ('Booked', 'In Use') " +
                "AND start_time < ? AND end_time > ?";

        String insertSql = "INSERT INTO room_bookings " +
                "(user_id, member_code, room_name, booking_date, start_time, end_time, participant_count, purpose, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'Booked')";

        try (Connection conn = DatabaseHelper.getConnection()) {
            try (PreparedStatement conflictStmt = conn.prepareStatement(conflictSql)) {
                conflictStmt.setDate(1, Date.valueOf(bookingDate));
                conflictStmt.setTime(2, Time.valueOf(endTime));
                conflictStmt.setTime(3, Time.valueOf(startTime));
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
                pstmt.setDate(4, Date.valueOf(bookingDate));
                pstmt.setTime(5, Time.valueOf(startTime));
                pstmt.setTime(6, Time.valueOf(endTime));
                pstmt.setInt(7, participantCount);
                pstmt.setString(8, effectivePurpose);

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
                    b.setStartTime(startTime.format(DateTimeFormatter.ofPattern("HH:mm")));
                    b.setEndTime(endTime.format(DateTimeFormatter.ofPattern("HH:mm")));
                    b.setParticipantCount(participantCount);
                    b.setPurpose(effectivePurpose);
                    b.setStatus("Booked");

                    String msg = String.format("Reservasi berhasil: %s (%d orang) pada %s %s-%s",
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

    public List<RoomBooking> getBookings(String dateFilter, String query) {
        List<RoomBooking> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT rb.*, u.full_name FROM room_bookings rb " +
                "JOIN users u ON rb.user_id = u.user_id WHERE 1=1 "
        );
        List<Object> params = new ArrayList<>();

        if ("Today".equalsIgnoreCase(dateFilter)) {
            sql.append("AND rb.booking_date = CURDATE() ");
        } else if ("Upcoming".equalsIgnoreCase(dateFilter)) {
            sql.append("AND rb.booking_date >= CURDATE() AND rb.status IN ('Booked', 'In Use') ");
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
                    RoomBooking b = new RoomBooking();
                    b.setBookingId(rs.getInt("booking_id"));
                    b.setUserId(rs.getInt("user_id"));
                    b.setMemberCode(rs.getString("member_code"));
                    b.setBookerName(rs.getString("full_name"));
                    b.setRoomName(rs.getString("room_name"));
                    Date d = rs.getDate("booking_date");
                    b.setBookingDate(d != null ? d.toString() : "");
                    Time st = rs.getTime("start_time");
                    Time et = rs.getTime("end_time");
                    b.setStartTime(st != null ? st.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")) : "");
                    b.setEndTime(et != null ? et.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")) : "");
                    b.setParticipantCount(rs.getInt("participant_count"));
                    b.setPurpose(rs.getString("purpose"));
                    b.setStatus(rs.getString("status"));
                    list.add(b);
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
        String sql = "SELECT COUNT(*) FROM room_bookings WHERE booking_date = CURDATE() AND status IN ('Booked', 'In Use')";
        try (Connection conn = DatabaseHelper.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
}
