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
import java.util.List;

/**
 * Admin panel for managing reservations of the 8-person library discussion room.
 */
public class DiscussionRoomPanel extends JPanel {

    private final RoomBookingService bookingService = new RoomBookingService();
    private final VisitService visitService = new VisitService();
    private final UserService userService = new UserService();

    private RoomSlotPickerPanel slotPicker;
    private JTextField txtMemberInput;
    private JSpinner spinParticipants;
    private JTextField txtPurpose;
    private JButton btnBook;
    private JLabel lblMemberPreview;
    private JLabel lblFeedback;
    private MemberAutocompleteHelper.Controller autocomplete;

    private JComboBox<String> comboFilter;
    private JLabel lblTableTitle;
    private DefaultTableModel tableModel;
    private JTable bookingsTable;
    private JButton btnStartUse;
    private JButton btnComplete;
    private JButton btnCancel;
    private String currentSearchQuery = null;

    public DiscussionRoomPanel() {
        setLayout(new BorderLayout());
        setBackground(UIManager.getColor("Panel.background"));
        setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        initPanel();
        loadBookings();
    }

    private void initPanel() {
        // ─── NORTH: VISUAL SLOT PICKER + WALK-IN BOOKING FORM ───────────
        JPanel northContainer = new JPanel(new BorderLayout(0, 10));
        northContainer.setOpaque(false);
        northContainer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, DesignSystem.OUTLINE_VARIANT),
                BorderFactory.createEmptyBorder(4, 0, 14, 0)
        ));

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.X_AXIS));
        titlePanel.setOpaque(false);

        JLabel lblTitle = new JLabel("Reservasi Ruang Diskusi");
        lblTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +4");
        lblTitle.setForeground(DesignSystem.ON_SURFACE);

        JLabel lblSub = new JLabel("(Kapasitas maks. 8 orang • Pilih tanggal & slot jam, lalu scan/ketik Kode Anggota)");
        lblSub.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        lblSub.setForeground(DesignSystem.ON_SURFACE_VARIANT);

        titlePanel.add(lblTitle);
        titlePanel.add(Box.createHorizontalStrut(8));
        titlePanel.add(lblSub);
        northContainer.add(titlePanel, BorderLayout.NORTH);

        slotPicker = new RoomSlotPickerPanel(true);
        northContainer.add(slotPicker, BorderLayout.CENTER);

        // Walk-in member form strip
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 6, 0, 6);

        gbc.gridy = 0;
        gbc.gridx = 0; gbc.weightx = 0.35; formPanel.add(fieldLabel("Kode / ID Anggota Pemesan*"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.35; formPanel.add(fieldLabel("Keperluan / Topik Diskusi"), gbc);
        gbc.gridx = 2; gbc.weightx = 0.12; formPanel.add(fieldLabel("Peserta (Maks. 8)"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.18; formPanel.add(new JLabel(" "), gbc);

        txtMemberInput = UIUtils.createFormTextField("Scan QR atau ketik Kode/Nama Anggota");
        int tfHeight = txtMemberInput.getPreferredSize().height;

        txtPurpose = UIUtils.createFormTextField("Contoh: Rapat kelompok riset / diskusi skripsi");
        spinParticipants = new JSpinner(new SpinnerNumberModel(4, 1, RoomBooking.MAX_CAPACITY, 1));
        spinParticipants.setPreferredSize(new Dimension(85, tfHeight));

        btnBook = new JButton("Reservasi Ruang");
        DesignSystem.applyPrimaryButton(btnBook);
        btnBook.setPreferredSize(new Dimension(150, tfHeight));
        btnBook.setEnabled(false);
        btnBook.addActionListener(e -> performBooking());

        gbc.gridy = 1;
        gbc.insets = new Insets(2, 6, 4, 6);
        gbc.gridx = 0; gbc.weightx = 0.35; formPanel.add(txtMemberInput, gbc);
        gbc.gridx = 1; gbc.weightx = 0.35; formPanel.add(txtPurpose, gbc);
        gbc.gridx = 2; gbc.weightx = 0.12; formPanel.add(spinParticipants, gbc);
        gbc.gridx = 3; gbc.weightx = 0.18; formPanel.add(btnBook, gbc);

        gbc.gridy = 2; gbc.gridx = 0; gbc.gridwidth = 4; gbc.weightx = 1.0;
        gbc.insets = new Insets(2, 6, 0, 6);
        lblMemberPreview = new JLabel("Siap menerima kode anggota pemesan.");
        lblMemberPreview.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        lblMemberPreview.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        formPanel.add(lblMemberPreview, gbc);

        gbc.gridy = 3;
        lblFeedback = new JLabel(" ");
        lblFeedback.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        formPanel.add(lblFeedback, gbc);

        slotPicker.setSelectionListener((date, start, end) -> btnBook.setEnabled(date != null && start != null && end != null));

        autocomplete = MemberAutocompleteHelper.attach(
                txtMemberInput, null, lblMemberPreview,
                visitService, userService, this::performBooking
        );

        northContainer.add(formPanel, BorderLayout.SOUTH);
        add(northContainer, BorderLayout.NORTH);

        // ─── CENTER: BOOKINGS TABLE ──────────────────────────────────────
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setOpaque(false);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));

        JPanel headerBar = new JPanel(new BorderLayout());
        headerBar.setOpaque(false);
        headerBar.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));

        lblTableTitle = new JLabel("Jadwal Ruang Diskusi (Memuat...)");
        lblTableTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +4");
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

        centerPanel.add(headerBar, BorderLayout.NORTH);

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
            boolean hasSel = row != -1;
            String st = hasSel ? String.valueOf(tableModel.getValueAt(row, 7)) : "";
            btnStartUse.setEnabled(hasSel && "Booked".equalsIgnoreCase(st));
            btnComplete.setEnabled(hasSel && ("Booked".equalsIgnoreCase(st) || "In Use".equalsIgnoreCase(st)));
            btnCancel.setEnabled(hasSel && ("Booked".equalsIgnoreCase(st) || "In Use".equalsIgnoreCase(st)));
        });

        JScrollPane scroll = new JScrollPane(bookingsTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        centerPanel.add(scroll, BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);
    }

    private JLabel fieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
        lbl.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        return lbl;
    }

    private void performBooking() {
        LocalDate date = slotPicker.getSelectedDate();
        LocalTime start = slotPicker.getSelectedStart();
        LocalTime end = slotPicker.getSelectedEnd();
        if (date == null || start == null || end == null) {
            lblFeedback.setForeground(DesignSystem.ERROR);
            lblFeedback.setText("✕ Pilih slot waktu pada jadwal di atas terlebih dahulu.");
            return;
        }

        String memberInput = txtMemberInput.getText().trim();
        int participants = (Integer) spinParticipants.getValue();
        String purpose = txtPurpose.getText().trim();

        btnBook.setEnabled(false);
        SwingWorker<RoomBookingService.BookingResult, Void> worker = new SwingWorker<>() {
            @Override
            protected RoomBookingService.BookingResult doInBackground() {
                return bookingService.createBooking(memberInput, date, start, end, participants, purpose);
            }

            @Override
            protected void done() {
                try {
                    RoomBookingService.BookingResult res = get();
                    if (res.success) {
                        lblFeedback.setForeground(DesignSystem.SUCCESS);
                        lblFeedback.setText("✓ " + res.message);
                        autocomplete.clearInput("Siap menerima kode anggota pemesan.");
                        txtPurpose.setText("");
                        slotPicker.clearSelection();
                        loadBookings();
                    } else {
                        lblFeedback.setForeground(DesignSystem.ERROR);
                        lblFeedback.setText("✕ " + res.message);
                        btnBook.setEnabled(true);
                        slotPicker.refreshAvailability();
                    }
                } catch (Exception ex) {
                    lblFeedback.setForeground(DesignSystem.ERROR);
                    lblFeedback.setText("Gagal menyimpan reservasi: " + ex.getMessage());
                    btnBook.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private void updateSelectedStatus(String newStatus) {
        int row = bookingsTable.getSelectedRow();
        if (row == -1) return;
        int bookingId = (Integer) tableModel.getValueAt(row, 0);
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() {
                return bookingService.updateStatus(bookingId, newStatus);
            }

            @Override
            protected void done() {
                loadBookings();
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

        if (slotPicker != null) {
            slotPicker.refreshAvailability();
        }

        int idx = comboFilter != null ? comboFilter.getSelectedIndex() : 0;
        String filter = switch (idx) {
            case 0 -> "Today";
            case 1 -> "Upcoming";
            default -> "All";
        };

        SwingWorker<List<RoomBooking>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<RoomBooking> doInBackground() {
                return bookingService.getBookings(filter, currentSearchQuery);
            }

            @Override
            protected void done() {
                try {
                    List<RoomBooking> rows = get();
                    for (RoomBooking b : rows) {
                        tableModel.addRow(new Object[]{
                                b.getBookingId(),
                                b.getBookingDate(),
                                b.getStartTime() + " - " + b.getEndTime(),
                                b.getMemberCode() != null ? b.getMemberCode() : "-",
                                b.getBookerName(),
                                b.getParticipantCount() + " org",
                                b.getPurpose(),
                                b.getStatus()
                        });
                    }
                    lblTableTitle.setText("Jadwal Ruang Diskusi (" + rows.size() + " reservasi)");
                } catch (Exception ex) {
                    lblTableTitle.setText("Jadwal Ruang Diskusi (Gagal memuat data)");
                }
            }
        };
        worker.execute();
    }
}
