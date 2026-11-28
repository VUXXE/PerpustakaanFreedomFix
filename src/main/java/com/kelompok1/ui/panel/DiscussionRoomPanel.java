package com.kelompok1.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.kelompok1.model.RoomBooking;
import com.kelompok1.service.RoomBookingService;
import com.kelompok1.service.UserService;
import com.kelompok1.service.VisitService;
import com.kelompok1.ui.MemberAutocompleteHelper;
import com.kelompok1.util.DesignSystem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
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
    private JLabel lblCheckInFeedback;
    private JComboBox<String> comboFilter;
    private JLabel lblTableTitle;
    private DefaultTableModel tableModel;
    private JTable bookingsTable;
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
    private JComboBox<String> comboStartTime;
    private JComboBox<String> comboEndTime;
    private JComboBox<String> comboInitialStatus;
    private JSpinner spinParticipants;
    private JTextField txtPurpose;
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
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));

        // Top: Live Status + Quick QR Check-In Card
        JPanel checkInCard = UIUtils.createCardPanel(new BorderLayout(16, 8));
        checkInCard.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        statusRow.setOpaque(false);
        lblRoomStatusBadge = new JLabel("Memeriksa status...");
        lblRoomStatusBadge.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
        lblRoomStatusBadge.setOpaque(true);
        lblRoomStatusBadge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        lblRoomStatusBadge.putClientProperty(FlatClientProperties.STYLE, "arc: 10");

        lblRoomStatusDetail = new JLabel("");
        lblRoomStatusDetail.setFont(DesignSystem.bodyFont(12f, Font.PLAIN));
        lblRoomStatusDetail.setForeground(DesignSystem.ON_SURFACE_VARIANT);

        statusRow.add(lblRoomStatusBadge);
        statusRow.add(lblRoomStatusDetail);
        checkInCard.add(statusRow, BorderLayout.NORTH);

        JPanel scanRow = new JPanel(new BorderLayout(10, 0));
        scanRow.setOpaque(false);
        txtCheckInInput = UIUtils.createFormTextField("Scan QR / ketik Kode Anggota untuk Check-In hari ini (contoh: MEM-0001)");
        txtCheckInInput.addActionListener(e -> performQuickCheckIn());

        btnQuickCheckIn = new JButton("Check-In QR (Mulai Pakai)");
        DesignSystem.applyPrimaryButton(btnQuickCheckIn);
        btnQuickCheckIn.setPreferredSize(new Dimension(200, txtCheckInInput.getPreferredSize().height));
        btnQuickCheckIn.addActionListener(e -> performQuickCheckIn());

        scanRow.add(txtCheckInInput, BorderLayout.CENTER);
        scanRow.add(btnQuickCheckIn, BorderLayout.EAST);
        checkInCard.add(scanRow, BorderLayout.CENTER);

        lblCheckInFeedback = new JLabel(" ");
        lblCheckInFeedback.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
        checkInCard.add(lblCheckInFeedback, BorderLayout.SOUTH);

        panel.add(checkInCard, BorderLayout.NORTH);

        // Center: Schedule Table & Status Controls
        JPanel tableWrapper = new JPanel(new BorderLayout(0, 8));
        tableWrapper.setOpaque(false);

        JPanel headerBar = new JPanel(new BorderLayout());
        headerBar.setOpaque(false);

        lblTableTitle = new JLabel("Jadwal Ruang Diskusi (Memuat...)");
        lblTableTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +3");
        headerBar.add(lblTableTitle, BorderLayout.WEST);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightControls.setOpaque(false);
        comboFilter = new JComboBox<>(new String[]{"Hari Ini", "Mendatang", "Semua"});
        comboFilter.addActionListener(e -> loadBookings());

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

        rightControls.add(new JLabel("Filter:"));
        rightControls.add(comboFilter);
        rightControls.add(btnStartUse);
        rightControls.add(btnComplete);
        rightControls.add(btnCancel);
        headerBar.add(rightControls, BorderLayout.EAST);

        tableWrapper.add(headerBar, BorderLayout.NORTH);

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
            btnStartUse.setEnabled(valid && "Booked".equalsIgnoreCase(st));
            btnComplete.setEnabled(valid && ("Booked".equalsIgnoreCase(st) || "In Use".equalsIgnoreCase(st)));
            btnCancel.setEnabled(valid && ("Booked".equalsIgnoreCase(st) || "In Use".equalsIgnoreCase(st)));
        });

        JScrollPane scroll = new JScrollPane(bookingsTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        tableWrapper.add(scroll, BorderLayout.CENTER);
        panel.add(tableWrapper, BorderLayout.CENTER);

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
        gbc.gridx = 0; gbc.weightx = 0.35; card.add(fieldLabel("Kode / ID Anggota*"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25; card.add(fieldLabel("Tanggal (YYYY-MM-DD)*"), gbc);
        gbc.gridx = 2; gbc.weightx = 0.20; card.add(fieldLabel("Jam Mulai"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.20; card.add(fieldLabel("Jam Selesai"), gbc);

        // Row 2: Member + Date + Start + End
        txtMemberInput = UIUtils.createFormTextField("Scan QR atau ketik Kode/Nama Anggota");
        int tfHeight = txtMemberInput.getPreferredSize().height;

        JPanel datePanel = new JPanel(new BorderLayout(4, 0));
        datePanel.setOpaque(false);
        txtDate = UIUtils.createFormTextField("YYYY-MM-DD");
        txtDate.setText(LocalDate.now().toString());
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

        comboStartTime = new JComboBox<>(START_SLOTS);
        comboStartTime.setSelectedItem("09:00");
        comboStartTime.setPreferredSize(new Dimension(110, tfHeight));

        comboEndTime = new JComboBox<>(END_SLOTS);
        comboEndTime.setSelectedItem("11:00");
        comboEndTime.setPreferredSize(new Dimension(110, tfHeight));

        gbc.gridy = 2;
        gbc.insets = new Insets(2, 6, 4, 6);
        gbc.gridx = 0; gbc.weightx = 0.35; card.add(txtMemberInput, gbc);
        gbc.gridx = 1; gbc.weightx = 0.25; card.add(datePanel, gbc);
        gbc.gridx = 2; gbc.weightx = 0.20; card.add(comboStartTime, gbc);
        gbc.gridx = 3; gbc.weightx = 0.20; card.add(comboEndTime, gbc);

        // Row 3: Labels for Purpose, Participants, Initial Status
        gbc.gridy = 3;
        gbc.insets = new Insets(10, 6, 0, 6);
        gbc.gridx = 0; gbc.weightx = 0.35; card.add(fieldLabel("Keperluan / Keterangan"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25; card.add(fieldLabel("Status Awal"), gbc);
        gbc.gridx = 2; gbc.weightx = 0.20; card.add(fieldLabel("Peserta (1–8)"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.20; card.add(new JLabel(" "), gbc);

        // Row 4: Fields
        txtPurpose = UIUtils.createFormTextField("Contoh: Rapat kelompok / Kegiatan literasi");
        comboInitialStatus = new JComboBox<>(new String[]{"Terjadwal (Booked)", "Langsung Dipakai (In Use)"});
        comboInitialStatus.setPreferredSize(new Dimension(180, tfHeight));

        spinParticipants = new JSpinner(new SpinnerNumberModel(4, 1, RoomBooking.MAX_CAPACITY, 1));
        spinParticipants.setPreferredSize(new Dimension(90, tfHeight));

        btnAdminReserve = new JButton("Simpan Reservasi");
        DesignSystem.applyPrimaryButton(btnAdminReserve);
        btnAdminReserve.setPreferredSize(new Dimension(160, tfHeight));
        btnAdminReserve.addActionListener(e -> performAdminBooking());

        gbc.gridy = 4;
        gbc.insets = new Insets(2, 6, 4, 6);
        gbc.gridx = 0; gbc.weightx = 0.35; card.add(txtPurpose, gbc);
        gbc.gridx = 1; gbc.weightx = 0.25; card.add(comboInitialStatus, gbc);
        gbc.gridx = 2; gbc.weightx = 0.20; card.add(spinParticipants, gbc);
        gbc.gridx = 3; gbc.weightx = 0.20; card.add(btnAdminReserve, gbc);

        // Row 5: Member preview
        gbc.gridy = 5; gbc.gridx = 0; gbc.gridwidth = 4; gbc.weightx = 1.0;
        gbc.insets = new Insets(6, 6, 0, 6);
        lblMemberPreview = new JLabel("Siap menerima kode anggota pemesan.");
        lblMemberPreview.setFont(DesignSystem.bodyFont(11.5f, Font.PLAIN));
        lblMemberPreview.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        card.add(lblMemberPreview, gbc);

        // Row 6: Conflict summary on selected date
        gbc.gridy = 6;
        lblDayConflicts = new JLabel("Memeriksa jadwal terisi pada tanggal dipilih...");
        lblDayConflicts.setFont(DesignSystem.bodyFont(11.5f, Font.PLAIN));
        lblDayConflicts.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        card.add(lblDayConflicts, gbc);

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
                    lblCheckInFeedback.setText((res.success ? "✓ " : "✕ ") + res.message);
                    if (res.success) {
                        txtCheckInInput.setText("");
                        loadBookings();
                    }
                } catch (Exception ex) {
                    lblCheckInFeedback.setForeground(DesignSystem.ERROR);
                    lblCheckInFeedback.setText("✕ Gagal memproses check-in: " + ex.getMessage());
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
            lblAdminFeedback.setText("✕ Format tanggal harus YYYY-MM-DD.");
            return;
        }

        LocalTime start = LocalTime.parse((String) comboStartTime.getSelectedItem());
        LocalTime end = LocalTime.parse((String) comboEndTime.getSelectedItem());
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
                        lblAdminFeedback.setText("✓ " + res.message);
                        if (!internal) {
                            autocomplete.clearInput("Siap menerima kode anggota pemesan.");
                        }
                        txtPurpose.setText("");
                        loadBookings();
                        refreshDayConflicts();
                    } else {
                        lblAdminFeedback.setForeground(DesignSystem.ERROR);
                        lblAdminFeedback.setText("✕ " + res.message);
                    }
                } catch (Exception ex) {
                    lblAdminFeedback.setForeground(DesignSystem.ERROR);
                    lblAdminFeedback.setText("Gagal menyimpan reservasi: " + ex.getMessage());
                }
            }
        };
        worker.execute();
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
                    List<RoomBooking> list = get();
                    if (list.isEmpty()) {
                        lblDayConflicts.setForeground(DesignSystem.SUCCESS);
                        lblDayConflicts.setText("Jadwal pada " + date + ": Semua jam (08:00–18:00) tersedia.");
                    } else {
                        String summary = list.stream()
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
        btnStartUse.setEnabled(false);
        btnComplete.setEnabled(false);
        btnCancel.setEnabled(false);

        int idx = comboFilter != null ? comboFilter.getSelectedIndex() : 0;
        String filter = switch (idx) {
            case 0 -> "Today";
            case 1 -> "Upcoming";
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
}
