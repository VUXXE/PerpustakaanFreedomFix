package com.kelompok1.report;

import com.kelompok1.config.DatabaseHelper;
import com.kelompok1.service.VisitService;
import com.kelompok1.util.DesignSystem;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.design.JRDesignQuery;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.plot.PiePlot;
import org.jfree.data.general.DefaultPieDataset;

import javax.swing.JOptionPane;
import java.awt.Color;
import java.awt.Font;
import java.awt.Image;
import java.io.InputStream;
import java.sql.Connection;
import java.text.DecimalFormat;
import java.time.LocalDate;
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
     * Renders the visitor breakdown pie chart using JFreeChart 1.5.4 directly so JasperReports 6.21.2
     * does not invoke its legacy DefaultChartTheme (which targets JFreeChart 1.0.x).
     */
    private static void attachVisitorChartIfNeeded(String jrxmlPath, Map<String, Object> parameters) {
        if (jrxmlPath == null || !jrxmlPath.contains("visitors_report") || parameters.containsKey("chartImage")) {
            return;
        }
        ReportPeriod period = ReportPeriod.fromParameters(parameters);
        String periodLabel = parameters.get("period_label") != null
                ? parameters.get("period_label").toString()
                : (parameters.get("month_label") != null
                        ? parameters.get("month_label").toString()
                        : period.getDisplayLabel());

        Map<String, Integer> breakdown = new VisitService().getCategoryBreakdown(period);
        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
        for (Map.Entry<String, Integer> entry : breakdown.entrySet()) {
            if (entry.getValue() > 0) {
                dataset.setValue(entry.getKey(), entry.getValue());
            }
        }

        JFreeChart chart = ChartFactory.createPieChart(
                "Grafik Persentase Latar Belakang Pengunjung (" + periodLabel + ")",
                dataset, true, false, false
        );
        chart.setBackgroundPaint(Color.WHITE);
        if (chart.getTitle() != null) {
            chart.getTitle().setFont(DesignSystem.displayFont(16f, Font.BOLD));
            chart.getTitle().setPaint(DesignSystem.ON_SURFACE);
        }

        @SuppressWarnings("unchecked")
        PiePlot<String> plot = (PiePlot<String>) chart.getPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        plot.setShadowPaint(null);
        plot.setLabelFont(DesignSystem.bodyFont(13f, Font.PLAIN));
        plot.setLabelPaint(DesignSystem.ON_SURFACE);
        plot.setLabelBackgroundPaint(Color.WHITE);
        plot.setLabelOutlinePaint(DesignSystem.OUTLINE_VARIANT);
        plot.setLabelGenerator(new StandardPieSectionLabelGenerator(
                "{0}: {1} ({2})", new DecimalFormat("0"), new DecimalFormat("0.0%")
        ));
        plot.setNoDataMessage("Belum ada data kunjungan pada periode ini.");
        plot.setNoDataMessageFont(DesignSystem.bodyFont(14f, Font.ITALIC));
        plot.setNoDataMessagePaint(DesignSystem.ON_SURFACE_VARIANT);

        plot.setSectionPaint("Mahasiswa", DesignSystem.PRIMARY);
        plot.setSectionPaint("Peneliti", DesignSystem.TERTIARY);
        plot.setSectionPaint("Wartawan", new Color(0x006619));
        plot.setSectionPaint("Akademisi", new Color(0xb45309));
        plot.setSectionPaint("Umum", DesignSystem.SECONDARY);

        if (chart.getLegend() != null) {
            chart.getLegend().setBackgroundPaint(Color.WHITE);
            chart.getLegend().setItemFont(DesignSystem.bodyFont(13f, Font.PLAIN));
            chart.getLegend().setItemPaint(DesignSystem.ON_SURFACE);
            chart.getLegend().setBorder(0, 0, 0, 0);
        }

        Image chartImg = chart.createBufferedImage(1030, 420);
        parameters.put("chartImage", chartImg);
    }

    public static final String DEFAULT_ADMIN_NAME = "____________________";
    public static final String DEFAULT_MANAGER_NAME = "Eru Gunawan";

    private static Map<String, Object> prepareParameters(String jrxmlPath, Map<String, Object> parameters) {
        Map<String, Object> prepared = parameters != null ? parameters : new HashMap<>();
        prepared.put("logoPath", resolveLogoPath());
        Object adminName = prepared.get("admin_name");
        if (adminName == null || adminName.toString().isBlank()) {
            prepared.put("admin_name", DEFAULT_ADMIN_NAME);
        }
        Object managerName = prepared.get("manager_name");
        if (managerName == null || managerName.toString().isBlank()) {
            prepared.put("manager_name", DEFAULT_MANAGER_NAME);
        }
        attachVisitorChartIfNeeded(jrxmlPath, prepared);
        return prepared;
    }

    /**
     * Helper to generate a report from a JRXML file and export to PDF.
     * Returns true if successful, false otherwise.
     */
    public static boolean generateReport(String jrxmlPath, String outputPdfPath, Map<String, Object> parameters) {
        try (Connection conn = DatabaseHelper.getConnection()) {
            parameters = prepareParameters(jrxmlPath, parameters);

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
            parameters = prepareParameters(jrxmlPath, parameters);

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
}
