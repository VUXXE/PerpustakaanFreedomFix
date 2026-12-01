package com.kelompok1.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.kelompok1.model.RoomBooking;
import com.kelompok1.service.RoomBookingService;
import com.kelompok1.service.UserService;
import com.kelompok1.service.VisitService;
import com.kelompok1.ui.CameraQrScanner;
import com.kelompok1.ui.MemberAutocompleteHelper;
import com.kelompok1.ui.QrCodeHelper;
import com.kelompok1.util.DesignSystem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Admin Staff Control Desk for managing reservations, QR check-ins, and internal room blocks.
 */
public class DiscussionRoomPanel extends JPanel {

    private static final String[] START_SLOTS = {
            "08:00", "09:00", "10:00", "11:00", "12:00",
            "13:00", "14:00", "15:00", "16:00", "17:00"
    };
    private static final String[] END_SLOTS = {
            "09:00", "10:00", "11:00", "12:00", "13:00",
            "14:00", "15:00", "16:00", "17:00", "18:00"
    };

    private final RoomBookingService bookingService = new RoomBookingService();
    private final VisitService visitService = new VisitService();
    private final UserService userService = new UserService();

    // Tab 1: Schedule & Quick QR Check-In
    private JLabel lblRoomStatusBadge;
    private JLabel lblRoomStatusDetail;
    private JTextField txtCheckInInput;
    private JButton btnQuickCheckIn;
    private JButton btnToggleCamera;
    private JPanel cameraPreviewPanel;
    private volatile BufferedImage cameraFrame;
    private boolean cameraStarting = false;
    private final CameraQrScanner cameraScanner = new CameraQrScanner();
    private JLabel lblCheckInFeedback;
    private JComboBox<String> comboFilter;
    private JLabel lblTableTitle;
    private DefaultTableModel tableModel;
    private JTable bookingsTable;
    private JButton btnShowPass;
    private JButton btnStartUse;
    private JButton btnComplete;
    private JButton btnCancel;
    private List<RoomBooking> currentBookings = new ArrayList<>();
    private String currentSearchQuery = null;

    // Tab 2: Admin Reservation / Block Slot
    private JRadioButton rbMemberMode;
    private JRadioButton rbInternalMode;
    private JTextField txtMemberInput;
    private JLabel lblMemberPreview;
    private MemberAutocompleteHelper.Controller autocomplete;
    private JTextField txtDate;
    private JComboBox<String> comboInitialStatus;
    private JSpinner spinParticipants;
    private JTextField txtPurpose;
    private final List<AdminSlotButton> adminSlotButtons = new ArrayList<>();
    private List<RoomBooking> currentAdminDateBookings = new ArrayList<>();
    private LocalTime adminSelStart = null;
    private LocalTime adminSelEnd = null;
    private JLabel lblDayConflicts;
    private JLabel lblAdminFeedback;
    private JButton btnAdminReserve;

    public DiscussionRoomPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UIManager.getColor("Panel.background"));
        setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        initPanel();
        loadBookings();
        refreshDayConflicts();
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.DISPLAYABILITY_CHANGED) != 0 && !isDisplayable()) {
                stopCameraFeed();
            }
        });
    }

    private void initPanel() {
        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.X_AXIS));
        titlePanel.setOpaque(false);

        JLabel lblTitle = new JLabel("Ruang Diskusi (Kontrol Petugas)");
        lblTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +6");
        lblTitle.setForeground(DesignSystem.ON_SURFACE);

        JLabel lblSub = new JLabel("Check-in QR, manajemen jadwal, dan blokir/reservasi ruang oleh petugas");
        lblSub.setFont(DesignSystem.bodyFont(12f, Font.PLAIN));
        lblSub.setForeground(DesignSystem.ON_SURFACE_VARIANT);

        titlePanel.add(lblTitle);
        titlePanel.add(Box.createHorizontalStrut(10));
        titlePanel.add(lblSub);
        add(titlePanel, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(DesignSystem.bodyFont(13f, Font.BOLD));
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_HEIGHT, 36);

        tabs.addTab("Jadwal & Check-In", buildScheduleTab());
        tabs.addTab("Tandai / Reservasi Admin", buildAdminBookingTab());

        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildScheduleTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));

        // Left: Live Status + Quick QR Check-In & Camera Scanner Card
        JPanel checkInCard = UIUtils.createCardPanel(new BorderLayout(0, 12));
        checkInCard.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        checkInCard.setPreferredSize(new Dimension(360, 400));
        checkInCard.setMinimumSize(new Dimension(320, 200));

        JPanel statusBox = new JPanel();
        statusBox.setLayout(new BoxLayout(statusBox, BoxLayout.Y_AXIS));
        statusBox.setOpaque(false);

        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        statusRow.setOpaque(false);
        statusRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblRoomStatusBadge = new JLabel("Memeriksa status...");
        lblRoomStatusBadge.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
        lblRoomStatusBadge.setOpaque(true);
        lblRoomStatusBadge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        statusRow.add(lblRoomStatusBadge);

        lblRoomStatusDetail = new JLabel(" ");
        lblRoomStatusDetail.setFont(DesignSystem.bodyFont(12f, Font.PLAIN));
        lblRoomStatusDetail.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        lblRoomStatusDetail.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblRoomStatusDetail.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        statusBox.add(statusRow);
        statusBox.add(lblRoomStatusDetail);
        checkInCard.add(statusBox, BorderLayout.NORTH);

        JPanel scanControls = new JPanel();
        scanControls.setLayout(new BoxLayout(scanControls, BoxLayout.Y_AXIS));
        scanControls.setOpaque(false);

        JLabel lblScanTitle = new JLabel("Scan / Input Kode Reservasi atau Anggota");
        lblScanTitle.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
        lblScanTitle.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        lblScanTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtCheckInInput = UIUtils.createFormTextField("RSV-0001 atau MEM-0001...");
        txtCheckInInput.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        txtCheckInInput.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtCheckInInput.addActionListener(e -> performQuickCheckIn());

        JPanel scanButtons = new JPanel(new GridLayout(1, 2, 8, 0));
        scanButtons.setOpaque(false);
        scanButtons.setAlignmentX(Component.LEFT_ALIGNMENT);
        scanButtons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        btnToggleCamera = new JButton("Aktifkan Kamera QR");
        DesignSystem.applySecondaryButton(btnToggleCamera);
        btnToggleCamera.addActionListener(e -> toggleCameraFeed());

        btnQuickCheckIn = new JButton("Check-In QR");
        DesignSystem.applyPrimaryButton(btnQuickCheckIn);
        btnQuickCheckIn.addActionListener(e -> performQuickCheckIn());

        scanButtons.add(btnToggleCamera);
        scanButtons.add(btnQuickCheckIn);

        scanControls.add(lblScanTitle);
        scanControls.add(Box.createVerticalStrut(6));
        scanControls.add(txtCheckInInput);
        scanControls.add(Box.createVerticalStrut(8));
        scanControls.add(scanButtons);

        cameraPreviewPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0x18181B));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                BufferedImage frame = cameraFrame;
                if (frame != null) {
                    int w = getWidth();
                    int h = getHeight();
                    double scale = Math.min((double) w / frame.getWidth(), (double) h / frame.getHeight());
                    int dw = (int) (frame.getWidth() * scale);
                    int dh = (int) (frame.getHeight() * scale);
                    g2.drawImage(frame, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
                } else {
                    g2.setColor(Color.WHITE);
                    g2.setFont(DesignSystem.bodyFont(12f, Font.PLAIN));
                    String msg = cameraStarting ? "Menghubungkan kamera..." : "Arahkan QR ke kamera";
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2, getHeight() / 2);
                }
                g2.dispose();
            }
        };
        cameraPreviewPanel.setOpaque(false);
        cameraPreviewPanel.setPreferredSize(new Dimension(320, 220));
        cameraPreviewPanel.setVisible(false);

        JPanel scanCenter = new JPanel(new BorderLayout(0, 12));
        scanCenter.setOpaque(false);
        scanCenter.add(scanControls, BorderLayout.NORTH);
        scanCenter.add(cameraPreviewPanel, BorderLayout.CENTER);
        checkInCard.add(scanCenter, BorderLayout.CENTER);

        lblCheckInFeedback = new JLabel(" ");
        lblCheckInFeedback.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
        checkInCard.add(lblCheckInFeedback, BorderLayout.SOUTH);

        // Right: Schedule Table & Status Controls
        JPanel tableWrapper = new JPanel(new BorderLayout(0, 10));
        tableWrapper.setOpaque(false);
        tableWrapper.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));

        JPanel headerStack = new JPanel();
        headerStack.setLayout(new BoxLayout(headerStack, BoxLayout.Y_AXIS));
        headerStack.setOpaque(false);

        JPanel topHeaderRow = new JPanel(new BorderLayout(8, 0));
        topHeaderRow.setOpaque(false);
        topHeaderRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblTableTitle = new JLabel("Jadwal Ruang Diskusi (Memuat...)");
        lblTableTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +3");
        topHeaderRow.add(lblTableTitle, BorderLayout.WEST);

        JPanel filterControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterControls.setOpaque(false);
        comboFilter = new JComboBox<>(new String[]{"Mendatang (Aktif)", "Hari Ini", "Semua"});
        comboFilter.addActionListener(e -> loadBookings());

        JButton btnRefresh = new JButton("Refresh");
        DesignSystem.applySecondaryButton(btnRefresh);
        btnRefresh.addActionListener(e -> refreshAll());

        filterControls.add(new JLabel("Filter:"));
        filterControls.add(comboFilter);
        filterControls.add(btnRefresh);
        topHeaderRow.add(filterControls, BorderLayout.EAST);

        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actionRow.setOpaque(false);
        actionRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnShowPass = new JButton("Tanda Reservasi");
        DesignSystem.applySecondaryButton(btnShowPass);
        btnShowPass.setEnabled(false);
        btnShowPass.addActionListener(e -> showSelectedReservationPass());

        btnStartUse = new JButton("Mulai Pakai");
        DesignSystem.applySecondaryButton(btnStartUse);
        btnStartUse.setEnabled(false);
        btnStartUse.addActionListener(e -> updateSelectedStatus("In Use"));

        btnComplete = new JButton("Selesai");
        DesignSystem.applySecondaryButton(btnComplete);
        btnComplete.setEnabled(false);
        btnComplete.addActionListener(e -> updateSelectedStatus("Completed"));

        btnCancel = new JButton("Batalkan");
        DesignSystem.applyDangerButton(btnCancel);
        btnCancel.setEnabled(false);
        btnCancel.addActionListener(e -> updateSelectedStatus("Cancelled"));

        actionRow.add(btnShowPass);
        actionRow.add(btnStartUse);
        actionRow.add(btnComplete);
        actionRow.add(btnCancel);

        headerStack.add(topHeaderRow);
        headerStack.add(Box.createVerticalStrut(8));
        headerStack.add(actionRow);

        tableWrapper.add(headerStack, BorderLayout.NORTH);

        String[] cols = {"ID", "Tanggal", "Waktu", "Kode Anggota", "Pemesan", "Peserta", "Keperluan", "Status"};
        tableModel = new DefaultTableModel(new Object[][]{}, cols) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        bookingsTable = UIUtils.createStyledTable(new Object[][]{}, cols);
        bookingsTable.setModel(tableModel);
        bookingsTable.getColumnModel().getColumn(0).setMinWidth(0);
        bookingsTable.getColumnModel().getColumn(0).setMaxWidth(0);
        bookingsTable.getColumnModel().getColumn(0).setWidth(0);

        bookingsTable.getSelectionModel().addListSelectionListener(e -> {
            int row = bookingsTable.getSelectedRow();
            boolean valid = row >= 0 && row < currentBookings.size();
            String st = valid ? currentBookings.get(row).getStatus() : "";
            btnShowPass.setEnabled(valid);
            btnStartUse.setEnabled(valid && "Booked".equalsIgnoreCase(st));
            btnComplete.setEnabled(valid && ("Booked".equalsIgnoreCase(st) || "In Use".equalsIgnoreCase(st)));
            btnCancel.setEnabled(valid && ("Booked".equalsIgnoreCase(st) || "In Use".equalsIgnoreCase(st)));
        });
        bookingsTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && bookingsTable.getSelectedRow() >= 0) {
                    showSelectedReservationPass();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(bookingsTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        tableWrapper.add(scroll, BorderLayout.CENTER);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, checkInCard, tableWrapper);
        splitPane.setDividerLocation(360);
        splitPane.setResizeWeight(0.0);
        splitPane.setContinuousLayout(true);
        splitPane.setBorder(BorderFactory.createEmptyBorder());
        splitPane.setOpaque(false);
        panel.add(splitPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel buildAdminBookingTab() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));

        JPanel card = UIUtils.createCardPanel(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 6, 6, 6);

        // Row 0: Mode Selector
        JPanel modePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        modePanel.setOpaque(false);
        rbMemberMode = new JRadioButton("Atas Nama Anggota (Walk-In)", true);
        rbInternalMode = new JRadioButton("Blokir Internal / Kegiatan Perpustakaan");
        rbMemberMode.setFont(DesignSystem.bodyFont(12.5f, Font.BOLD));
        rbInternalMode.setFont(DesignSystem.bodyFont(12.5f, Font.BOLD));
        rbMemberMode.setOpaque(false);
        rbInternalMode.setOpaque(false);
        ButtonGroup modeGroup = new ButtonGroup();
        modeGroup.add(rbMemberMode);
        modeGroup.add(rbInternalMode);

        rbMemberMode.addActionListener(e -> toggleBookingMode());
        rbInternalMode.addActionListener(e -> toggleBookingMode());

        modePanel.add(rbMemberMode);
        modePanel.add(rbInternalMode);

        gbc.gridy = 0; gbc.gridx = 0; gbc.gridwidth = 4; gbc.weightx = 1.0;
        card.add(modePanel, gbc);

        // Row 1: Labels
        gbc.gridy = 1; gbc.gridwidth = 1;
        gbc.insets = new Insets(10, 6, 0, 6);
        gbc.gridx = 0; gbc.weightx = 0.40; card.add(fieldLabel("Kode / ID Anggota*"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.35; card.add(fieldLabel("Tanggal (YYYY-MM-DD)*"), gbc);
        gbc.gridx = 2; gbc.weightx = 0.25; card.add(fieldLabel("Status Awal"), gbc);

        // Row 2: Member + Date + Initial Status
        txtMemberInput = UIUtils.createFormTextField("Scan QR atau ketik Kode/Nama Anggota");
        int tfHeight = txtMemberInput.getPreferredSize().height;

        JPanel datePanel = new JPanel(new BorderLayout(4, 0));
        datePanel.setOpaque(false);
        txtDate = UIUtils.createFormTextField("YYYY-MM-DD");
        LocalDate defaultDate = LocalTime.now().isAfter(RoomBookingService.CLOSE_TIME)
                ? LocalDate.now().plusDays(1)
                : LocalDate.now();
        txtDate.setText(defaultDate.toString());
        txtDate.addActionListener(e -> refreshDayConflicts());

        JPanel quickDateBtns = new JPanel(new GridLayout(1, 2, 4, 0));
        quickDateBtns.setOpaque(false);
        JButton btnToday = new JButton("Hari Ini");
        btnToday.setFont(DesignSystem.bodyFont(10.5f, Font.BOLD));
        btnToday.addActionListener(e -> {
            txtDate.setText(LocalDate.now().toString());
            refreshDayConflicts();
        });
        JButton btnTomorrow = new JButton("Besok");
        btnTomorrow.setFont(DesignSystem.bodyFont(10.5f, Font.BOLD));
        btnTomorrow.addActionListener(e -> {
            txtDate.setText(LocalDate.now().plusDays(1).toString());
            refreshDayConflicts();
        });
        quickDateBtns.add(btnToday);
        quickDateBtns.add(btnTomorrow);
        datePanel.add(txtDate, BorderLayout.CENTER);
        datePanel.add(quickDateBtns, BorderLayout.EAST);

        comboInitialStatus = new JComboBox<>(new String[]{"Terjadwal (Booked)", "Langsung Dipakai (In Use)"});
        comboInitialStatus.setPreferredSize(new Dimension(180, tfHeight));

        gbc.gridy = 2;
        gbc.insets = new Insets(2, 6, 4, 6);
        gbc.gridx = 0; gbc.weightx = 0.40; card.add(txtMemberInput, gbc);
        gbc.gridx = 1; gbc.weightx = 0.35; card.add(datePanel, gbc);
        gbc.gridx = 2; gbc.weightx = 0.25; card.add(comboInitialStatus, gbc);

        // Row 3: Labels for Purpose, Participants, Action
        gbc.gridy = 3;
        gbc.insets = new Insets(10, 6, 0, 6);
        gbc.gridx = 0; gbc.weightx = 0.40; card.add(fieldLabel("Keperluan / Keterangan"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.35; card.add(fieldLabel("Jumlah Peserta (1–8)"), gbc);
        gbc.gridx = 2; gbc.weightx = 0.25; card.add(new JLabel(" "), gbc);

        // Row 4: Fields
        txtPurpose = UIUtils.createFormTextField("Contoh: Rapat kelompok / Kegiatan literasi");
        spinParticipants = new JSpinner(new SpinnerNumberModel(4, 1, RoomBooking.MAX_CAPACITY, 1));
        spinParticipants.setPreferredSize(new Dimension(90, tfHeight));

        btnAdminReserve = new JButton("Simpan Reservasi");
        DesignSystem.applyPrimaryButton(btnAdminReserve);
        btnAdminReserve.setPreferredSize(new Dimension(160, tfHeight));
        btnAdminReserve.setEnabled(false);
        btnAdminReserve.addActionListener(e -> performAdminBooking());

        gbc.gridy = 4;
        gbc.insets = new Insets(2, 6, 4, 6);
        gbc.gridx = 0; gbc.weightx = 0.40; card.add(txtPurpose, gbc);
        gbc.gridx = 1; gbc.weightx = 0.35; card.add(spinParticipants, gbc);
        gbc.gridx = 2; gbc.weightx = 0.25; card.add(btnAdminReserve, gbc);

        // Row 5: Member preview
        gbc.gridy = 5; gbc.gridx = 0; gbc.gridwidth = 3; gbc.weightx = 1.0;
        gbc.insets = new Insets(6, 6, 0, 6);
        lblMemberPreview = new JLabel("Siap menerima kode anggota pemesan.");
        lblMemberPreview.setFont(DesignSystem.bodyFont(11.5f, Font.PLAIN));
        lblMemberPreview.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        card.add(lblMemberPreview, gbc);

        // Row 6: Interactive Admin Timeline Strip (08:00–18:00)
        gbc.gridy = 6;
        gbc.insets = new Insets(10, 6, 4, 6);
        JPanel timelineWrapper = new JPanel(new BorderLayout(0, 6));
        timelineWrapper.setOpaque(false);

        JLabel lblTimelineHint = new JLabel("Pilih Slot Interaktif (klik jam mulai & jam selesai — bebas durasi, atau atur via dropdown):");
        lblTimelineHint.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
        lblTimelineHint.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        timelineWrapper.add(lblTimelineHint, BorderLayout.NORTH);

        JPanel timelineGrid = new JPanel(new GridLayout(2, 5, 8, 8));
        timelineGrid.setOpaque(false);
        LocalTime t = RoomBookingService.OPEN_TIME;
        while (t.isBefore(RoomBookingService.CLOSE_TIME)) {
            LocalTime sStart = t;
            LocalTime sEnd = t.plusHours(1);
            AdminSlotButton slotBtn = new AdminSlotButton(sStart, sEnd);
            slotBtn.addActionListener(e -> handleAdminSlotClick(sStart, sEnd));
            adminSlotButtons.add(slotBtn);
            timelineGrid.add(slotBtn);
            t = sEnd;
        }
        timelineWrapper.add(timelineGrid, BorderLayout.CENTER);

        lblDayConflicts = new JLabel("Memeriksa jadwal terisi pada tanggal dipilih...");
        lblDayConflicts.setFont(DesignSystem.bodyFont(11.5f, Font.PLAIN));
        lblDayConflicts.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        timelineWrapper.add(lblDayConflicts, BorderLayout.SOUTH);

        card.add(timelineWrapper, gbc);

        // Row 7: Feedback
        gbc.gridy = 7;
        lblAdminFeedback = new JLabel(" ");
        lblAdminFeedback.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        card.add(lblAdminFeedback, gbc);

        autocomplete = MemberAutocompleteHelper.attach(
                txtMemberInput, null, lblMemberPreview,
                visitService, userService, this::performAdminBooking
        );

        wrapper.add(card, BorderLayout.NORTH);
        return wrapper;
    }

    private void toggleBookingMode() {
        boolean internal = rbInternalMode.isSelected();
        txtMemberInput.setEnabled(!internal);
        if (internal) {
            lblMemberPreview.setText("Mode Blokir Internal: dicatat atas nama Perpustakaan / Admin.");
            if (txtPurpose.getText().isBlank()) {
                txtPurpose.setText("Kegiatan Internal Perpustakaan");
            }
        } else {
            lblMemberPreview.setText("Siap menerima kode anggota pemesan.");
            if ("Kegiatan Internal Perpustakaan".equals(txtPurpose.getText().trim())) {
                txtPurpose.setText("");
            }
        }
    }

    private JLabel fieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
        lbl.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        return lbl;
    }

    private void showSelectedReservationPass() {
        int row = bookingsTable.getSelectedRow();
        if (row < 0 || row >= currentBookings.size()) {
            return;
        }
        QrCodeHelper.showReservationPassDialog(this, currentBookings.get(row));
    }

    private void toggleCameraFeed() {
        if (cameraScanner.isRunning() || cameraStarting) {
            stopCameraFeed();
        } else {
            startCameraFeed();
        }
    }

    private void startCameraFeed() {
        if (cameraScanner.isRunning() || cameraStarting) {
            return;
        }
        cameraStarting = true;
        btnToggleCamera.setText("Matikan Kamera QR");
        cameraPreviewPanel.setVisible(true);
        cameraPreviewPanel.revalidate();
        cameraPreviewPanel.repaint();

        cameraScanner.start(
                frame -> {
                    cameraStarting = false;
                    cameraFrame = frame;
                    cameraPreviewPanel.repaint();
                },
                decodedText -> {
                    txtCheckInInput.setText(decodedText);
                    performQuickCheckIn();
                },
                errorMessage -> {
                    cameraStarting = false;
                    cameraFrame = null;
                    btnToggleCamera.setText("Aktifkan Kamera QR");
                    cameraPreviewPanel.setVisible(false);
                    cameraPreviewPanel.revalidate();
                    cameraPreviewPanel.repaint();
                    lblCheckInFeedback.setForeground(DesignSystem.ERROR);
                    lblCheckInFeedback.setText("<html>✕ " + errorMessage + "</html>");
                }
        );
    }

    private void stopCameraFeed() {
        cameraStarting = false;
        cameraScanner.stop();
        cameraFrame = null;
        if (btnToggleCamera != null) {
            btnToggleCamera.setText("Aktifkan Kamera QR");
        }
        if (cameraPreviewPanel != null) {
            cameraPreviewPanel.setVisible(false);
            cameraPreviewPanel.revalidate();
            cameraPreviewPanel.repaint();
        }
    }

    private void performQuickCheckIn() {
        String input = txtCheckInInput.getText().trim();
        btnQuickCheckIn.setEnabled(false);
        SwingWorker<RoomBookingService.BookingResult, Void> worker = new SwingWorker<>() {
            @Override
            protected RoomBookingService.BookingResult doInBackground() {
                return bookingService.checkInMemberToday(input);
            }

            @Override
            protected void done() {
                btnQuickCheckIn.setEnabled(true);
                try {
                    RoomBookingService.BookingResult res = get();
                    lblCheckInFeedback.setForeground(res.success ? DesignSystem.SUCCESS : DesignSystem.ERROR);
                    lblCheckInFeedback.setText("<html>" + (res.success ? "✓ " : "✕ ") + res.message + "</html>");
                    if (res.success) {
                        txtCheckInInput.setText("");
                        loadBookings();
                    }
                } catch (Exception ex) {
                    lblCheckInFeedback.setForeground(DesignSystem.ERROR);
                    lblCheckInFeedback.setText("<html>✕ Gagal memproses check-in: " + ex.getMessage() + "</html>");
                }
            }
        };
        worker.execute();
    }

    private void performAdminBooking() {
        boolean internal = rbInternalMode.isSelected();
        String memberInput = txtMemberInput.getText().trim();

        LocalDate date;
        try {
            date = LocalDate.parse(txtDate.getText().trim());
        } catch (DateTimeParseException ex) {
            lblAdminFeedback.setForeground(DesignSystem.ERROR);
            lblAdminFeedback.setText("Format tanggal harus YYYY-MM-DD.");
            return;
        }

        LocalTime start = adminSelStart;
        LocalTime end = adminSelEnd;
        if (start == null || end == null || !end.isAfter(start)) {
            lblAdminFeedback.setForeground(DesignSystem.ERROR);
            lblAdminFeedback.setText("Pilih slot waktu pada grid di bawah terlebih dahulu.");
            return;
        }
        int participants = (Integer) spinParticipants.getValue();
        String purpose = txtPurpose.getText().trim();
        String initialStatus = comboInitialStatus.getSelectedIndex() == 1 ? "In Use" : "Booked";

        btnAdminReserve.setEnabled(false);
        SwingWorker<RoomBookingService.BookingResult, Void> worker = new SwingWorker<>() {
            @Override
            protected RoomBookingService.BookingResult doInBackground() {
                return bookingService.createAdminBooking(
                        memberInput, internal, date, start, end, participants, purpose, initialStatus
                );
            }

            @Override
            protected void done() {
                btnAdminReserve.setEnabled(true);
                try {
                    RoomBookingService.BookingResult res = get();
                    if (res.success) {
                        lblAdminFeedback.setForeground(DesignSystem.SUCCESS);
                        lblAdminFeedback.setText(res.message);
                        if (!internal) {
                            autocomplete.clearInput("Siap menerima kode anggota pemesan.");
                        }
                        txtPurpose.setText("");
                        adminSelStart = null;
                        adminSelEnd = null;
                        loadBookings();
                        refreshDayConflicts();
                    } else {
                        lblAdminFeedback.setForeground(DesignSystem.ERROR);
                        lblAdminFeedback.setText(res.message);
                        btnAdminReserve.setEnabled(adminSelStart != null && adminSelEnd != null);
                    }
                } catch (Exception ex) {
                    lblAdminFeedback.setForeground(DesignSystem.ERROR);
                    lblAdminFeedback.setText("Gagal menyimpan reservasi: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void handleAdminSlotClick(LocalTime clickedStart, LocalTime clickedEnd) {
        if (RoomBookingService.findBlockingBooking(clickedStart, currentAdminDateBookings) != null) {
            return;
        }
        if (adminSelStart == null || adminSelEnd == null) {
            adminSelStart = clickedStart;
            adminSelEnd = clickedEnd;
        } else if (clickedStart.equals(adminSelStart) && clickedEnd.equals(adminSelEnd)) {
            adminSelStart = null;
            adminSelEnd = null;
        } else {
            LocalTime candStart = clickedStart.isBefore(adminSelStart) ? clickedStart : adminSelStart;
            LocalTime candEnd = clickedEnd.isAfter(adminSelEnd) ? clickedEnd : adminSelEnd;
            if (isAdminRangeFree(candStart, candEnd)) {
                adminSelStart = candStart;
                adminSelEnd = candEnd;
            } else {
                adminSelStart = clickedStart;
                adminSelEnd = clickedEnd;
            }
        }
        updateAdminSlotVisuals();
    }

    private boolean isAdminRangeFree(LocalTime start, LocalTime end) {
        LocalTime t = start;
        while (t.isBefore(end)) {
            if (RoomBookingService.findBlockingBooking(t, currentAdminDateBookings) != null) {
                return false;
            }
            t = t.plusHours(1);
        }
        return true;
    }

    private void updateAdminSlotVisuals() {
        for (AdminSlotButton btn : adminSlotButtons) {
            RoomBooking blocking = RoomBookingService.findBlockingBooking(btn.slotStart, currentAdminDateBookings);
            boolean selected = adminSelStart != null && adminSelEnd != null
                    && !btn.slotStart.isBefore(adminSelStart)
                    && btn.slotStart.isBefore(adminSelEnd)
                    && adminSelEnd.isAfter(adminSelStart);
            btn.updateState(blocking, selected);
        }
        if (btnAdminReserve != null) {
            btnAdminReserve.setEnabled(adminSelStart != null && adminSelEnd != null);
        }
    }

    public void refreshAll() {
        loadBookings();
        refreshDayConflicts();
    }

    private void refreshDayConflicts() {
        if (txtDate == null || lblDayConflicts == null) return;
        LocalDate date;
        try {
            date = LocalDate.parse(txtDate.getText().trim());
        } catch (DateTimeParseException ex) {
            lblDayConflicts.setText("Format tanggal tidak valid (gunakan YYYY-MM-DD).");
            return;
        }
        SwingWorker<List<RoomBooking>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<RoomBooking> doInBackground() {
                return bookingService.getActiveBookingsForDate(date);
            }

            @Override
            protected void done() {
                try {
                    currentAdminDateBookings = get();
                    updateAdminSlotVisuals();
                    if (currentAdminDateBookings.isEmpty()) {
                        lblDayConflicts.setForeground(DesignSystem.SUCCESS);
                        lblDayConflicts.setText("Jadwal pada " + date + ": Semua jam (08:00–18:00) tersedia.");
                    } else {
                        String summary = currentAdminDateBookings.stream()
                                .map(b -> b.getStartTime() + "–" + b.getEndTime() + " (" + b.getBookerName() + ")")
                                .collect(Collectors.joining(", "));
                        lblDayConflicts.setForeground(DesignSystem.PRIMARY);
                        lblDayConflicts.setText("Slot terisi pada " + date + ": " + summary);
                    }
                } catch (Exception ignored) {
                }
            }
        };
        worker.execute();
    }

    private void updateSelectedStatus(String newStatus) {
        int row = bookingsTable.getSelectedRow();
        if (row < 0 || row >= currentBookings.size()) return;
        int bookingId = currentBookings.get(row).getBookingId();
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() {
                return bookingService.updateStatus(bookingId, newStatus);
            }

            @Override
            protected void done() {
                loadBookings();
                refreshDayConflicts();
            }
        };
        worker.execute();
    }

    public void setSearchQuery(String query) {
        this.currentSearchQuery = (query == null || query.isBlank()) ? null : query.trim();
        loadBookings();
    }

    public void loadBookings() {
        lblTableTitle.setText("Jadwal Ruang Diskusi (Memuat...)");
        tableModel.setRowCount(0);
        btnShowPass.setEnabled(false);
        btnStartUse.setEnabled(false);
        btnComplete.setEnabled(false);
        btnCancel.setEnabled(false);

        int idx = comboFilter != null ? comboFilter.getSelectedIndex() : 0;
        String filter = switch (idx) {
            case 0 -> "Upcoming";
            case 1 -> "Today";
            default -> "All";
        };

        SwingWorker<ScheduleLoadResult, Void> worker = new SwingWorker<>() {
            @Override
            protected ScheduleLoadResult doInBackground() {
                List<RoomBooking> rows = bookingService.getBookings(filter, currentSearchQuery);
                RoomBookingService.RoomStatusSnapshot status = bookingService.getCurrentRoomStatus();
                return new ScheduleLoadResult(rows, status);
            }

            @Override
            protected void done() {
                try {
                    ScheduleLoadResult res = get();
                    currentBookings = res.rows;
                    updateStatusBadge(res.status);
                    for (RoomBooking b : currentBookings) {
                        tableModel.addRow(new Object[]{
                                b.getBookingId(),
                                b.getBookingDate(),
                                b.getStartTime() + " - " + b.getEndTime(),
                                b.getMemberCode() != null ? b.getMemberCode() : "-",
                                b.getBookerName(),
                                b.getParticipantCount() + " org",
                                b.getPurpose(),
                                RoomBookingService.formatStatusIndo(b.getStatus())
                        });
                    }
                    lblTableTitle.setText("Jadwal Ruang Diskusi (" + currentBookings.size() + " reservasi)");
                } catch (Exception ex) {
                    lblTableTitle.setText("Jadwal Ruang Diskusi (Gagal memuat data)");
                }
            }
        };
        worker.execute();
    }

    private void updateStatusBadge(RoomBookingService.RoomStatusSnapshot status) {
        if (status == null || lblRoomStatusBadge == null) return;
        lblRoomStatusBadge.setText(status.statusText);
        lblRoomStatusDetail.setText(status.detailText);
        if (status.occupiedNow) {
            lblRoomStatusBadge.setBackground(new Color(0xFDECEA));
            lblRoomStatusBadge.setForeground(DesignSystem.PRIMARY);
        } else if ("Di Luar Jam Layanan".equals(status.statusText)) {
            lblRoomStatusBadge.setBackground(new Color(0xECEEF1));
            lblRoomStatusBadge.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        } else {
            lblRoomStatusBadge.setBackground(new Color(0xE6F4EA));
            lblRoomStatusBadge.setForeground(DesignSystem.SUCCESS);
        }
    }

    private static class ScheduleLoadResult {
        final List<RoomBooking> rows;
        final RoomBookingService.RoomStatusSnapshot status;

        ScheduleLoadResult(List<RoomBooking> rows, RoomBookingService.RoomStatusSnapshot status) {
            this.rows = rows;
            this.status = status;
        }
    }

    private static class AdminSlotButton extends JButton {
        final LocalTime slotStart;
        final LocalTime slotEnd;

        AdminSlotButton(LocalTime slotStart, LocalTime slotEnd) {
            this.slotStart = slotStart;
            this.slotEnd = slotEnd;
            setFocusPainted(false);
            setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
            setPreferredSize(new Dimension(110, 48));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 1");
        }

        void updateState(RoomBooking blocking, boolean selected) {
            String range = String.format("%02d:00–%02d:00", slotStart.getHour(), slotEnd.getHour());
            if (blocking != null) {
                setEnabled(false);
                String shortName = blocking.getBookerName() != null ? blocking.getBookerName().split("\\s+")[0] : "Terisi";
                setText("<html><center>" + range + "<br><span style='font-size:9px;font-weight:normal'>" + shortName + "</span></center></html>");
                setBackground(new Color(0xF1F3F4));
                setForeground(new Color(0x9AA0A6));
                setToolTipText("Terisi oleh " + blocking.getBookerName() + " (" + blocking.getPurpose() + ")");
            } else if (selected) {
                setEnabled(true);
                setText("<html><center>" + range + "<br><span style='font-size:9px'>Dipilih ✓</span></center></html>");
                setBackground(DesignSystem.PRIMARY);
                setForeground(Color.WHITE);
                setToolTipText("Slot dipilih: " + range);
            } else {
                setEnabled(true);
                setText("<html><center>" + range + "<br><span style='font-size:9px;color:#006619'>Kosong</span></center></html>");
                setBackground(Color.WHITE);
                setForeground(DesignSystem.ON_SURFACE);
                setToolTipText("Klik untuk memilih " + range);
            }
        }
    }
}
