package com.kelompok1.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.kelompok1.model.Book;
import com.kelompok1.model.DailyStats;
import com.kelompok1.report.ReportGenerator;
import com.kelompok1.service.BookService;
import com.kelompok1.service.TransactionService;
import com.kelompok1.service.VisitService;
import com.kelompok1.util.DesignSystem;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Modern dashboard panel for generating system reports and viewing analytics charts.
 */
public class ReportsPanel extends JPanel {

    private final BookService bookService;
    private final TransactionService transactionService;
    private final VisitService visitService;
    private JPanel analyticsContentPanel;
    private JTabbedPane tabbedPane;

    private static final String[] MONTH_NAMES = {
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    };

    public ReportsPanel() {
        this.bookService = new BookService();
        this.transactionService = new TransactionService();
        this.visitService = new VisitService();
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
        mainGrid.add(createTransactionsCard());
        mainGrid.add(createFinesCard());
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
        analyticsContentPanel = new ScrollableGridPanel(0, 2, 20, 20);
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
            List<DailyStats> stats;
            List<Book> topBooks;
            Map<String, Integer> visitorBreakdown;

            @Override
            protected Void doInBackground() {
                stats = transactionService.getCheckoutStats();
                topBooks = bookService.getTopBooks(5);
                visitorBreakdown = visitService.getMonthlyCategoryBreakdown(currentMonth, currentYear);
                return null;
            }

            @Override
            protected void done() {
                analyticsContentPanel.removeAll();
                try {
                    // Line Chart
                    DefaultCategoryDataset lineDataset = new DefaultCategoryDataset();
                    for (DailyStats s : stats) {
                        lineDataset.addValue(s.borrowed, "Buku Dipinjam", s.date);
                        lineDataset.addValue(s.returned, "Buku Dikembalikan", s.date);
                    }
                    ChartPanel lineChartPanel = ChartUtils.createCirculationLineChart(lineDataset, "Tren Sirkulasi 7 Hari Terakhir");

                    JPanel lineCard = UIUtils.createCardPanel(new BorderLayout());
                    lineCard.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
                    JLabel lblLineTitle = new JLabel("Tren Sirkulasi 7 Hari Terakhir");
                    lblLineTitle.setFont(DesignSystem.displayFont(15f, Font.BOLD));
                    lblLineTitle.setBorder(BorderFactory.createEmptyBorder(0, 0, 15, 0));
                    lineCard.add(lblLineTitle, BorderLayout.NORTH);
                    lineCard.add(lineChartPanel, BorderLayout.CENTER);
                    analyticsContentPanel.add(lineCard);

                    // Bar Chart
                    DefaultCategoryDataset barDataset = new DefaultCategoryDataset();
                    for (Book b : topBooks) {
                        // Use a shorter title for the bar chart
                        String shortTitle = b.getTitle();
                        if (shortTitle.length() > 25) {
                            shortTitle = shortTitle.substring(0, 25) + "...";
                        }
                        barDataset.addValue(b.getCheckoutCount(), "Dipinjam", shortTitle);
                    }
                    ChartPanel barChartPanel = ChartUtils.createTopBooksBarChart(barDataset, "5 Buku Terlaris");

                    JPanel barCard = UIUtils.createCardPanel(new BorderLayout());
                    barCard.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
                    JLabel lblBarTitle = new JLabel("5 Buku Paling Sering Dipinjam");
                    lblBarTitle.setFont(DesignSystem.displayFont(15f, Font.BOLD));
                    lblBarTitle.setBorder(BorderFactory.createEmptyBorder(0, 0, 15, 0));
                    barCard.add(lblBarTitle, BorderLayout.NORTH);
                    barCard.add(barChartPanel, BorderLayout.CENTER);
                    analyticsContentPanel.add(barCard);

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
                    String monthLabel = MONTH_NAMES[currentMonth - 1] + " " + currentYear;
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
        gbc.insets = new Insets(8, 0, 8, 0);
        gbc.weightx = 1.0;

        JComboBox<String> comboStock = new JComboBox<>(new String[]{"Semua Buku", "Tersedia saja (> 0)", "Habis/Kosong saja (= 0)"});
        comboStock.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
        UIUtils.addFormRow(filterPanel, gbc, "Status Stok:", comboStock, 0);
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
            triggerReportViewer("/reports/books_report.jrxml", params);
        });

        btnPdf.addActionListener(e -> {
            String filter = getBooksFilterValue(comboStock.getSelectedIndex());
            Map<String, Object> params = new HashMap<>();
            params.put("status_filter", filter);
            triggerPdfDownload("/reports/books_report.jrxml", "laporan_buku.pdf", params);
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
        gbc.insets = new Insets(4, 0, 4, 0);
        gbc.weightx = 1.0;

        JComboBox<String> comboRole = new JComboBox<>(new String[]{"Semua Peran", "Anggota (Member)", "Admin"});
        comboRole.putClientProperty(FlatClientProperties.STYLE, "arc: 8");

        JComboBox<String> comboStatus = new JComboBox<>(new String[]{"Semua Status", "Aktif", "Ditangguhkan"});
        comboStatus.putClientProperty(FlatClientProperties.STYLE, "arc: 8");

        UIUtils.addFormRow(filterPanel, gbc, "Peran Akun:", comboRole, 0);
        UIUtils.addFormRow(filterPanel, gbc, "Status Akun:", comboStatus, 1);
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
            triggerReportViewer("/reports/members_report.jrxml", params);
        });

        btnPdf.addActionListener(e -> {
            String roleVal = getRoleFilterValue(comboRole.getSelectedIndex());
            String statusVal = getStatusFilterValue(comboStatus.getSelectedIndex());
            Map<String, Object> params = new HashMap<>();
            params.put("role_filter", roleVal);
            params.put("status_filter", statusVal);
            triggerPdfDownload("/reports/members_report.jrxml", "laporan_anggota.pdf", params);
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
    //  TRANSACTIONS REPORT CARD
    // ─────────────────────────────────────────────────────────────────────────
    private JPanel createTransactionsCard() {
        JPanel card = UIUtils.createCardPanel(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Header
        JPanel cardHeader = new JPanel(new BorderLayout());
        cardHeader.setOpaque(false);
        JLabel lblTitle = new JLabel("Laporan Transaksi Sirkulasi");
        lblTitle.setFont(DesignSystem.displayFont(15f, Font.BOLD));
        lblTitle.setForeground(DesignSystem.PRIMARY);
        JLabel lblDesc = new JLabel("Catatan sirkulasi peminjaman, pengembalian, dan kehilangan.");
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
        gbc.insets = new Insets(8, 0, 8, 0);
        gbc.weightx = 1.0;

        JComboBox<String> comboTx = new JComboBox<>(new String[]{"Semua Transaksi", "Aktif (Dipinjam)", "Selesai (Dikembalikan)", "Buku Hilang"});
        comboTx.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
        UIUtils.addFormRow(filterPanel, gbc, "Status Transaksi:", comboTx, 0);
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
            String filter = getTxFilterValue(comboTx.getSelectedIndex());
            Map<String, Object> params = new HashMap<>();
            params.put("status_filter", filter);
            triggerReportViewer("/reports/transactions_report.jrxml", params);
        });

        btnPdf.addActionListener(e -> {
            String filter = getTxFilterValue(comboTx.getSelectedIndex());
            Map<String, Object> params = new HashMap<>();
            params.put("status_filter", filter);
            triggerPdfDownload("/reports/transactions_report.jrxml", "laporan_sirkulasi.pdf", params);
        });

        return card;
    }

    private String getTxFilterValue(int idx) {
        return switch (idx) {
            case 1 -> "Issued";
            case 2 -> "Returned";
            case 3 -> "Lost";
            default -> "All";
        };
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  FINES REPORT CARD
    // ─────────────────────────────────────────────────────────────────────────
    private JPanel createFinesCard() {
        JPanel card = UIUtils.createCardPanel(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Header
        JPanel cardHeader = new JPanel(new BorderLayout());
        cardHeader.setOpaque(false);
        JLabel lblTitle = new JLabel("Laporan Keuangan Denda");
        lblTitle.setFont(DesignSystem.displayFont(15f, Font.BOLD));
        lblTitle.setForeground(DesignSystem.PRIMARY);
        JLabel lblDesc = new JLabel("Rekapitulasi denda keterlambatan pengembalian buku.");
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
        gbc.insets = new Insets(8, 0, 8, 0);
        gbc.weightx = 1.0;

        JComboBox<String> comboFines = new JComboBox<>(new String[]{"Semua Denda", "Lunas", "Belum Lunas (Unpaid)"});
        comboFines.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
        UIUtils.addFormRow(filterPanel, gbc, "Status Bayar:", comboFines, 0);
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
            String filter = getFinesFilterValue(comboFines.getSelectedIndex());
            Map<String, Object> params = new HashMap<>();
            params.put("status_filter", filter);
            triggerReportViewer("/reports/fines_report.jrxml", params);
        });

        btnPdf.addActionListener(e -> {
            String filter = getFinesFilterValue(comboFines.getSelectedIndex());
            Map<String, Object> params = new HashMap<>();
            params.put("status_filter", filter);
            triggerPdfDownload("/reports/fines_report.jrxml", "laporan_denda.pdf", params);
        });

        return card;
    }

    private String getFinesFilterValue(int idx) {
        return switch (idx) {
            case 1 -> "Paid";
            case 2 -> "Unpaid";
            default -> "All";
        };
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  VISITORS MONTHLY STATISTICS REPORT CARD
    // ─────────────────────────────────────────────────────────────────────────
    private JPanel createVisitorsCard() {
        JPanel card = UIUtils.createCardPanel(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel cardHeader = new JPanel(new BorderLayout());
        cardHeader.setOpaque(false);
        JLabel lblTitle = new JLabel("Laporan Statistik Kunjungan");
        lblTitle.setFont(DesignSystem.displayFont(15f, Font.BOLD));
        lblTitle.setForeground(DesignSystem.PRIMARY);
        JLabel lblDesc = new JLabel("Grafik & rekap persentase latar belakang pengunjung per bulan.");
        lblDesc.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        lblDesc.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        cardHeader.add(lblTitle, BorderLayout.NORTH);
        cardHeader.add(lblDesc, BorderLayout.SOUTH);
        card.add(cardHeader, BorderLayout.NORTH);

        JPanel filterPanel = new JPanel(new GridBagLayout());
        filterPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 8, 0);
        gbc.weightx = 1.0;

        LocalDate now = LocalDate.now();
        JComboBox<String> comboMonth = new JComboBox<>(MONTH_NAMES);
        comboMonth.setSelectedIndex(now.getMonthValue() - 1);
        comboMonth.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
        UIUtils.addFormRow(filterPanel, gbc, "Bulan:", comboMonth, 0);

        Integer[] years = new Integer[5];
        for (int i = 0; i < 5; i++) {
            years[i] = now.getYear() - i;
        }
        JComboBox<Integer> comboYear = new JComboBox<>(years);
        comboYear.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
        UIUtils.addFormRow(filterPanel, gbc, "Tahun:", comboYear, 1);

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
            int month = comboMonth.getSelectedIndex() + 1;
            int year = (Integer) comboYear.getSelectedItem();
            Map<String, Object> params = new HashMap<>();
            params.put("report_month", month);
            params.put("report_year", year);
            params.put("month_label", MONTH_NAMES[month - 1] + " " + year);
            triggerReportViewer("/reports/visitors_report.jrxml", params);
        });

        btnPdf.addActionListener(e -> {
            int month = comboMonth.getSelectedIndex() + 1;
            int year = (Integer) comboYear.getSelectedItem();
            Map<String, Object> params = new HashMap<>();
            params.put("report_month", month);
            params.put("report_year", year);
            params.put("month_label", MONTH_NAMES[month - 1] + " " + year);
            String filename = String.format("laporan_kunjungan_%04d_%02d.pdf", year, month);
            triggerPdfDownload("/reports/visitors_report.jrxml", filename, params);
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
        gbc.insets = new Insets(8, 0, 8, 0);
        gbc.weightx = 1.0;

        JComboBox<String> comboStatus = new JComboBox<>(new String[]{
                "Semua Status", "Dipesan (Booked)", "Digunakan (In Use)", "Selesai (Completed)", "Dibatalkan (Cancelled)"
        });
        comboStatus.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
        UIUtils.addFormRow(filterPanel, gbc, "Status Reservasi:", comboStatus, 0);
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
            triggerReportViewer("/reports/room_bookings_report.jrxml", params);
        });

        btnPdf.addActionListener(e -> {
            Map<String, Object> params = new HashMap<>();
            params.put("status_filter", getRoomStatusFilterValue(comboStatus.getSelectedIndex()));
            triggerPdfDownload("/reports/room_bookings_report.jrxml", "laporan_ruang_diskusi.pdf", params);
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

    private void triggerReportViewer(String jrxmlPath, Map<String, Object> params) {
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

    public static class ChartUtils {
        public static ChartPanel createTopBooksBarChart(DefaultCategoryDataset dataset, String title) {
            JFreeChart chart = ChartFactory.createBarChart(
                    "",
                    "Buku",
                    "Jumlah Peminjaman",
                    dataset,
                    PlotOrientation.HORIZONTAL,
                    false,
                    true,
                    false
            );
            applyModernTheme(chart);

            CategoryPlot plot = chart.getCategoryPlot();
            plot.setNoDataMessage("Belum ada data buku terlaris.");
            plot.getDomainAxis().setMaximumCategoryLabelWidthRatio(0.35f);
            configureCountAxis(plot, dataset);

            BarRenderer renderer = (BarRenderer) plot.getRenderer();
            renderer.setSeriesPaint(0, DesignSystem.PRIMARY);
            renderer.setShadowVisible(false);
            renderer.setBarPainter(new org.jfree.chart.renderer.category.StandardBarPainter());
            renderer.setMaximumBarWidth(0.5);

            return buildChartPanel(chart);
        }

        public static ChartPanel createCirculationLineChart(DefaultCategoryDataset dataset, String title) {
            JFreeChart chart = ChartFactory.createLineChart(
                    "",
                    "Tanggal",
                    "Jumlah",
                    dataset,
                    PlotOrientation.VERTICAL,
                    true,
                    true,
                    false
            );
            applyModernTheme(chart);

            CategoryPlot plot = chart.getCategoryPlot();
            plot.setNoDataMessage("Belum ada aktivitas sirkulasi dalam 7 hari terakhir.");
            configureCountAxis(plot, dataset);

            LineAndShapeRenderer renderer = (LineAndShapeRenderer) plot.getRenderer();
            renderer.setSeriesPaint(0, DesignSystem.PRIMARY);
            renderer.setSeriesStroke(0, new BasicStroke(2.5f));
            renderer.setSeriesShapesVisible(0, true);

            renderer.setSeriesPaint(1, DesignSystem.TERTIARY);
            renderer.setSeriesStroke(1, new BasicStroke(2.5f));
            renderer.setSeriesShapesVisible(1, true);

            return buildChartPanel(chart);
        }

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

        private static void configureCountAxis(CategoryPlot plot, DefaultCategoryDataset dataset) {
            if (!(plot.getRangeAxis() instanceof NumberAxis rangeAxis)) {
                return;
            }
            rangeAxis.setStandardTickUnits(NumberAxis.createIntegerTickUnits());
            rangeAxis.setAutoRangeIncludesZero(true);
            rangeAxis.setLowerMargin(0.0);
            rangeAxis.setUpperMargin(0.15);

            double maxVal = 0.0;
            if (dataset != null) {
                for (int r = 0; r < dataset.getRowCount(); r++) {
                    for (int c = 0; c < dataset.getColumnCount(); c++) {
                        Number val = dataset.getValue(r, c);
                        if (val != null && val.doubleValue() > maxVal) {
                            maxVal = val.doubleValue();
                        }
                    }
                }
            }
            if (maxVal < 5.0) {
                rangeAxis.setRange(0.0, 5.0);
            } else {
                rangeAxis.setAutoRange(true);
            }
        }

        private static void applyModernTheme(JFreeChart chart) {
            chart.setBackgroundPaint(DesignSystem.SURFACE);

            CategoryPlot plot = chart.getCategoryPlot();
            plot.setBackgroundPaint(DesignSystem.SURFACE);
            plot.setOutlineVisible(false);
            plot.setNoDataMessageFont(DesignSystem.bodyFont(13f, Font.ITALIC));
            plot.setNoDataMessagePaint(DesignSystem.ON_SURFACE_VARIANT);

            plot.setDomainGridlinesVisible(true);
            plot.setDomainGridlinePaint(DesignSystem.OUTLINE_VARIANT);
            plot.setRangeGridlinesVisible(true);
            plot.setRangeGridlinePaint(DesignSystem.OUTLINE_VARIANT);

            Font axisFont = DesignSystem.bodyFont(11f, Font.PLAIN);
            Color axisColor = DesignSystem.ON_SURFACE_VARIANT;

            plot.getDomainAxis().setTickLabelFont(axisFont);
            plot.getDomainAxis().setTickLabelPaint(axisColor);
            plot.getDomainAxis().setLabelFont(axisFont);
            plot.getDomainAxis().setLabelPaint(axisColor);
            plot.getDomainAxis().setAxisLinePaint(DesignSystem.OUTLINE_VARIANT);

            plot.getRangeAxis().setTickLabelFont(axisFont);
            plot.getRangeAxis().setTickLabelPaint(axisColor);
            plot.getRangeAxis().setLabelFont(axisFont);
            plot.getRangeAxis().setLabelPaint(axisColor);
            plot.getRangeAxis().setAxisLinePaint(DesignSystem.OUTLINE_VARIANT);

            if (chart.getLegend() != null) {
                chart.getLegend().setBackgroundPaint(DesignSystem.SURFACE);
                chart.getLegend().setItemFont(axisFont);
                chart.getLegend().setItemPaint(DesignSystem.ON_SURFACE);
                chart.getLegend().setBorder(0, 0, 0, 0);
            }
        }
    }
}
