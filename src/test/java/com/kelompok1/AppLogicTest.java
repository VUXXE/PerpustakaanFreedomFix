package com.kelompok1;

import com.kelompok1.model.Fine;
import com.kelompok1.model.User;
import com.kelompok1.service.TransactionService;
import com.kelompok1.service.UserService;
import com.kelompok1.service.VisitService;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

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
    void visitorsReportTemplateCompilesCleanly() throws Exception {
        try (InputStream is = getClass().getResourceAsStream("/reports/visitors_report.jrxml")) {
            assertNotNull(is, "visitors_report.jrxml should be on classpath");
            JasperDesign design = JRXmlLoader.load(is);
            JasperReport report = JasperCompileManager.compileReport(design);
            assertNotNull(report);
        }
    }
}
