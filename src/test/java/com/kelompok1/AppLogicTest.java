package com.kelompok1;

import com.kelompok1.model.Fine;
import com.kelompok1.model.RoomBooking;
import com.kelompok1.model.User;
import com.kelompok1.service.RoomBookingService;
import com.kelompok1.service.TransactionService;
import com.kelompok1.service.UserService;
import com.kelompok1.service.VisitService;
import com.kelompok1.ui.CameraQrScanner;
import com.kelompok1.ui.MemberDashboard;
import com.kelompok1.ui.QrCodeHelper;
import com.kelompok1.ui.panel.ReportsPanel;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import org.bytedeco.opencv.global.opencv_core;
import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_videoio.VideoCapture;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.data.category.DefaultCategoryDataset;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class AppLogicTest {

    @Test
    void passwordHashingAndVerificationWorks() {
        String hash = UserService.hashPassword("admin123");
        assertNotNull(hash);
        assertTrue(hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$"));
        assertTrue(UserService.verifyPassword("admin123", hash));
        assertFalse(UserService.verifyPassword("wrong-password", hash));
        assertFalse(UserService.verifyPassword("admin123", null));
        assertFalse(UserService.verifyPassword(null, hash));
    }

    @Test
    void fineModelDefaultsToOverdueType() {
        Fine fine = new Fine();
        assertEquals("Overdue", fine.getFineType());
        fine.setFineType("Lost");
        assertEquals("Lost", fine.getFineType());
    }

    @Test
    void transactionValidationRejectsInvalidInputsBeforeDbCall() {
        TransactionService txService = new TransactionService();

        TransactionService.IssueResult issueRes = txService.issueBookChecked(1, 1, 0);
        assertFalse(issueRes.success);
        assertEquals(-1, issueRes.transactionId);
        assertNotNull(issueRes.message);

        TransactionService.RenewResult renewRes = txService.renewBook(1, 0);
        assertFalse(renewRes.success);
        assertNull(renewRes.newDueDate);
        assertNotNull(renewRes.message);

        assertFalse(txService.markBookAsLost(1, 1, -500.0));
    }

    @Test
    void classpathImageResourcesExist() {
        assertNotNull(getClass().getResource("/images/LOGO.png"), "LOGO.png should be on classpath");
        assertNotNull(getClass().getResource("/images/LOGO2.png"), "LOGO2.png should be on classpath");
        assertNotNull(getClass().getResource("/images/login_bg.png"), "login_bg.png should be on classpath");
    }

    @Test
    void visitorCategoryValidationAndDefaultsWork() {
        User user = new User();
        assertEquals("Umum", user.getVisitorCategory());
        user.setVisitorCategory("Peneliti");
        assertEquals("Peneliti", user.getVisitorCategory());

        assertTrue(VisitService.isValidVisitorCategory("Mahasiswa"));
        assertTrue(VisitService.isValidVisitorCategory("Peneliti"));
        assertTrue(VisitService.isValidVisitorCategory("Wartawan"));
        assertTrue(VisitService.isValidVisitorCategory("Akademisi"));
        assertTrue(VisitService.isValidVisitorCategory("Umum"));
        assertFalse(VisitService.isValidVisitorCategory("Turis"));
        assertFalse(VisitService.isValidVisitorCategory(""));

        assertEquals("Mahasiswa", VisitService.normalizeVisitorCategory("mahasiswa"));
        assertEquals("Umum", VisitService.normalizeVisitorCategory(null));
        assertNull(VisitService.normalizeVisitorCategory("UnknownCategory"));

        VisitService visitService = new VisitService();
        VisitService.CheckInResult blankRes = visitService.checkIn("   ", "Mahasiswa");
        assertFalse(blankRes.success);
        assertNull(blankRes.visit);

        VisitService.CheckInResult badCatRes = visitService.checkIn("MEM-0001", "InvalidCat");
        assertFalse(badCatRes.success);
    }

    @Test
    void allReportTemplatesCompileCleanly() throws Exception {
        String[] reportTemplates = {
                "/reports/books_report.jrxml",
                "/reports/members_report.jrxml",
                "/reports/transactions_report.jrxml",
                "/reports/fines_report.jrxml",
                "/reports/visitors_report.jrxml",
                "/reports/room_bookings_report.jrxml",
                "/reports/transaction_receipt.jrxml",
                "/reports/fine_receipt.jrxml"
        };
        for (String path : reportTemplates) {
            try (InputStream is = getClass().getResourceAsStream(path)) {
                assertNotNull(is, path + " should be on classpath");
                JasperDesign design = JRXmlLoader.load(is);
                JasperReport report = JasperCompileManager.compileReport(design);
                assertNotNull(report, path + " should compile");
            }
        }
    }

    @Test
    void qrCodeGenerationProducesExpectedImage() throws Exception {
        var img = QrCodeHelper.generateQrImage("MEM-0001", 220);
        assertNotNull(img);
        assertEquals(220, img.getWidth());
        assertEquals(220, img.getHeight());

        User user = new User();
        user.setMemberCode("MEM-0001");
        user.setFullName("Budi Santoso");
        user.setVisitorCategory("Mahasiswa");
        user.setEmail("budi@example.com");
        user.setPhone("08123456789");
        user.setStatus("Active");
        var idCard = QrCodeHelper.generateIdCardImage(user);
        assertNotNull(idCard);
        assertEquals(QrCodeHelper.ID_CARD_WIDTH, idCard.getWidth());
        assertEquals(QrCodeHelper.ID_CARD_HEIGHT, idCard.getHeight());

        var scaledIcon = QrCodeHelper.createScaledIdCardIcon(user, 400);
        assertNotNull(scaledIcon);
        assertEquals(400, scaledIcon.getIconWidth());
        assertEquals((QrCodeHelper.ID_CARD_HEIGHT * 400) / QrCodeHelper.ID_CARD_WIDTH, scaledIcon.getIconHeight());

        MemberDashboard.MemberHomePanel homePanel = new MemberDashboard.MemberHomePanel(user);
        assertNotNull(homePanel);
        homePanel.refreshData();

        MemberDashboard.DigitalIdCardPanel idCardPanel = new MemberDashboard.DigitalIdCardPanel(user);
        assertNotNull(idCardPanel);
        idCardPanel.refreshData();
    }

    @Test
    void discussionRoomValidationEnforcesCapacityAndTimeBounds() {
        assertTrue(RoomBookingService.isValidParticipantCount(1));
        assertTrue(RoomBookingService.isValidParticipantCount(8));
        assertFalse(RoomBookingService.isValidParticipantCount(0));
        assertFalse(RoomBookingService.isValidParticipantCount(9));

        RoomBookingService svc = new RoomBookingService();
        var blankRes = svc.createBooking("   ", LocalDate.now(), LocalTime.of(9, 0), LocalTime.of(11, 0), 4, "Rapat");
        assertFalse(blankRes.success);

        var badTimeRes = svc.createBooking("MEM-0001", LocalDate.now(), LocalTime.of(11, 0), LocalTime.of(10, 0), 4, "Rapat");
        assertFalse(badTimeRes.success);

        var overCapRes = svc.createBooking("MEM-0001", LocalDate.now(), LocalTime.of(9, 0), LocalTime.of(11, 0), 9, "Rapat");
        assertFalse(overCapRes.success);
    }

    @Test
    void roomBookingSelfServiceRulesAndSlotHelpersWork() {
        LocalDate today = LocalDate.of(2026, 11, 28);
        LocalTime morning = LocalTime.of(9, 30);

        // Past date rejected
        assertNotNull(RoomBookingService.validateDateAndTime(today.minusDays(1), LocalTime.of(10, 0), LocalTime.of(11, 0), today, morning));
        // Too far in future rejected
        assertNotNull(RoomBookingService.validateDateAndTime(today.plusDays(8), LocalTime.of(10, 0), LocalTime.of(11, 0), today, morning));
        // Past slot today (08:00-09:00 at 09:30) rejected
        assertNotNull(RoomBookingService.validateDateAndTime(today, LocalTime.of(8, 0), LocalTime.of(9, 0), today, morning));
        // Current slot today (09:00-10:00 at 09:30) allowed
        assertNull(RoomBookingService.validateDateAndTime(today, LocalTime.of(9, 0), LocalTime.of(10, 0), today, morning));
        // Duration > MAX_DURATION_HOURS (4h) rejected
        assertNotNull(RoomBookingService.validateDateAndTime(today.plusDays(1), LocalTime.of(9, 0), LocalTime.of(13, 0), today, morning));
        // Outside operating hours rejected
        assertNotNull(RoomBookingService.validateDateAndTime(today.plusDays(1), LocalTime.of(7, 0), LocalTime.of(8, 0), today, morning));
        // Valid 3-hour booking tomorrow allowed
        assertNull(RoomBookingService.validateDateAndTime(today.plusDays(1), LocalTime.of(10, 0), LocalTime.of(13, 0), today, morning));

        // Slot blocking ignores Cancelled and matches overlapping Booked/In Use
        RoomBooking cancelled = new RoomBooking();
        cancelled.setStartTime("10:00");
        cancelled.setEndTime("12:00");
        cancelled.setStatus("Cancelled");

        RoomBooking booked = new RoomBooking();
        booked.setStartTime("13:00");
        booked.setEndTime("15:00");
        booked.setStatus("Booked");

        var dayList = java.util.List.of(cancelled, booked);
        assertNull(RoomBookingService.findBlockingBooking(LocalTime.of(10, 0), dayList));
        assertSame(booked, RoomBookingService.findBlockingBooking(LocalTime.of(13, 0), dayList));
        assertSame(booked, RoomBookingService.findBlockingBooking(LocalTime.of(14, 0), dayList));
        assertNull(RoomBookingService.findBlockingBooking(LocalTime.of(15, 0), dayList));

        // Room status snapshot
        var statusFree = RoomBookingService.computeRoomStatus(dayList, LocalTime.of(11, 0));
        assertFalse(statusFree.occupiedNow);
        assertEquals("Tersedia Sekarang", statusFree.statusText);

        var statusBusy = RoomBookingService.computeRoomStatus(dayList, LocalTime.of(13, 30));
        assertTrue(statusBusy.occupiedNow);

        // createMemberBooking rejects null/invalid user before DB call
        RoomBookingService svc = new RoomBookingService();
        assertFalse(svc.createMemberBooking(null, today.plusDays(1), LocalTime.of(10, 0), LocalTime.of(11, 0), 4, "Rapat").success);

        // createAdminBooking & checkInMemberToday validation before DB call
        assertFalse(svc.createAdminBooking("   ", false, LocalDate.now().plusDays(1), LocalTime.of(9, 0), LocalTime.of(12, 0), 4, "Rapat", "Booked").success);
        assertFalse(svc.createAdminBooking("", true, LocalDate.now().minusDays(1), LocalTime.of(9, 0), LocalTime.of(12, 0), 4, "Acara", "In Use").success);
        assertFalse(svc.checkInMemberToday("   ").success);
    }

    @Test
    void openCvAndOpenBlasNativeLibrariesLoadCleanly() {
        CameraQrScanner.ensureOpenCvLoaded();

        try (Mat raw = new Mat(8, 8, opencv_core.CV_8UC3);
             Mat flipped = new Mat();
             VideoCapture capture = new VideoCapture()) {
            opencv_core.flip(raw, flipped, 1);
            assertEquals(8, flipped.cols());
            assertEquals(8, flipped.rows());
            assertFalse(capture.isOpened());
        }
    }

    @Test
    void analyticsChartsUseNonNegativeIntegerAxesAndCompactWidth() {
        DefaultCategoryDataset zeroBooks = new DefaultCategoryDataset();
        zeroBooks.addValue(0, "Dipinjam", "Filosofi Teras");
        zeroBooks.addValue(0, "Dipinjam", "Bumi Manusia");

        ChartPanel barPanel = ReportsPanel.ChartUtils.createTopBooksBarChart(zeroBooks, "5 Buku Terlaris");
        assertTrue(barPanel.getPreferredSize().width <= 450);
        NumberAxis barAxis = (NumberAxis) barPanel.getChart().getCategoryPlot().getRangeAxis();
        assertEquals(0.0, barAxis.getLowerBound(), 0.0001);
        assertEquals(5.0, barAxis.getUpperBound(), 0.0001);

        DefaultCategoryDataset emptyLine = new DefaultCategoryDataset();
        ChartPanel linePanel = ReportsPanel.ChartUtils.createCirculationLineChart(emptyLine, "Tren Sirkulasi");
        assertTrue(linePanel.getPreferredSize().width <= 450);
        NumberAxis lineAxis = (NumberAxis) linePanel.getChart().getCategoryPlot().getRangeAxis();
        assertEquals(0.0, lineAxis.getLowerBound(), 0.0001);
        assertEquals(5.0, lineAxis.getUpperBound(), 0.0001);
    }
}
