package com.kelompok1.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.kelompok1.model.RoomBooking;
import com.kelompok1.model.User;
import com.kelompok1.service.RoomBookingService;
import com.kelompok1.util.DesignSystem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Self-service discussion room reservation panel for logged-in members.
 */
public class MemberRoomBookingPanel extends JPanel {

    private final User loggedInUser;
    private final RoomBookingService bookingService = new RoomBookingService();

    private RoomSlotPickerPanel slotPicker;
    private JSpinner spinParticipants;
    private JTextField txtPurpose;
    private JButton btnReserve;
    private JLabel lblFeedback;

    private JLabel lblMyBookingsTitle;
    private DefaultTableModel myTableModel;
    private JTable myBookingsTable;
    private JButton btnCancelBooking;
    private List<RoomBooking> currentMyBookings = new ArrayList<>();

    public MemberRoomBookingPanel(User loggedInUser) {
        this.loggedInUser = loggedInUser;
        setLayout(new BorderLayout(0, 16));
        setBackground(DesignSystem.SURFACE);
        setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));
        initUI();
        refreshData();
    }

    private void initUI() {
        // ─── NORTH: HEADER + VISUAL SLOT PICKER + CONFIRM FORM ──────────
        JPanel topContainer = new JPanel(new BorderLayout(0, 12));
        topContainer.setOpaque(false);

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);
        JLabel lblTitle = new JLabel("Reservasi Ruang Diskusi");
        lblTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +6");
        lblTitle.setForeground(DesignSystem.ON_SURFACE);

        JLabel lblSub = new JLabel("Kapasitas maksimal 8 orang • Maks. "
                + RoomBookingService.MAX_DURATION_HOURS + " jam/sesi • Maks. "
                + RoomBookingService.MAX_ACTIVE_BOOKINGS_PER_MEMBER + " reservasi aktif");
        lblSub.setFont(DesignSystem.bodyFont(12f, Font.PLAIN));
        lblSub.setForeground(DesignSystem.ON_SURFACE_VARIANT);

        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);
        titleStack.add(lblTitle);
        titleStack.add(Box.createVerticalStrut(2));
        titleStack.add(lblSub);
        headerPanel.add(titleStack, BorderLayout.WEST);

        String memberCode = loggedInUser.getMemberCode() != null ? loggedInUser.getMemberCode() : "-";
        JLabel lblMemberBadge = new JLabel("Pemesan: " + loggedInUser.getFullName() + " (" + memberCode + ")");
        lblMemberBadge.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblMemberBadge.setForeground(DesignSystem.PRIMARY);
        lblMemberBadge.setOpaque(true);
        lblMemberBadge.setBackground(new Color(0xFDECEA));
        lblMemberBadge.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        lblMemberBadge.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        headerPanel.add(lblMemberBadge, BorderLayout.EAST);

        topContainer.add(headerPanel, BorderLayout.NORTH);

        // Card holding slot picker + detail inputs
        JPanel bookingCard = UIUtils.createCardPanel(new BorderLayout(0, 14));
        bookingCard.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        slotPicker = new RoomSlotPickerPanel(false);
        bookingCard.add(slotPicker, BorderLayout.CENTER);

        // Bottom form strip inside card
        JPanel formStrip = new JPanel(new GridBagLayout());
        formStrip.setOpaque(false);
        formStrip.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, DesignSystem.OUTLINE_VARIANT),
                BorderFactory.createEmptyBorder(12, 0, 0, 0)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(2, 6, 2, 6);

        gbc.gridy = 0;
        gbc.gridx = 0; gbc.weightx = 0.55; formStrip.add(fieldLabel("Keperluan / Topik Diskusi"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.15; formStrip.add(fieldLabel("Jumlah Peserta (1–8)"), gbc);
        gbc.gridx = 2; gbc.weightx = 0.30; formStrip.add(new JLabel(" "), gbc);

        txtPurpose = UIUtils.createFormTextField("Contoh: Diskusi kelompok / skripsi / rapat");
        int tfHeight = txtPurpose.getPreferredSize().height;

        spinParticipants = new JSpinner(new SpinnerNumberModel(4, 1, RoomBooking.MAX_CAPACITY, 1));
        spinParticipants.setPreferredSize(new Dimension(100, tfHeight));

        btnReserve = new JButton("Reservasi Ruang");
        DesignSystem.applyPrimaryButton(btnReserve);
        btnReserve.setPreferredSize(new Dimension(170, tfHeight));
        btnReserve.setEnabled(false);
        btnReserve.addActionListener(e -> performMemberBooking());

        gbc.gridy = 1;
        gbc.gridx = 0; gbc.weightx = 0.55; formStrip.add(txtPurpose, gbc);
        gbc.gridx = 1; gbc.weightx = 0.15; formStrip.add(spinParticipants, gbc);
        gbc.gridx = 2; gbc.weightx = 0.30; formStrip.add(btnReserve, gbc);

        // Quick-fill purpose tags + feedback
        JPanel tagRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        tagRow.setOpaque(false);
        JLabel lblQuick = new JLabel("Pilih cepat:");
        lblQuick.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        lblQuick.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        tagRow.add(lblQuick);
        for (String tag : new String[]{"Diskusi Kelompok", "Tugas / Skripsi", "Rapat Organisasi", "Belajar Bersama"}) {
            JButton btnTag = new JButton(tag);
            btnTag.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
            btnTag.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnTag.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 2, 8, 2, 8");
            btnTag.addActionListener(e -> txtPurpose.setText(tag));
            tagRow.add(btnTag);
        }

        gbc.gridy = 2; gbc.gridx = 0; gbc.gridwidth = 3; gbc.weightx = 1.0;
        gbc.insets = new Insets(6, 6, 2, 6);
        formStrip.add(tagRow, gbc);

        lblFeedback = new JLabel(" ");
        lblFeedback.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        gbc.gridy = 3;
        gbc.insets = new Insets(4, 6, 0, 6);
        formStrip.add(lblFeedback, gbc);

        slotPicker.setSelectionListener((date, start, end) -> btnReserve.setEnabled(date != null && start != null && end != null));

        bookingCard.add(formStrip, BorderLayout.SOUTH);
        topContainer.add(bookingCard, BorderLayout.CENTER);
        add(topContainer, BorderLayout.NORTH);

        // ─── CENTER: MY BOOKINGS TABLE ──────────────────────────────────
        JPanel tablePanel = new JPanel(new BorderLayout(0, 8));
        tablePanel.setOpaque(false);

        JPanel tableHeader = new JPanel(new BorderLayout());
        tableHeader.setOpaque(false);
        lblMyBookingsTitle = new JLabel("Reservasi Saya");
        lblMyBookingsTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +3");
        tableHeader.add(lblMyBookingsTitle, BorderLayout.WEST);

        btnCancelBooking = new JButton("Batalkan Reservasi");
        DesignSystem.applyDangerButton(btnCancelBooking);
        btnCancelBooking.setEnabled(false);
        btnCancelBooking.addActionListener(e -> cancelSelectedBooking());
        tableHeader.add(btnCancelBooking, BorderLayout.EAST);

        tablePanel.add(tableHeader, BorderLayout.NORTH);

        String[] cols = {"ID", "Tanggal", "Waktu", "Peserta", "Keperluan", "Status"};
        myTableModel = new DefaultTableModel(new Object[][]{}, cols) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        myBookingsTable = UIUtils.createStyledTable(new Object[][]{}, cols);
        myBookingsTable.setModel(myTableModel);
        myBookingsTable.getColumnModel().getColumn(0).setMinWidth(0);
        myBookingsTable.getColumnModel().getColumn(0).setMaxWidth(0);
        myBookingsTable.getColumnModel().getColumn(0).setWidth(0);

        myBookingsTable.getSelectionModel().addListSelectionListener(e -> {
            int row = myBookingsTable.getSelectedRow();
            boolean canCancel = false;
            if (row >= 0 && row < currentMyBookings.size()) {
                RoomBooking b = currentMyBookings.get(row);
                canCancel = "Booked".equalsIgnoreCase(b.getStatus());
            }
            btnCancelBooking.setEnabled(canCancel);
        });

        JScrollPane scroll = new JScrollPane(myBookingsTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        tablePanel.add(scroll, BorderLayout.CENTER);
        add(tablePanel, BorderLayout.CENTER);
    }

    private JLabel fieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
        lbl.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        return lbl;
    }

    private void performMemberBooking() {
        LocalDate date = slotPicker.getSelectedDate();
        LocalTime start = slotPicker.getSelectedStart();
        LocalTime end = slotPicker.getSelectedEnd();
        if (date == null || start == null || end == null) {
            lblFeedback.setForeground(DesignSystem.ERROR);
            lblFeedback.setText("✕ Pilih slot waktu terlebih dahulu.");
            return;
        }

        int participants = (Integer) spinParticipants.getValue();
        String purpose = txtPurpose.getText().trim();

        btnReserve.setEnabled(false);
        SwingWorker<RoomBookingService.BookingResult, Void> worker = new SwingWorker<>() {
            @Override
            protected RoomBookingService.BookingResult doInBackground() {
                return bookingService.createMemberBooking(loggedInUser, date, start, end, participants, purpose);
            }

            @Override
            protected void done() {
                try {
                    RoomBookingService.BookingResult res = get();
                    if (res.success) {
                        lblFeedback.setForeground(DesignSystem.SUCCESS);
                        lblFeedback.setText("✓ " + res.message + " — Tunjukkan ID Card QR saat tiba di ruang diskusi.");
                        txtPurpose.setText("");
                        slotPicker.clearSelection();
                        refreshData();
                    } else {
                        lblFeedback.setForeground(DesignSystem.ERROR);
                        lblFeedback.setText("✕ " + res.message);
                        slotPicker.refreshAvailability();
                    }
                } catch (Exception ex) {
                    lblFeedback.setForeground(DesignSystem.ERROR);
                    lblFeedback.setText("Gagal menyimpan reservasi: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void cancelSelectedBooking() {
        int row = myBookingsTable.getSelectedRow();
        if (row < 0 || row >= currentMyBookings.size()) return;
        RoomBooking target = currentMyBookings.get(row);
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Batalkan reservasi pada " + target.getBookingDate() + " (" + target.getStartTime() + "–" + target.getEndTime() + ")?",
                "Konfirmasi Pembatalan",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        btnCancelBooking.setEnabled(false);
        SwingWorker<RoomBookingService.BookingResult, Void> worker = new SwingWorker<>() {
            @Override
            protected RoomBookingService.BookingResult doInBackground() {
                return bookingService.cancelMemberBooking(target.getBookingId(), loggedInUser.getUserId());
            }

            @Override
            protected void done() {
                try {
                    RoomBookingService.BookingResult res = get();
                    lblFeedback.setForeground(res.success ? DesignSystem.SUCCESS : DesignSystem.ERROR);
                    lblFeedback.setText((res.success ? "✓ " : "✕ ") + res.message);
                } catch (Exception ignored) {
                }
                refreshData();
            }
        };
        worker.execute();
    }

    public void refreshData() {
        if (slotPicker != null) {
            slotPicker.refreshAvailability();
        }
        loadMyBookings();
    }

    private void loadMyBookings() {
        lblMyBookingsTitle.setText("Reservasi Saya (Memuat...)");
        myTableModel.setRowCount(0);
        btnCancelBooking.setEnabled(false);

        SwingWorker<List<RoomBooking>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<RoomBooking> doInBackground() {
                return bookingService.getBookingsByUser(loggedInUser.getUserId());
            }

            @Override
            protected void done() {
                try {
                    currentMyBookings = get();
                    for (RoomBooking b : currentMyBookings) {
                        myTableModel.addRow(new Object[]{
                                b.getBookingId(),
                                b.getBookingDate(),
                                b.getStartTime() + " – " + b.getEndTime(),
                                b.getParticipantCount() + " org",
                                b.getPurpose(),
                                RoomBookingService.formatStatusIndo(b.getStatus())
                        });
                    }
                    lblMyBookingsTitle.setText("Reservasi Saya (" + currentMyBookings.size() + ")");
                } catch (Exception ex) {
                    lblMyBookingsTitle.setText("Reservasi Saya (Gagal memuat)");
                }
            }
        };
        worker.execute();
    }
}
