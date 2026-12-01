package com.kelompok1.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.kelompok1.model.RoomBooking;
import com.kelompok1.model.User;
import com.kelompok1.service.RoomBookingService;
import com.kelompok1.ui.QrCodeHelper;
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

    private JTabbedPane tabs;
    private RoomSlotPickerPanel slotPicker;
    private JSpinner spinParticipants;
    private JComboBox<String> comboPurpose;
    private JButton btnReserve;
    private JLabel lblFeedback;

    private DefaultTableModel myTableModel;
    private JTable myBookingsTable;
    private JButton btnShowPass;
    private JButton btnCancelBooking;
    private List<RoomBooking> currentMyBookings = new ArrayList<>();

    public MemberRoomBookingPanel(User loggedInUser) {
        this.loggedInUser = loggedInUser;
        setLayout(new BorderLayout(0, 16));
        setBackground(DesignSystem.SURFACE);
        setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));
        initUI();
        refreshData();
    }

    private void initUI() {
        // ─── HEADER ──────────────────────────────────────────────────────
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);

        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);

        JLabel lblTitle = new JLabel("Ruang Diskusi");
        lblTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +8");
        lblTitle.setForeground(DesignSystem.ON_SURFACE);

        JLabel lblSub = new JLabel("Kapasitas 8 orang • Maks. "
                + RoomBookingService.MAX_DURATION_HOURS + " jam/sesi • Maks. "
                + RoomBookingService.MAX_ACTIVE_BOOKINGS_PER_MEMBER + " reservasi aktif");
        lblSub.setFont(DesignSystem.bodyFont(12.5f, Font.PLAIN));
        lblSub.setForeground(DesignSystem.ON_SURFACE_VARIANT);

        titleStack.add(lblTitle);
        titleStack.add(Box.createVerticalStrut(4));
        titleStack.add(lblSub);
        headerPanel.add(titleStack, BorderLayout.WEST);

        String memberCode = loggedInUser.getMemberCode() != null ? loggedInUser.getMemberCode() : "-";
        JLabel lblMemberBadge = new JLabel(loggedInUser.getFullName() + " (" + memberCode + ")");
        lblMemberBadge.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblMemberBadge.setForeground(DesignSystem.PRIMARY);
        lblMemberBadge.setOpaque(true);
        lblMemberBadge.setBackground(new Color(0xFDECEA));
        lblMemberBadge.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        headerPanel.add(lblMemberBadge, BorderLayout.EAST);

        add(headerPanel, BorderLayout.NORTH);

        // ─── TABS: BUAT RESERVASI | RESERVASI SAYA ───────────────────────
        tabs = new JTabbedPane();
        tabs.setFont(DesignSystem.bodyFont(13f, Font.BOLD));
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_HEIGHT, 38);

        tabs.addTab("Buat Reservasi", buildBookingTab());
        tabs.addTab("Reservasi Saya (0)", buildMyBookingsTab());

        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildBookingTab() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 16));
        wrapper.setOpaque(false);
        wrapper.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));

        JPanel bookingCard = UIUtils.createCardPanel(new BorderLayout(0, 20));
        bookingCard.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        slotPicker = new RoomSlotPickerPanel(false);
        bookingCard.add(slotPicker, BorderLayout.CENTER);

        // Clean single-row confirmation strip
        JPanel formStrip = new JPanel(new GridBagLayout());
        formStrip.setOpaque(false);
        formStrip.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, DesignSystem.OUTLINE_VARIANT),
                BorderFactory.createEmptyBorder(16, 0, 0, 0)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(2, 6, 2, 6);

        gbc.gridy = 0;
        gbc.gridx = 0; gbc.weightx = 0.52; formStrip.add(fieldLabel("Keperluan / Topik Diskusi"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.18; formStrip.add(fieldLabel("Peserta (1–8)"), gbc);
        gbc.gridx = 2; gbc.weightx = 0.30; formStrip.add(new JLabel(" "), gbc);

        comboPurpose = new JComboBox<>(new String[]{
                "Diskusi Kelompok",
                "Tugas / Skripsi",
                "Rapat Organisasi",
                "Belajar Bersama"
        });
        comboPurpose.setEditable(true);
        comboPurpose.setPreferredSize(new Dimension(240, 40));

        spinParticipants = new JSpinner(new SpinnerNumberModel(4, 1, RoomBooking.MAX_CAPACITY, 1));
        spinParticipants.setPreferredSize(new Dimension(90, 40));

        btnReserve = new JButton("Reservasi Ruang");
        DesignSystem.applyPrimaryButton(btnReserve);
        btnReserve.setPreferredSize(new Dimension(170, 40));
        btnReserve.setEnabled(false);
        btnReserve.addActionListener(e -> performMemberBooking());

        gbc.gridy = 1;
        gbc.gridx = 0; gbc.weightx = 0.52; formStrip.add(comboPurpose, gbc);
        gbc.gridx = 1; gbc.weightx = 0.18; formStrip.add(spinParticipants, gbc);
        gbc.gridx = 2; gbc.weightx = 0.30; formStrip.add(btnReserve, gbc);

        lblFeedback = new JLabel(" ");
        lblFeedback.setFont(DesignSystem.bodyFont(12.5f, Font.BOLD));
        gbc.gridy = 2; gbc.gridx = 0; gbc.gridwidth = 3; gbc.weightx = 1.0;
        gbc.insets = new Insets(10, 6, 0, 6);
        formStrip.add(lblFeedback, gbc);

        slotPicker.setSelectionListener((date, start, end) -> btnReserve.setEnabled(date != null && start != null && end != null));

        bookingCard.add(formStrip, BorderLayout.SOUTH);
        wrapper.add(bookingCard, BorderLayout.NORTH);
        return wrapper;
    }

    private JPanel buildMyBookingsTab() {
        JPanel tablePanel = new JPanel(new BorderLayout(0, 12));
        tablePanel.setOpaque(false);
        tablePanel.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));

        JPanel tableHeader = new JPanel(new BorderLayout());
        tableHeader.setOpaque(false);

        JLabel lblHint = new JLabel("Tunjukkan QR Tanda Reservasi atau ID Card saat tiba di ruang diskusi untuk check-in.");
        lblHint.setFont(DesignSystem.bodyFont(12.5f, Font.PLAIN));
        lblHint.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        tableHeader.add(lblHint, BorderLayout.WEST);

        JPanel actionGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionGroup.setOpaque(false);

        btnShowPass = new JButton("Lihat Tanda Reservasi");
        DesignSystem.applyPrimaryButton(btnShowPass);
        btnShowPass.setEnabled(false);
        btnShowPass.addActionListener(e -> showSelectedReservationPass());

        btnCancelBooking = new JButton("Batalkan Reservasi");
        DesignSystem.applyDangerButton(btnCancelBooking);
        btnCancelBooking.setEnabled(false);
        btnCancelBooking.addActionListener(e -> cancelSelectedBooking());

        actionGroup.add(btnShowPass);
        actionGroup.add(btnCancelBooking);
        tableHeader.add(actionGroup, BorderLayout.EAST);

        tablePanel.add(tableHeader, BorderLayout.NORTH);

        String[] cols = {"ID", "Kode", "Tanggal", "Waktu", "Peserta", "Keperluan", "Status"};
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
            boolean hasSelection = row >= 0 && row < currentMyBookings.size();
            boolean canCancel = false;
            if (hasSelection) {
                RoomBooking b = currentMyBookings.get(row);
                canCancel = "Booked".equalsIgnoreCase(b.getStatus());
            }
            btnShowPass.setEnabled(hasSelection);
            btnCancelBooking.setEnabled(canCancel);
        });
        myBookingsTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && myBookingsTable.getSelectedRow() >= 0) {
                    showSelectedReservationPass();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(myBookingsTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        tablePanel.add(scroll, BorderLayout.CENTER);
        return tablePanel;
    }

    private JLabel fieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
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
        Object purposeVal = comboPurpose.getEditor().getItem();
        String purpose = purposeVal != null ? purposeVal.toString().trim() : "";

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
                        lblFeedback.setText("✓ " + res.message);
                        slotPicker.clearSelection();
                        refreshData();
                        if (tabs != null) {
                            tabs.setSelectedIndex(1);
                        }
                        if (res.booking != null) {
                            QrCodeHelper.showReservationPassDialog(MemberRoomBookingPanel.this, res.booking);
                        } else {
                            JOptionPane.showMessageDialog(
                                    MemberRoomBookingPanel.this,
                                    res.message + "\n\nTunjukkan Tanda Reservasi atau ID Card QR Anda ke petugas saat tiba di ruang diskusi.",
                                    "Reservasi Berhasil",
                                    JOptionPane.INFORMATION_MESSAGE
                            );
                        }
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

    private void showSelectedReservationPass() {
        int row = myBookingsTable.getSelectedRow();
        if (row < 0 || row >= currentMyBookings.size()) {
            return;
        }
        QrCodeHelper.showReservationPassDialog(this, currentMyBookings.get(row));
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
        myTableModel.setRowCount(0);
        btnShowPass.setEnabled(false);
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
                                RoomBookingService.formatReservationCode(b.getBookingId()),
                                b.getBookingDate(),
                                b.getStartTime() + " – " + b.getEndTime(),
                                b.getParticipantCount() + " org",
                                b.getPurpose(),
                                RoomBookingService.formatStatusIndo(b.getStatus())
                        });
                    }
                    if (tabs != null) {
                        tabs.setTitleAt(1, "Reservasi Saya (" + currentMyBookings.size() + ")");
                    }
                } catch (Exception ignored) {
                }
            }
        };
        worker.execute();
    }
}
