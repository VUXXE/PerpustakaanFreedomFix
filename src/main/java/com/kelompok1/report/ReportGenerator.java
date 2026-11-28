package com.kelompok1.report;

import com.kelompok1.config.DatabaseHelper;
import com.kelompok1.util.DesignSystem;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.design.JRDesignQuery;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;

import javax.swing.JOptionPane;
import java.io.InputStream;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;

public class ReportGenerator {

    private static String cachedLogoPath;

    private static synchronized String resolveLogoPath() {
        if (cachedLogoPath != null && new java.io.File(cachedLogoPath).exists()) {
            return cachedLogoPath;
        }
        try {
            java.net.URL url = ReportGenerator.class.getResource("/images/LOGO2.png");
            if (url != null) {
                if ("file".equalsIgnoreCase(url.getProtocol())) {
                    cachedLogoPath = new java.io.File(url.toURI()).getAbsolutePath();
                    return cachedLogoPath;
                }
                try (InputStream logoIs = url.openStream()) {
                    java.nio.file.Path tmp = java.nio.file.Files.createTempFile("perpustakaan-logo-", ".png");
                    tmp.toFile().deleteOnExit();
                    java.nio.file.Files.copy(logoIs, tmp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    cachedLogoPath = tmp.toAbsolutePath().toString();
                    return cachedLogoPath;
                }
            }
        } catch (Exception ignored) {}
        return new java.io.File("LOGO2.png").getAbsolutePath();
    }

    /**
     * Helper to generate a report from a JRXML file and export to PDF.
     * Returns true if successful, false otherwise.
     */
    public static boolean generateReport(String jrxmlPath, String outputPdfPath, Map<String, Object> parameters) {
        try (Connection conn = DatabaseHelper.getConnection()) {
            
            // Add logo path dynamically
            if (parameters == null) {
                parameters = new java.util.HashMap<>();
            }
            parameters.put("logoPath", resolveLogoPath());

            // 1. Load the design
            InputStream is = ReportGenerator.class.getResourceAsStream(jrxmlPath);
            if (is == null) {
                JOptionPane.showMessageDialog(null, "Template laporan tidak ditemukan: " + jrxmlPath, "Kesalahan", JOptionPane.ERROR_MESSAGE);
                return false;
            }
            JasperDesign design = JRXmlLoader.load(is);

            // 2. Compile report
            JasperReport report = JasperCompileManager.compileReport(design);

            // 3. Fill report
            JasperPrint print = JasperFillManager.fillReport(report, parameters, conn);

            // 4. Export to PDF
            JasperExportManager.exportReportToPdfFile(print, outputPdfPath);
            System.out.println("Report generated successfully at: " + outputPdfPath);
            return true;

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Gagal mengunduh PDF laporan: " + e.getMessage(), "Kesalahan Sistem", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    /**
     * Loads, compiles, and opens a report template in the JasperViewer Swing window.
     */
    public static void showReportViewer(String jrxmlPath, Map<String, Object> parameters) {
        try (Connection conn = DatabaseHelper.getConnection()) {
            // Add logo path dynamically
            if (parameters == null) {
                parameters = new java.util.HashMap<>();
            }
            parameters.put("logoPath", resolveLogoPath());

            // 1. Load the design
            InputStream is = ReportGenerator.class.getResourceAsStream(jrxmlPath);
            if (is == null) {
                JOptionPane.showMessageDialog(null, "Template laporan tidak ditemukan: " + jrxmlPath, "Kesalahan", JOptionPane.ERROR_MESSAGE);
                return;
            }
            JasperDesign design = JRXmlLoader.load(is);

            // 2. Compile report
            JasperReport report = JasperCompileManager.compileReport(design);

            // 3. Fill report
            JasperPrint print = JasperFillManager.fillReport(report, parameters, conn);

            // 4. Show Report Viewer (Swing Dialog Frame)
            net.sf.jasperreports.view.JasperViewer viewer = new net.sf.jasperreports.view.JasperViewer(print, false);
            viewer.setTitle("Pratinjau Laporan — " + DesignSystem.APP_TITLE);
            viewer.setLocationRelativeTo(null);
            viewer.setVisible(true);

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Gagal memproses pratinjau laporan: " + e.getMessage(), "Kesalahan Sistem", JOptionPane.ERROR_MESSAGE);
        }
    }

    // specific method for defaulters list
    public static void generateDefaultersReport(String outputPdfPath) {
        Map<String, Object> params = new HashMap<>();
        params.put("status_filter", "Unpaid");
        generateReport("/reports/fines_report.jrxml", outputPdfPath, params);
    }
}
