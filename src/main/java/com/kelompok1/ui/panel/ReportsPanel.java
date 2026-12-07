package com.kelompok1.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.kelompok1.model.User;
import com.kelompok1.report.ReportGenerator;
import com.kelompok1.report.ReportPeriod;
import com.kelompok1.service.VisitService;
import com.kelompok1.util.DesignSystem;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.plot.PiePlot;
import org.jfree.data.general.DefaultPieDataset;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Modern dashboard panel for generating system reports and viewing analytics charts.
 */
public class ReportsPanel extends JPanel {

    private final VisitService visitService;
    private final User loggedInUser;
    private JPanel analyticsContentPanel;
    private JTabbedPane tabbedPane;

    public ReportsPanel() {
        this(null);
    }

    public ReportsPanel(User loggedInUser) {
        this.visitService = new VisitService();
        this.loggedInUser = loggedInUser;
        setLayout(new BorderLayout());
        setBackground(UIManager.getColor("Panel.background"));
        setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        initPanel();
    }

    private void initPanel() {
        // ─── 1. HEADER PANEL (NORTH) ─────────────────────────────────────────
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(UIManager.getColor("Panel.background"));

        JLabel title = new JLabel("Laporan & Analisis Sistem");
        title.putClientProperty(FlatClientProperties.STYLE, "font: bold +6");
        headerPanel.add(title, BorderLayout.WEST);

        JLabel subtitle = new JLabel("Cetak laporan dokumen PDF atau pantau grafik aktivitas perpustakaan.");
        subtitle.setFont(DesignSystem.bodyFont(13f, Font.ITALIC));
        subtitle.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        headerPanel.add(subtitle, BorderLayout.SOUTH);

        add(headerPanel, BorderLayout.NORTH);

        // ─── 2. TABBED PANE (CENTER) ─────────────────────────────────────────
        tabbedPane = new JTabbedPane();
        tabbedPane.putClientProperty(FlatClientProperties.STYLE, "tabHeight: 40; showTabSeparators: true");

        tabbedPane.addTab("Laporan Resmi (PDF)", createPdfReportsPanel());
        tabbedPane.addTab("Analisis Grafik", createAnalyticsPanel());

        // Load data when analytics tab is opened
        tabbedPane.addChangeListener(e -> {
            if (tabbedPane.getSelectedIndex() == 1) {
                loadAnalyticsData();
            }
        });

        add(tabbedPane, BorderLayout.CENTER);
    }

    public void refreshIfAnalyticsActive() {
        if (tabbedPane != null && tabbedPane.getSelectedIndex() == 1) {
            loadAnalyticsData();
        }
    }

    private JScrollPane createPdfReportsPanel() {
        JPanel mainGrid = new ScrollableGridPanel(0, 2, 20, 20);
        mainGrid.setOpaque(false);
        mainGrid.setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 0));

        // Create Report Cards
        mainGrid.add(createBooksCard());
        mainGrid.add(createMembersCard());
        mainGrid.add(createVisitorsCard());
        mainGrid.add(createRoomBookingsCard());

        JScrollPane scrollPane = new JScrollPane(mainGrid);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        return scrollPane;
    }

    private JScrollPane createAnalyticsPanel() {
        analyticsContentPanel = new ScrollableGridPanel(0, 1, 20, 20);
        analyticsContentPanel.setOpaque(false);
        analyticsContentPanel.setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 0));

        JLabel loadingLabel = new JLabel("Memuat Grafik...", SwingConstants.CENTER);
        loadingLabel.setFont(DesignSystem.displayFont(14f, Font.ITALIC));
        analyticsContentPanel.add(loadingLabel);

        JScrollPane scrollPane = new JScrollPane(analyticsContentPanel);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        return scrollPane;
    }

    /**
     * Grid container that tracks viewport width inside JScrollPane to prevent horizontal overflow.
     */
    private static class ScrollableGridPanel extends JPanel implements Scrollable {
        ScrollableGridPanel(int rows, int cols, int hgap, int vgap) {
            super(new GridLayout(rows, cols, hgap, vgap));
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) { return 64; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private void loadAnalyticsData() {
        analyticsContentPanel.removeAll();
        JLabel loadingLabel = new JLabel("Memuat Grafik...", SwingConstants.CENTER);
        loadingLabel.setFont(DesignSystem.displayFont(14f, Font.ITALIC));
        analyticsContentPanel.add(loadingLabel);
        analyticsContentPanel.revalidate();
        analyticsContentPanel.repaint();

        LocalDate now = LocalDate.now();
        int currentMonth = now.getMonthValue();
        int currentYear = now.getYear();

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            Map<String, Integer> visitorBreakdown;

            @Override
            protected Void doInBackground() {
                visitorBreakdown = visitService.getMonthlyCategoryBreakdown(currentMonth, currentYear);
                return null;
            }

            @Override
            protected void done() {
                analyticsContentPanel.removeAll();
                try {
                    // Visitor Background Pie Chart (Monthly)
                    DefaultPieDataset<String> pieDataset = new DefaultPieDataset<>();
                    for (Map.Entry<String, Integer> entry : visitorBreakdown.entrySet()) {
                        if (entry.getValue() > 0) {
                            pieDataset.setValue(entry.getKey(), entry.getValue());
                        }
                    }
                    ChartPanel pieChartPanel = ChartUtils.createVisitorPieChart(pieDataset);

                    JPanel pieCard = UIUtils.createCardPanel(new BorderLayout());
                    pieCard.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
                    String monthLabel = ReportPeriod.MONTH_NAMES[currentMonth - 1] + " " + currentYear;
                    JLabel lblPieTitle = new JLabel("Persentase Latar Belakang Pengunjung (" + monthLabel + ")");
                    lblPieTitle.setFont(DesignSystem.displayFont(15f, Font.BOLD));
                    lblPieTitle.setBorder(BorderFactory.createEmptyBorder(0, 0, 15, 0));
                    pieCard.add(lblPieTitle, BorderLayout.NORTH);
                    pieCard.add(pieChartPanel, BorderLayout.CENTER);
                    analyticsContentPanel.add(pieCard);

                } catch (Exception ex) {
                    ex.printStackTrace();
                    analyticsContentPanel.add(new JLabel("Gagal memuat grafik.", SwingConstants.CENTER));
                }
                analyticsContentPanel.revalidate();
                analyticsContentPanel.repaint();
            }
        };
        worker.execute();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  BOOKS REPORT CARD
    // ─────────────────────────────────────────────────────────────────────────
    private JPanel createBooksCard() {
        JPanel card = UIUtils.createCardPanel(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Header
        JPanel cardHeader = new JPanel(new BorderLayout());
        cardHeader.setOpaque(false);
        JLabel lblTitle = new JLabel("Laporan Koleksi Buku");
        lblTitle.setFont(DesignSystem.displayFont(15f, Font.BOLD));
        lblTitle.setForeground(DesignSystem.PRIMARY);
        JLabel lblDesc = new JLabel("Daftar buku dengan filter status stok ketersediaan.");
        lblDesc.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        lblDesc.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        cardHeader.add(lblTitle, BorderLayout.NORTH);
        cardHeader.add(lblDesc, BorderLayout.SOUTH);
        card.add(cardHeader, BorderLayout.NORTH);

        // Form/Filter
        JPanel filterPanel = new JPanel(new GridBagLayout());
        filterPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.weightx = 1.0;

        JComboBox<String> comboStock = new JComboBox<>(new String[]{"Semua Buku", "Tersedia saja (> 0)", "Habis/Kosong saja (= 0)"});
        comboStock.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
        UIUtils.addFormRow(filterPanel, gbc, "Status Stok:", comboStock, 0);

        PeriodSelector periodSelector = new PeriodSelector(ReportPeriod.Type.ALL);
        periodSelector.attachTo(filterPanel, gbc, 1);
        card.add(filterPanel, BorderLayout.CENTER);

        // Actions Footer
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionPanel.setOpaque(false);
        JButton btnPdf = new JButton("Unduh PDF");
        DesignSystem.applySecondaryButton(btnPdf);
        JButton btnPrint = new JButton("Cetak Laporan");
        DesignSystem.applyPrimaryButton(btnPrint);
        actionPanel.add(btnPdf);
        actionPanel.add(btnPrint);
        card.add(actionPanel, BorderLayout.SOUTH);

        // Action Listeners
        btnPrint.addActionListener(e -> {
            String filter = getBooksFilterValue(comboStock.getSelectedIndex());
            Map<String, Object> params = new HashMap<>();
            params.put("status_filter", filter);
            periodSelector.getSelectedPeriod().applyParameters(params);
            triggerReportViewer("/reports/books_report.jrxml", params);
        });

        btnPdf.addActionListener(e -> {
            String filter = getBooksFilterValue(comboStock.getSelectedIndex());
            ReportPeriod period = periodSelector.getSelectedPeriod();
            Map<String, Object> params = new HashMap<>();
            params.put("status_filter", filter);
            period.applyParameters(params);
            triggerPdfDownload("/reports/books_report.jrxml", period.buildPdfFileName("laporan_buku"), params);
        });

        return card;
    }

    private String getBooksFilterValue(int selectedIdx) {
        return switch (selectedIdx) {
            case 1 -> "Available";
            case 2 -> "OutOfStock";
            default -> "All";
        };
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  MEMBERS REPORT CARD
    // ─────────────────────────────────────────────────────────────────────────
    private JPanel createMembersCard() {
        JPanel card = UIUtils.createCardPanel(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Header
        JPanel cardHeader = new JPanel(new BorderLayout());
        cardHeader.setOpaque(false);
        JLabel lblTitle = new JLabel("Laporan Anggota");
        lblTitle.setFont(DesignSystem.displayFont(15f, Font.BOLD));
        lblTitle.setForeground(DesignSystem.PRIMARY);
        JLabel lblDesc = new JLabel("Direktori seluruh anggota perpustakaan yang terdaftar.");
        lblDesc.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        lblDesc.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        cardHeader.add(lblTitle, BorderLayout.NORTH);
        cardHeader.add(lblDesc, BorderLayout.SOUTH);
        card.add(cardHeader, BorderLayout.NORTH);

        // Form/Filter
        JPanel filterPanel = new JPanel(new GridBagLayout());
        filterPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 0, 5, 0);
        gbc.weightx = 1.0;

        JComboBox<String> comboRole = new JComboBox<>(new String[]{"Semua Peran", "Anggota (Member)", "Admin"});
        comboRole.putClientProperty(FlatClientProperties.STYLE, "arc: 8");

        JComboBox<String> comboStatus = new JComboBox<>(new String[]{"Semua Status", "Aktif", "Ditangguhkan"});
        comboStatus.putClientProperty(FlatClientProperties.STYLE, "arc: 8");

        UIUtils.addFormRow(filterPanel, gbc, "Peran Akun:", comboRole, 0);
        UIUtils.addFormRow(filterPanel, gbc, "Status Akun:", comboStatus, 1);

        PeriodSelector periodSelector = new PeriodSelector(ReportPeriod.Type.ALL);
        periodSelector.attachTo(filterPanel, gbc, 2);
        card.add(filterPanel, BorderLayout.CENTER);

        // Actions Footer
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionPanel.setOpaque(false);
        JButton btnPdf = new JButton("Unduh PDF");
        DesignSystem.applySecondaryButton(btnPdf);
        JButton btnPrint = new JButton("Cetak Laporan");
        DesignSystem.applyPrimaryButton(btnPrint);
        actionPanel.add(btnPdf);
        actionPanel.add(btnPrint);
        card.add(actionPanel, BorderLayout.SOUTH);

        // Action Listeners
        btnPrint.addActionListener(e -> {
            String roleVal = getRoleFilterValue(comboRole.getSelectedIndex());
            String statusVal = getStatusFilterValue(comboStatus.getSelectedIndex());
            Map<String, Object> params = new HashMap<>();
            params.put("role_filter", roleVal);
            params.put("status_filter", statusVal);
            periodSelector.getSelectedPeriod().applyParameters(params);
            triggerReportViewer("/reports/members_report.jrxml", params);
        });

        btnPdf.addActionListener(e -> {
            String roleVal = getRoleFilterValue(comboRole.getSelectedIndex());
            String statusVal = getStatusFilterValue(comboStatus.getSelectedIndex());
            ReportPeriod period = periodSelector.getSelectedPeriod();
            Map<String, Object> params = new HashMap<>();
            params.put("role_filter", roleVal);
            params.put("status_filter", statusVal);
            period.applyParameters(params);
            triggerPdfDownload("/reports/members_report.jrxml", period.buildPdfFileName("laporan_anggota"), params);
        });

        return card;
    }

    private String getRoleFilterValue(int idx) {
        return switch (idx) {
            case 1 -> "Member";
            case 2 -> "Admin";
            default -> "All";
        };
    }

    private String getStatusFilterValue(int idx) {
        return switch (idx) {
            case 1 -> "Active";
            case 2 -> "Suspended";
            default -> "All";
        };
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  VISITORS STATISTICS REPORT CARD
    // ─────────────────────────────────────────────────────────────────────────
    private JPanel createVisitorsCard() {
        JPanel card = UIUtils.createCardPanel(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel cardHeader = new JPanel(new BorderLayout());
        cardHeader.setOpaque(false);
        JLabel lblTitle = new JLabel("Laporan Statistik Kunjungan");
        lblTitle.setFont(DesignSystem.displayFont(15f, Font.BOLD));
        lblTitle.setForeground(DesignSystem.PRIMARY);
        JLabel lblDesc = new JLabel("Grafik & rekap persentase latar belakang pengunjung berdasarkan periode.");
        lblDesc.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        lblDesc.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        cardHeader.add(lblTitle, BorderLayout.NORTH);
        cardHeader.add(lblDesc, BorderLayout.SOUTH);
        card.add(cardHeader, BorderLayout.NORTH);

        JPanel filterPanel = new JPanel(new GridBagLayout());
        filterPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.weightx = 1.0;

        PeriodSelector periodSelector = new PeriodSelector(ReportPeriod.Type.MONTH);
        periodSelector.attachTo(filterPanel, gbc, 0);

        card.add(filterPanel, BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionPanel.setOpaque(false);
        JButton btnPdf = new JButton("Unduh PDF");
        DesignSystem.applySecondaryButton(btnPdf);
        JButton btnPrint = new JButton("Cetak Laporan");
        DesignSystem.applyPrimaryButton(btnPrint);
        actionPanel.add(btnPdf);
        actionPanel.add(btnPrint);
        card.add(actionPanel, BorderLayout.SOUTH);

        btnPrint.addActionListener(e -> {
            Map<String, Object> params = new HashMap<>();
            periodSelector.getSelectedPeriod().applyParameters(params);
            triggerReportViewer("/reports/visitors_report.jrxml", params);
        });

        btnPdf.addActionListener(e -> {
            ReportPeriod period = periodSelector.getSelectedPeriod();
            Map<String, Object> params = new HashMap<>();
            period.applyParameters(params);
            triggerPdfDownload("/reports/visitors_report.jrxml", period.buildPdfFileName("laporan_kunjungan"), params);
        });

        return card;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  DISCUSSION ROOM BOOKINGS REPORT CARD
    // ─────────────────────────────────────────────────────────────────────────
    private JPanel createRoomBookingsCard() {
        JPanel card = UIUtils.createCardPanel(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel cardHeader = new JPanel(new BorderLayout());
        cardHeader.setOpaque(false);
        JLabel lblTitle = new JLabel("Laporan Penggunaan Ruang Diskusi");
        lblTitle.setFont(DesignSystem.displayFont(15f, Font.BOLD));
        lblTitle.setForeground(DesignSystem.PRIMARY);
        JLabel lblDesc = new JLabel("Rekap reservasi dan sesi pemakaian ruang diskusi.");
        lblDesc.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        lblDesc.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        cardHeader.add(lblTitle, BorderLayout.NORTH);
        cardHeader.add(lblDesc, BorderLayout.SOUTH);
        card.add(cardHeader, BorderLayout.NORTH);

        JPanel filterPanel = new JPanel(new GridBagLayout());
        filterPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.weightx = 1.0;

        JComboBox<String> comboStatus = new JComboBox<>(new String[]{
                "Semua Status", "Dipesan (Booked)", "Digunakan (In Use)", "Selesai (Completed)", "Dibatalkan (Cancelled)"
        });
        comboStatus.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
        UIUtils.addFormRow(filterPanel, gbc, "Status Reservasi:", comboStatus, 0);

        PeriodSelector periodSelector = new PeriodSelector(ReportPeriod.Type.ALL);
        periodSelector.attachTo(filterPanel, gbc, 1);
        card.add(filterPanel, BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionPanel.setOpaque(false);
        JButton btnPdf = new JButton("Unduh PDF");
        DesignSystem.applySecondaryButton(btnPdf);
        JButton btnPrint = new JButton("Cetak Laporan");
        DesignSystem.applyPrimaryButton(btnPrint);
        actionPanel.add(btnPdf);
        actionPanel.add(btnPrint);
        card.add(actionPanel, BorderLayout.SOUTH);

        btnPrint.addActionListener(e -> {
            Map<String, Object> params = new HashMap<>();
            params.put("status_filter", getRoomStatusFilterValue(comboStatus.getSelectedIndex()));
            periodSelector.getSelectedPeriod().applyParameters(params);
            triggerReportViewer("/reports/room_bookings_report.jrxml", params);
        });

        btnPdf.addActionListener(e -> {
            ReportPeriod period = periodSelector.getSelectedPeriod();
            Map<String, Object> params = new HashMap<>();
            params.put("status_filter", getRoomStatusFilterValue(comboStatus.getSelectedIndex()));
            period.applyParameters(params);
            triggerPdfDownload("/reports/room_bookings_report.jrxml", period.buildPdfFileName("laporan_ruang_diskusi"), params);
        });

        return card;
    }

    private String getRoomStatusFilterValue(int idx) {
        return switch (idx) {
            case 1 -> "Booked";
            case 2 -> "In Use";
            case 3 -> "Completed";
            case 4 -> "Cancelled";
            default -> "All";
        };
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  SwingWorker Thread Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private void applySignerParams(Map<String, Object> params) {
        String adminName = (loggedInUser != null && loggedInUser.getFullName() != null && !loggedInUser.getFullName().isBlank())
                ? loggedInUser.getFullName()
                : ReportGenerator.DEFAULT_ADMIN_NAME;
        params.putIfAbsent("admin_name", adminName);
        params.putIfAbsent("manager_name", ReportGenerator.DEFAULT_MANAGER_NAME);
    }

    private void triggerReportViewer(String jrxmlPath, Map<String, Object> params) {
        applySignerParams(params);
        // Show status dialog or glasspane if loading is slow
        JFrame parentFrame = (JFrame) SwingUtilities.getWindowAncestor(this);
        JDialog loadingDialog = new JDialog(parentFrame, "Menyiapkan Laporan", true);
        loadingDialog.getRootPane().registerKeyboardAction(
                e -> loadingDialog.dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
        loadingDialog.setLayout(new BorderLayout());
        loadingDialog.setSize(250, 100);
        loadingDialog.setLocationRelativeTo(parentFrame);
        JLabel lbl = new JLabel("Mengompilasi & mengisi data...", SwingConstants.CENTER);
        lbl.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        loadingDialog.add(lbl, BorderLayout.CENTER);

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                ReportGenerator.showReportViewer(jrxmlPath, params);
                return null;
            }

            @Override
            protected void done() {
                loadingDialog.dispose();
            }
        };

        worker.execute();
        loadingDialog.setVisible(true);
    }

    private void triggerPdfDownload(String jrxmlPath, String defaultFileName, Map<String, Object> params) {
        applySignerParams(params);
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Simpan Laporan PDF");
        fileChooser.setSelectedFile(new File(defaultFileName));
        fileChooser.setFileFilter(new FileNameExtensionFilter("Berkas PDF (*.pdf)", "pdf"));

        int userSelection = fileChooser.showSaveDialog(this);
        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File fileToSave = fileChooser.getSelectedFile();
            String destPath = fileToSave.getAbsolutePath();
            if (!destPath.toLowerCase().endsWith(".pdf")) {
                destPath += ".pdf";
            }

            final String finalDestPath = destPath;

            JFrame parentFrame = (JFrame) SwingUtilities.getWindowAncestor(this);
            JDialog loadingDialog = new JDialog(parentFrame, "Mengekspor PDF", true);
            loadingDialog.getRootPane().registerKeyboardAction(
                    e -> loadingDialog.dispose(),
                    KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW
            );
            loadingDialog.setLayout(new BorderLayout());
            loadingDialog.setSize(250, 100);
            loadingDialog.setLocationRelativeTo(parentFrame);
            JLabel lbl = new JLabel("Mengekspor berkas laporan...", SwingConstants.CENTER);
            lbl.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
            loadingDialog.add(lbl, BorderLayout.CENTER);

            SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
                @Override
                protected Boolean doInBackground() {
                    return ReportGenerator.generateReport(jrxmlPath, finalDestPath, params);
                }

                @Override
                protected void done() {
                    loadingDialog.dispose();
                    try {
                        boolean success = get();
                        if (success) {
                            JOptionPane.showMessageDialog(ReportsPanel.this, 
                                    "Laporan berhasil disimpan ke:\n" + finalDestPath, 
                                    "Ekspor Berhasil", 
                                    JOptionPane.INFORMATION_MESSAGE);
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(ReportsPanel.this, 
                                "Gagal mengekspor laporan: " + ex.getMessage(), 
                                "Kesalahan", 
                                JOptionPane.ERROR_MESSAGE);
                    }
                }
            };

            worker.execute();
            loadingDialog.setVisible(true);
        }
    }

    private static class PeriodSelector {
        private final JComboBox<ReportPeriod.Type> comboPeriodType;
        private final JPanel detailCardPanel;
        private final CardLayout detailCards;
        private final JSpinner daySpinner;
        private final JComboBox<String> comboMonth;
        private final JComboBox<Integer> comboMonthYear;
        private final JComboBox<Integer> comboOnlyYear;

        PeriodSelector(ReportPeriod.Type defaultType) {
            LocalDate now = LocalDate.now();
            comboPeriodType = new JComboBox<>(ReportPeriod.Type.values());
            comboPeriodType.setSelectedItem(defaultType);
            comboPeriodType.putClientProperty(FlatClientProperties.STYLE, "arc: 8");

            detailCards = new CardLayout();
            detailCardPanel = new JPanel(detailCards);
            detailCardPanel.setOpaque(false);

            JLabel lblAll = new JLabel("Seluruh data tanpa batas tanggal");
            lblAll.setFont(DesignSystem.bodyFont(12f, Font.ITALIC));
            lblAll.setForeground(DesignSystem.ON_SURFACE_VARIANT);
            JPanel allCard = new JPanel(new BorderLayout());
            allCard.setOpaque(false);
            allCard.add(lblAll, BorderLayout.CENTER);

            SpinnerDateModel dateModel = new SpinnerDateModel(new Date(), null, null, Calendar.DAY_OF_MONTH);
            daySpinner = new JSpinner(dateModel);
            daySpinner.setEditor(new JSpinner.DateEditor(daySpinner, "dd-MM-yyyy"));
            daySpinner.putClientProperty(FlatClientProperties.STYLE, "arc: 8");

            comboMonth = new JComboBox<>(ReportPeriod.MONTH_NAMES);
            comboMonth.setSelectedIndex(now.getMonthValue() - 1);
            comboMonth.putClientProperty(FlatClientProperties.STYLE, "arc: 8");

            Integer[] years = buildYearOptions(now.getYear());
            comboMonthYear = new JComboBox<>(years);
            comboMonthYear.setSelectedItem(now.getYear());
            comboMonthYear.putClientProperty(FlatClientProperties.STYLE, "arc: 8");

            JPanel monthCard = new JPanel(new GridBagLayout());
            monthCard.setOpaque(false);
            GridBagConstraints mgbc = new GridBagConstraints();
            mgbc.fill = GridBagConstraints.HORIZONTAL;
            mgbc.gridy = 0;
            mgbc.gridx = 0;
            mgbc.weightx = 0.62;
            mgbc.insets = new Insets(0, 0, 0, 6);
            monthCard.add(comboMonth, mgbc);
            mgbc.gridx = 1;
            mgbc.weightx = 0.38;
            mgbc.insets = new Insets(0, 0, 0, 0);
            monthCard.add(comboMonthYear, mgbc);

            comboOnlyYear = new JComboBox<>(years);
            comboOnlyYear.setSelectedItem(now.getYear());
            comboOnlyYear.putClientProperty(FlatClientProperties.STYLE, "arc: 8");

            detailCardPanel.add(allCard, ReportPeriod.Type.ALL.name());
            detailCardPanel.add(daySpinner, ReportPeriod.Type.DAY.name());
            detailCardPanel.add(monthCard, ReportPeriod.Type.MONTH.name());
            detailCardPanel.add(comboOnlyYear, ReportPeriod.Type.YEAR.name());

            comboPeriodType.addActionListener(e -> syncDetailCard());
            syncDetailCard();
        }

        void attachTo(JPanel filterPanel, GridBagConstraints gbc, int startRow) {
            UIUtils.addFormRow(filterPanel, gbc, "Rentang Durasi:", comboPeriodType, startRow);
            UIUtils.addFormRow(filterPanel, gbc, "Periode:", detailCardPanel, startRow + 1);
        }

        ReportPeriod getSelectedPeriod() {
            ReportPeriod.Type selected = (ReportPeriod.Type) comboPeriodType.getSelectedItem();
            if (selected == null) {
                selected = ReportPeriod.Type.ALL;
            }
            return switch (selected) {
                case ALL -> ReportPeriod.all();
                case DAY -> {
                    try {
                        daySpinner.commitEdit();
                    } catch (ParseException ignored) {}
                    Date value = (Date) daySpinner.getValue();
                    LocalDate picked = value.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                    yield ReportPeriod.forDay(picked);
                }
                case MONTH -> {
                    int month = comboMonth.getSelectedIndex() + 1;
                    Integer year = (Integer) comboMonthYear.getSelectedItem();
                    yield ReportPeriod.forMonth(month, year != null ? year : LocalDate.now().getYear());
                }
                case YEAR -> {
                    Integer year = (Integer) comboOnlyYear.getSelectedItem();
                    yield ReportPeriod.forYear(year != null ? year : LocalDate.now().getYear());
                }
            };
        }

        private void syncDetailCard() {
            ReportPeriod.Type selected = (ReportPeriod.Type) comboPeriodType.getSelectedItem();
            if (selected != null) {
                detailCards.show(detailCardPanel, selected.name());
            }
        }

        private static Integer[] buildYearOptions(int currentYear) {
            Integer[] years = new Integer[11];
            years[0] = currentYear + 1;
            for (int i = 1; i < years.length; i++) {
                years[i] = currentYear - (i - 1);
            }
            return years;
        }
    }

    public static class ChartUtils {
        public static ChartPanel createVisitorPieChart(DefaultPieDataset<String> dataset) {
            JFreeChart chart = ChartFactory.createPieChart("", dataset, true, true, false);
            chart.setBackgroundPaint(DesignSystem.SURFACE);

            @SuppressWarnings("unchecked")
            PiePlot<String> plot = (PiePlot<String>) chart.getPlot();
            plot.setBackgroundPaint(DesignSystem.SURFACE);
            plot.setOutlineVisible(false);
            plot.setShadowPaint(null);
            plot.setLabelFont(DesignSystem.bodyFont(11f, Font.PLAIN));
            plot.setLabelPaint(DesignSystem.ON_SURFACE);
            plot.setLabelBackgroundPaint(DesignSystem.SURFACE_CONTAINER_LOWEST);
            plot.setLabelOutlinePaint(DesignSystem.OUTLINE_VARIANT);
            plot.setLabelGenerator(new StandardPieSectionLabelGenerator(
                    "{0}: {1} ({2})", new DecimalFormat("0"), new DecimalFormat("0.0%")
            ));
            plot.setNoDataMessage("Belum ada data kunjungan pada bulan ini.");
            plot.setNoDataMessageFont(DesignSystem.bodyFont(13f, Font.ITALIC));
            plot.setNoDataMessagePaint(DesignSystem.ON_SURFACE_VARIANT);

            plot.setSectionPaint("Mahasiswa", DesignSystem.PRIMARY);
            plot.setSectionPaint("Peneliti", DesignSystem.TERTIARY);
            plot.setSectionPaint("Wartawan", new Color(0x006619));
            plot.setSectionPaint("Akademisi", new Color(0xb45309));
            plot.setSectionPaint("Umum", DesignSystem.SECONDARY);

            if (chart.getLegend() != null) {
                chart.getLegend().setBackgroundPaint(DesignSystem.SURFACE);
                chart.getLegend().setItemFont(DesignSystem.bodyFont(11f, Font.PLAIN));
                chart.getLegend().setItemPaint(DesignSystem.ON_SURFACE);
                chart.getLegend().setBorder(0, 0, 0, 0);
            }

            return buildChartPanel(chart);
        }

        private static ChartPanel buildChartPanel(JFreeChart chart) {
            ChartPanel chartPanel = new ChartPanel(chart);
            chartPanel.setPreferredSize(new Dimension(420, 290));
            chartPanel.setMinimumSize(new Dimension(280, 240));
            chartPanel.setMinimumDrawWidth(200);
            chartPanel.setMinimumDrawHeight(180);
            chartPanel.setMaximumDrawWidth(1200);
            chartPanel.setMaximumDrawHeight(800);
            chartPanel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
            chartPanel.setBackground(DesignSystem.SURFACE);
            chartPanel.setOpaque(false);
            return chartPanel;
        }
    }
}
