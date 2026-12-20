package com.kelompok1;

import com.kelompok1.config.DatabaseHelper;
import com.kelompok1.model.Book;
import com.kelompok1.model.User;
import com.kelompok1.report.ReportGenerator;
import com.kelompok1.report.ReportPeriod;
import com.kelompok1.service.BookService;
import com.kelompok1.service.RoomBookingService;
import com.kelompok1.service.UserService;
import com.kelompok1.service.VisitService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;

class SQLiteTest {
    @Test
    void standaloneLibrarySurvivesRestartAndExportsReports(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("Library Data/perpustakaan.db");
        String previous = System.setProperty("freedom.sqlite.path", file.toString());
        try {
            DatabaseHelper.initializeDatabase();
            UserService users = new UserService();
            assertNotNull(users.authenticate("admin", "admin123"));
            assertEquals(0, users.getTotalMembersCount());
            User member = new User();
            member.setUsername("reader");
            member.setFullName("Reader");
            member.setEmail("reader@example.com");
            member.setRole("Member");
            member.setPasswordHash("bookworm");
            assertTrue(users.addUser(member));
            assertEquals("MEM-0002", member.getMemberCode());
            assertEquals(1, users.getNewMembersCount());

            Book book = new Book();
            book.setTitle("Buku Uji");
            assertTrue(new BookService().addBook(book));
            VisitService visits = new VisitService();
            var visit = visits.checkIn(member.getMemberCode(), "Peneliti");
            assertTrue(visit.success, visit.message);
            assertTrue(visit.visit.getVisitId() > 0);

            LocalDate today = LocalDate.now();
            LocalDate tomorrow = today.plusDays(1);
            RoomBookingService rooms = new RoomBookingService();
            LocalTime start = LocalTime.of(10, 0);
            var booking = rooms.createMemberBooking(users.getUserById(member.getUserId()), tomorrow,
                    start, start.plusHours(2), 3, "Belajar");
            assertTrue(booking.success, booking.message);
            assertTrue(booking.booking.getBookingId() > 0);
            assertFalse(rooms.createMemberBooking(member, tomorrow, start.plusHours(1), start.plusHours(3),
                    3, "Bentrok").success);

            DatabaseHelper.resetDataSource();
            assertTrue(Files.size(file) > 0);
            DatabaseHelper.initializeDatabase();
            assertNotNull(users.authenticate("reader", "bookworm"));
            assertEquals(1, new BookService().getBooksCount("Uji"));
            assertEquals("10:00", rooms.getActiveBookingsForDate(tomorrow).get(0).getStartTime());
            assertEquals(1, visits.getTodayVisitsCount());
            assertEquals(1, visits.getMonthVisitsCount(today.getMonthValue(), today.getYear()));
            assertEquals(today.toString(), visits.getVisits("", "ThisMonth", 1, 10).get(0).getVisitDate());
            assertEquals(1, visits.getCategoryBreakdown(ReportPeriod.forDay(today)).get("Peneliti"));
            assertEquals(1, visits.getCategoryBreakdown(ReportPeriod.forYear(today.getYear())).get("Peneliti"));

            for (String name : new String[]{"books", "members", "visitors", "room_bookings"}) {
                var params = new HashMap<String, Object>();
                var period = switch (name) {
                    case "books" -> ReportPeriod.forDay(today);
                    case "members" -> ReportPeriod.forMonth(today.getMonthValue(), today.getYear());
                    case "visitors" -> ReportPeriod.forYear(today.getYear());
                    default -> ReportPeriod.forDay(tomorrow);
                };
                period.applyParameters(params);
                Path pdf = dir.resolve(name + ".pdf");
                assertTrue(ReportGenerator.generateReport("/reports/" + name + "_report.jrxml", pdf.toString(), params));
                assertTrue(Files.size(pdf) > 1000);
            }
            assertTrue(users.deleteUser(member.getUserId()));
            assertEquals(0, visits.getTodayVisitsCount());
            assertTrue(rooms.getActiveBookingsForDate(tomorrow).isEmpty());
        } finally {
            DatabaseHelper.resetDataSource();
            if (previous == null) System.clearProperty("freedom.sqlite.path");
            else System.setProperty("freedom.sqlite.path", previous);
        }
    }
}
