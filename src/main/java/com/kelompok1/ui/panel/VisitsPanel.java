package com.kelompok1.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.kelompok1.model.User;
import com.kelompok1.model.Visit;
import com.kelompok1.service.UserService;
import com.kelompok1.service.VisitService;
import com.kelompok1.util.DesignSystem;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.List;

/**
 * Daily Visitor Check-in (Pencatatan Kunjungan Harian) panel.
 * Allows scanning/entering a member ID/code to automatically log visit date,
 * check-in time, and visitor category.
 */
public class VisitsPanel extends JPanel {

    private final VisitService visitService;
    private final UserService userService;

    private JTextField txtMemberInput;
    private JComboBox<String> comboCategory;
    private JButton btnCheckIn;
    private JLabel lblFeedback;
    private JLabel lblMemberPreview;

    private JLabel lblKpiToday;
    private JLabel lblKpiMonth;
    private JLabel lblKpiTopCategory;

    private JComboBox<String> comboDateFilter;
    private JLabel visitsTitleLabel;
    private DefaultTableModel visitsTableModel;
    private JTable visitsTable;

    private int currentPage = 1;
    private final int pageSize = 15;
    private JButton btnPrevPage;
    private JButton btnNextPage;
    private JLabel lblPage;
    private String currentSearchQuery = null;

    private final Timer debounceTimer;
    private boolean suppressSuggest = false;

    public VisitsPanel() {
        this.visitService = new VisitService();
        this.userService = new UserService();
        this.debounceTimer = new Timer(150, null);
        this.debounceTimer.setRepeats(false);

        setLayout(new BorderLayout());
        setBackground(UIManager.getColor("Panel.background"));
        setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        initPanel();
        loadVisitsData();
    }

    private void initPanel() {
        // ─── 1. NORTH: CHECK-IN FORM + KPI STRIP ──────────────────────────
        JPanel northWrapper = new JPanel();
        northWrapper.setLayout(new BoxLayout(northWrapper, BoxLayout.Y_AXIS));
        northWrapper.setOpaque(false);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);
        formPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, DesignSystem.OUTLINE_VARIANT),
                BorderFactory.createEmptyBorder(6, 0, 14, 0)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(4, 6, 4, 6);

        // Title Row
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(0, 0, 4, 0);

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.X_AXIS));
        titlePanel.setOpaque(false);

        JLabel lblFormTitle = new JLabel("Pencatatan Kunjungan Harian (Visitor Check-in)");
        lblFormTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +4");
        lblFormTitle.setForeground(DesignSystem.ON_SURFACE);

        JLabel lblFormSub = new JLabel("(Scan atau masukkan ID/Kode Anggota untuk mencatat tanggal, jam masuk & kategori)");
        lblFormSub.setFont(DesignSystem.bodyFont(10f, Font.PLAIN));
        lblFormSub.setForeground(UIManager.getColor("Label.disabledForeground"));

        titlePanel.add(lblFormTitle);
        titlePanel.add(Box.createHorizontalStrut(8));
        titlePanel.add(lblFormSub);
        formPanel.add(titlePanel, gbc);

        // Labels Row
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.insets = new Insets(10, 6, 0, 6);

        gbc.gridx = 0;
        gbc.weightx = 0.50;
        JLabel lblInput = new JLabel("Scan / Input ID atau Kode Anggota*");
        lblInput.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
        lblInput.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        formPanel.add(lblInput, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.30;
        JLabel lblCat = new JLabel("Kategori Pengunjung");
        lblCat.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
        lblCat.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        formPanel.add(lblCat, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.20;
        formPanel.add(new JLabel(" "), gbc);

        // Fields Row
        txtMemberInput = UIUtils.createFormTextField("Scan kartu atau ketik Kode Anggota (misal: MEM-0001)...");
        int tfHeight = txtMemberInput.getPreferredSize().height;

        comboCategory = new JComboBox<>(User.VISITOR_CATEGORIES);
        comboCategory.setSelectedItem("Umum");
        comboCategory.putClientProperty(FlatClientProperties.STYLE, "arc: 8; padding: 6, 10, 6, 10");
        comboCategory.setPreferredSize(new Dimension(comboCategory.getPreferredSize().width, tfHeight));

        btnCheckIn = new JButton("Catat Kunjungan");
        DesignSystem.applyPrimaryButton(btnCheckIn);
        btnCheckIn.setPreferredSize(new Dimension(btnCheckIn.getPreferredSize().width, tfHeight));
        btnCheckIn.addActionListener(e -> performCheckIn());

        gbc.gridy = 2;
        gbc.insets = new Insets(2, 6, 4, 6);
        gbc.gridx = 0;
        gbc.weightx = 0.50;
        formPanel.add(txtMemberInput, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.30;
        formPanel.add(comboCategory, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.20;
        formPanel.add(btnCheckIn, gbc);

        // Preview & Feedback Row
        gbc.gridy = 3;
        gbc.gridx = 0;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(4, 6, 0, 6);
        lblMemberPreview = new JLabel("Siap menerima scan kartu anggota.");
        lblMemberPreview.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        lblMemberPreview.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        formPanel.add(lblMemberPreview, gbc);

        gbc.gridy = 4;
        gbc.insets = new Insets(4, 6, 0, 6);
        lblFeedback = new JLabel(" ");
        lblFeedback.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        formPanel.add(lblFeedback, gbc);

        setupMemberAutocomplete();

        northWrapper.add(formPanel);
        northWrapper.add(Box.createVerticalStrut(12));

        // Compact KPI Strip
        JPanel kpiGrid = new JPanel(new GridLayout(1, 3, 16, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

        JPanel cardToday = buildStatCard("KUNJUNGAN HARI INI", "0");
        lblKpiToday = (JLabel) cardToday.getClientProperty("valueLabel");

        JPanel cardMonth = buildStatCard("KUNJUNGAN BULAN INI", "0");
        lblKpiMonth = (JLabel) cardMonth.getClientProperty("valueLabel");

        JPanel cardTopCat = buildStatCard("KATEGORI TERBANYAK HARI INI", "-");
        lblKpiTopCategory = (JLabel) cardTopCat.getClientProperty("valueLabel");

        kpiGrid.add(cardToday);
        kpiGrid.add(cardMonth);
        kpiGrid.add(cardTopCat);
        northWrapper.add(kpiGrid);

        add(northWrapper, BorderLayout.NORTH);

        // ─── 2. CENTER: VISITS TABLE ──────────────────────────────────────
        JPanel centerWrapper = new JPanel(new BorderLayout());
        centerWrapper.setOpaque(false);
        centerWrapper.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));

        JPanel tableHeaderBar = new JPanel(new BorderLayout());
        tableHeaderBar.setOpaque(false);
        tableHeaderBar.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));

        visitsTitleLabel = new JLabel("Daftar Kunjungan Harian (Memuat...)");
        visitsTitleLabel.putClientProperty(FlatClientProperties.STYLE, "font: bold +4");
        tableHeaderBar.add(visitsTitleLabel, BorderLayout.WEST);

        JPanel filterBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterBox.setOpaque(false);
        JLabel lblFilter = new JLabel("Periode:");
        lblFilter.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblFilter.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        comboDateFilter = new JComboBox<>(new String[]{"Hari Ini", "Bulan Ini", "Semua"});
        comboDateFilter.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
        comboDateFilter.addActionListener(e -> {
            currentPage = 1;
            loadVisitsData();
        });
        filterBox.add(lblFilter);
        filterBox.add(comboDateFilter);
        tableHeaderBar.add(filterBox, BorderLayout.EAST);

        centerWrapper.add(tableHeaderBar, BorderLayout.NORTH);

        String[] cols = {"ID", "Tanggal", "Jam Masuk", "Kode Anggota", "Nama Pengunjung", "Kategori"};
        visitsTableModel = new DefaultTableModel(new Object[][]{}, cols) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        visitsTable = UIUtils.createStyledTable(new Object[][]{}, cols);
        visitsTable.setModel(visitsTableModel);
        visitsTable.getColumnModel().getColumn(0).setMinWidth(0);
        visitsTable.getColumnModel().getColumn(0).setMaxWidth(0);
        visitsTable.getColumnModel().getColumn(0).setWidth(0);

        JScrollPane tableScroll = new JScrollPane(visitsTable);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        centerWrapper.add(tableScroll, BorderLayout.CENTER);
        add(centerWrapper, BorderLayout.CENTER);

        // ─── 3. SOUTH: PAGINATION ─────────────────────────────────────────
        btnPrevPage = new JButton();
        btnNextPage = new JButton();
        lblPage = new JLabel("Halaman 1");

        btnPrevPage.addActionListener(e -> {
            if (currentPage > 1) {
                currentPage--;
                loadVisitsData();
            }
        });
        btnNextPage.addActionListener(e -> {
            currentPage++;
            loadVisitsData();
        });

        add(UIUtils.createPaginationPanel(btnPrevPage, btnNextPage, lblPage), BorderLayout.SOUTH);
    }

    private JPanel buildStatCard(String title, String initialValue) {
        JPanel card = UIUtils.createCardPanel(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(DesignSystem.bodyFont(10f, Font.BOLD));
        lblTitle.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        card.add(lblTitle, BorderLayout.NORTH);

        JLabel lblVal = new JLabel(initialValue);
        lblVal.setFont(DesignSystem.displayFont(20f, Font.BOLD));
        lblVal.setForeground(DesignSystem.ON_SURFACE);
        card.add(lblVal, BorderLayout.CENTER);

        card.putClientProperty("valueLabel", lblVal);
        return card;
    }

    private void setupMemberAutocomplete() {
        JPopupMenu suggestPopup = new JPopupMenu();
        JList<User> memberList = new JList<>();
        memberList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        memberList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof User u) {
                    lbl.setText(u.getFullName() + " (" + u.getMemberCode() + ") — " + u.getVisitorCategory());
                }
                lbl.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                return lbl;
            }
        });

        JScrollPane scroll = new JScrollPane(memberList) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(Math.max(300, txtMemberInput.getWidth()), Math.min(180, memberList.getPreferredSize().height + 4));
            }
        };
        scroll.setBorder(null);
        suggestPopup.add(scroll);

        Runnable applySelection = () -> {
            User selected = memberList.getSelectedValue();
            if (selected != null) {
                suppressSuggest = true;
                txtMemberInput.setText(selected.getMemberCode());
                suppressSuggest = false;
                comboCategory.setSelectedItem(selected.getVisitorCategory());
                lblMemberPreview.setText("Anggota terdeteksi: " + selected.getFullName() + " (" + selected.getMemberCode() + ") • Status: " + selected.getStatus());
                suggestPopup.setVisible(false);
            }
        };

        memberList.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                applySelection.run();
            }
        });

        memberList.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    applySelection.run();
                    performCheckIn();
                } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    suggestPopup.setVisible(false);
                    txtMemberInput.requestFocusInWindow();
                }
            }
        });

        txtMemberInput.addActionListener(e -> {
            suggestPopup.setVisible(false);
            performCheckIn();
        });

        txtMemberInput.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DOWN && suggestPopup.isVisible()) {
                    memberList.requestFocusInWindow();
                    if (memberList.getSelectedIndex() == -1 && memberList.getModel().getSize() > 0) {
                        memberList.setSelectedIndex(0);
                    }
                }
            }
        });

        txtMemberInput.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { onTextChanged(); }
            @Override public void removeUpdate(DocumentEvent e) { onTextChanged(); }
            @Override public void changedUpdate(DocumentEvent e) { onTextChanged(); }

            private void onTextChanged() {
                if (suppressSuggest) return;
                String text = txtMemberInput.getText().trim();
                debounceTimer.stop();
                for (var al : debounceTimer.getActionListeners()) {
                    debounceTimer.removeActionListener(al);
                }
                if (text.isEmpty()) {
                    suggestPopup.setVisible(false);
                    lblMemberPreview.setText("Siap menerima scan kartu anggota.");
                    return;
                }
                debounceTimer.addActionListener(ev -> {
                    SwingWorker<List<User>, Void> w = new SwingWorker<>() {
                        User exact;
                        @Override
                        protected List<User> doInBackground() {
                            exact = visitService.resolveMember(text);
                            return userService.searchUsers(text, 1, 8);
                        }
                        @Override
                        protected void done() {
                            try {
                                if (exact != null) {
                                    comboCategory.setSelectedItem(exact.getVisitorCategory());
                                    lblMemberPreview.setText("Anggota terdeteksi: " + exact.getFullName() + " (" + exact.getMemberCode() + ") • Kategori: " + exact.getVisitorCategory());
                                } else {
                                    lblMemberPreview.setText("Mencari anggota \"" + text + "\"...");
                                }
                                List<User> matches = get();
                                if (matches.isEmpty() || exact != null) {
                                    suggestPopup.setVisible(false);
                                } else {
                                    DefaultListModel<User> model = new DefaultListModel<>();
                                    matches.forEach(model::addElement);
                                    memberList.setModel(model);
                                    suggestPopup.show(txtMemberInput, 0, txtMemberInput.getHeight());
                                    txtMemberInput.requestFocusInWindow();
                                }
                            } catch (Exception ignored) {}
                        }
                    };
                    w.execute();
                });
                debounceTimer.start();
            }
        });
    }

    private void performCheckIn() {
        String input = txtMemberInput.getText().trim();
        String category = (String) comboCategory.getSelectedItem();

        if (input.isEmpty()) {
            lblFeedback.setForeground(DesignSystem.ERROR);
            lblFeedback.setText("Masukkan atau scan Kode/ID Anggota terlebih dahulu.");
            txtMemberInput.putClientProperty(FlatClientProperties.OUTLINE, "error");
            txtMemberInput.requestFocusInWindow();
            return;
        }
        txtMemberInput.putClientProperty(FlatClientProperties.OUTLINE, null);
        btnCheckIn.setEnabled(false);

        SwingWorker<VisitService.CheckInResult, Void> worker = new SwingWorker<>() {
            @Override
            protected VisitService.CheckInResult doInBackground() {
                return visitService.checkIn(input, category);
            }

            @Override
            protected void done() {
                btnCheckIn.setEnabled(true);
                try {
                    VisitService.CheckInResult res = get();
                    if (res.success) {
                        lblFeedback.setForeground(DesignSystem.SUCCESS);
                        lblFeedback.setText("✓ " + res.message);
                        suppressSuggest = true;
                        txtMemberInput.setText("");
                        suppressSuggest = false;
                        lblMemberPreview.setText("Siap menerima scan kartu anggota berikutnya.");
                        currentPage = 1;
                        loadVisitsData();
                    } else {
                        lblFeedback.setForeground(DesignSystem.ERROR);
                        lblFeedback.setText("✕ " + res.message);
                    }
                } catch (Exception ex) {
                    lblFeedback.setForeground(DesignSystem.ERROR);
                    lblFeedback.setText("Gagal mencatat kunjungan: " + ex.getMessage());
                }
                txtMemberInput.requestFocusInWindow();
            }
        };
        worker.execute();
    }

    public void setSearchQuery(String query) {
        this.currentSearchQuery = (query == null || query.isBlank()) ? null : query.trim();
        this.currentPage = 1;
        loadVisitsData();
    }

    private String getSelectedDateFilter() {
        int idx = comboDateFilter != null ? comboDateFilter.getSelectedIndex() : 0;
        return switch (idx) {
            case 0 -> "Today";
            case 1 -> "ThisMonth";
            default -> "All";
        };
    }

    public void loadVisitsData() {
        visitsTitleLabel.setText("Daftar Kunjungan Harian (Memuat...)");
        visitsTableModel.setRowCount(0);
        if (btnPrevPage != null) btnPrevPage.setEnabled(false);
        if (btnNextPage != null) btnNextPage.setEnabled(false);

        String dateFilter = getSelectedDateFilter();
        LocalDate now = LocalDate.now();

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            List<Visit> visits;
            int totalCount;
            int todayCount;
            int monthCount;
            String topCat;

            @Override
            protected Void doInBackground() {
                visits = visitService.getVisits(currentSearchQuery, dateFilter, currentPage, pageSize);
                totalCount = visitService.getVisitsCount(currentSearchQuery, dateFilter);
                todayCount = visitService.getTodayVisitsCount();
                monthCount = visitService.getMonthVisitsCount(now.getMonthValue(), now.getYear());
                topCat = visitService.getTopCategoryToday();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    for (Visit v : visits) {
                        visitsTableModel.addRow(new Object[]{
                                v.getVisitId(),
                                v.getVisitDate(),
                                v.getCheckInTime(),
                                v.getMemberCode() != null ? v.getMemberCode() : "-",
                                v.getVisitorName(),
                                v.getVisitorCategory()
                        });
                    }
                    lblKpiToday.setText(String.valueOf(todayCount));
                    lblKpiMonth.setText(String.valueOf(monthCount));
                    lblKpiTopCategory.setText(topCat);

                    int totalPages = Math.max(1, (int) Math.ceil((double) totalCount / pageSize));
                    lblPage.setText("Halaman " + currentPage + " dari " + totalPages);
                    btnPrevPage.setEnabled(currentPage > 1);
                    btnNextPage.setEnabled(currentPage < totalPages);
                    visitsTitleLabel.setText("Daftar Kunjungan Harian (" + totalCount + " data)");
                } catch (Exception ex) {
                    ex.printStackTrace();
                    visitsTitleLabel.setText("Daftar Kunjungan Harian (Gagal memuat data)");
                }
            }
        };
        worker.execute();
    }
}
