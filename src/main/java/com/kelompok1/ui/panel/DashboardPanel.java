package com.kelompok1.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.kelompok1.model.RoomBooking;
import com.kelompok1.model.Visit;
import com.kelompok1.service.BookService;
import com.kelompok1.service.RoomBookingService;
import com.kelompok1.service.UserService;
import com.kelompok1.service.VisitService;
import com.kelompok1.util.DesignSystem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

public class DashboardPanel extends JPanel {

    private final BookService bookService;
    private final UserService userService;
    private final VisitService visitService;
    private final RoomBookingService roomBookingService;

    private JPanel kpiGrid;
    private DefaultTableModel visitsModel;
    private DefaultTableModel bookingsModel;

    public DashboardPanel() {
        this.bookService = new BookService();
        this.userService = new UserService();
        this.visitService = new VisitService();
        this.roomBookingService = new RoomBookingService();

        setLayout(new BorderLayout());
        setBackground(UIManager.getColor("Panel.background"));
        add(createDashboardContent(), BorderLayout.CENTER);
        loadData();
    }

    private JScrollPane createDashboardContent() {
        JPanel dashPanel = new ScrollablePanel();
        dashPanel.setLayout(new BoxLayout(dashPanel, BoxLayout.Y_AXIS));
        dashPanel.setBackground(UIManager.getColor("Panel.background"));
        dashPanel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        // 1. KPI Grid
        JPanel kpiWrapper = new JPanel();
        kpiWrapper.setLayout(new BoxLayout(kpiWrapper, BoxLayout.Y_AXIS));
        kpiWrapper.setOpaque(false);
        kpiWrapper.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblGenTitle = new JLabel("RINGKASAN PERPUSTAKAAN");
        lblGenTitle.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
        lblGenTitle.setForeground(DesignSystem.PRIMARY);
        lblGenTitle.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        lblGenTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        kpiWrapper.add(lblGenTitle);

        kpiGrid = new JPanel(new GridLayout(1, 4, 16, 16));
        kpiGrid.setOpaque(false);
        kpiGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        kpiGrid.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel loadGen = new JLabel("Memuat data perpustakaan...");
        loadGen.setFont(DesignSystem.bodyFont(12f, Font.ITALIC));
        loadGen.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        kpiGrid.add(loadGen);
        kpiWrapper.add(kpiGrid);

        dashPanel.add(kpiWrapper);
        dashPanel.add(Box.createVerticalStrut(20));

        // Mouse wheel listener to propagate scroll events from nested scrollable areas to the parent dashboard scroll pane
        java.awt.event.MouseWheelListener bubbleScroll = e -> {
            Component source = (Component) e.getSource();
            Container parent = source.getParent();
            while (parent != null && !(parent instanceof JScrollPane)) {
                parent = parent.getParent();
            }
            if (parent != null) {
                Container mainScroll = parent.getParent();
                while (mainScroll != null && !(mainScroll instanceof JScrollPane)) {
                    mainScroll = mainScroll.getParent();
                }
                if (mainScroll != null) {
                    mainScroll.dispatchEvent(SwingUtilities.convertMouseEvent(source, e, mainScroll));
                }
            }
        };

        // 2. Middle Section (Recent Visits)
        JPanel visitsCard = UIUtils.createCardPanel();
        visitsCard.setLayout(new BorderLayout());
        visitsCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        visitsCard.setBorder(BorderFactory.createEmptyBorder(0, 16, 16, 16));

        JLabel lblVisitsTitle = new JLabel("Kunjungan Terbaru");
        lblVisitsTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +2");
        lblVisitsTitle.setBorder(BorderFactory.createEmptyBorder(15, 4, 10, 4));
        visitsCard.add(lblVisitsTitle, BorderLayout.NORTH);

        String[] colVisits = {"Kode Anggota", "Nama Pengunjung", "Kategori", "Tanggal", "Waktu Masuk"};
        visitsModel = new DefaultTableModel(new Object[][]{}, colVisits) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        JTable tblVisits = UIUtils.createStyledTable(new Object[][]{}, colVisits);
        tblVisits.setModel(visitsModel);
        JScrollPane scrollVisits = new JScrollPane(tblVisits);
        scrollVisits.setBorder(BorderFactory.createEmptyBorder());
        scrollVisits.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        scrollVisits.addMouseWheelListener(bubbleScroll);
        tblVisits.addMouseWheelListener(bubbleScroll);
        visitsCard.add(scrollVisits, BorderLayout.CENTER);

        visitsCard.setPreferredSize(new Dimension(getWidth(), 300));
        visitsCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 350));
        dashPanel.add(visitsCard);
        dashPanel.add(Box.createVerticalStrut(20));

        // 3. Bottom Section (Today's Discussion Room Bookings)
        JPanel bookingsCard = UIUtils.createCardPanel();
        bookingsCard.setLayout(new BorderLayout());
        bookingsCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        bookingsCard.setBorder(BorderFactory.createEmptyBorder(0, 16, 16, 16));

        JLabel lblBookingsTitle = new JLabel("Jadwal Ruang Diskusi Hari Ini");
        lblBookingsTitle.setFont(DesignSystem.displayFont(15f, Font.BOLD));
        lblBookingsTitle.setForeground(DesignSystem.ON_SURFACE);
        lblBookingsTitle.setBorder(BorderFactory.createEmptyBorder(15, 4, 10, 4));
        bookingsCard.add(lblBookingsTitle, BorderLayout.NORTH);

        String[] colBookings = {"Kode Anggota", "Pemesan", "Waktu", "Peserta", "Status"};
        bookingsModel = new DefaultTableModel(new Object[][]{}, colBookings) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        JTable tblBookings = UIUtils.createStyledTable(new Object[][]{}, colBookings);
        tblBookings.setModel(bookingsModel);
        JScrollPane scrollBookings = new JScrollPane(tblBookings);
        scrollBookings.setBorder(BorderFactory.createEmptyBorder());
        scrollBookings.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        scrollBookings.addMouseWheelListener(bubbleScroll);
        tblBookings.addMouseWheelListener(bubbleScroll);
        bookingsCard.add(scrollBookings, BorderLayout.CENTER);

        bookingsCard.setPreferredSize(new Dimension(getWidth(), 300));
        bookingsCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 350));
        dashPanel.add(bookingsCard);

        JScrollPane mainScroll = new JScrollPane(dashPanel);
        mainScroll.setBorder(BorderFactory.createEmptyBorder());
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);
        return mainScroll;
    }

    public void loadData() {
        SwingWorker<DashboardData, Void> worker = new SwingWorker<>() {
            @Override
            protected DashboardData doInBackground() {
                DashboardData d = new DashboardData();
                d.totalBooks = bookService.getTotalBooksCount();
                d.totalMembers = userService.getTotalMembersCount();
                d.todayVisits = visitService.getTodayVisitsCount();
                d.activeRoomBookingsToday = roomBookingService.getActiveBookingsTodayCount();
                d.recentVisits = visitService.getVisits(null, "All", 1, 6);
                d.todayBookings = roomBookingService.getActiveBookingsForDate(LocalDate.now());
                return d;
            }

            @Override
            protected void done() {
                try {
                    DashboardData d = get();

                    kpiGrid.removeAll();
                    kpiGrid.add(UIUtils.createKPICard("Total Buku", String.valueOf(d.totalBooks), "Unit Koleksi", true));
                    kpiGrid.add(UIUtils.createKPICard("Total Anggota", String.valueOf(d.totalMembers), "Terdaftar", true));
                    kpiGrid.add(UIUtils.createKPICard("Kunjungan Hari Ini", String.valueOf(d.todayVisits), "Pengunjung", true));
                    kpiGrid.add(UIUtils.createKPICard("Booking Ruang Aktif", String.valueOf(d.activeRoomBookingsToday), "Hari Ini", true));
                    kpiGrid.revalidate();
                    kpiGrid.repaint();

                    visitsModel.setRowCount(0);
                    for (Visit v : d.recentVisits) {
                        visitsModel.addRow(new Object[]{
                            v.getMemberCode() != null ? v.getMemberCode() : "-",
                            v.getVisitorName(),
                            v.getVisitorCategory(),
                            v.getVisitDate(),
                            v.getCheckInTime()
                        });
                    }

                    bookingsModel.setRowCount(0);
                    for (RoomBooking b : d.todayBookings) {
                        bookingsModel.addRow(new Object[]{
                            b.getMemberCode() != null ? b.getMemberCode() : "-",
                            b.getBookerName(),
                            b.getStartTime() + " - " + b.getEndTime(),
                            b.getParticipantCount() + " orang",
                            RoomBookingService.formatStatusIndo(b.getStatus())
                        });
                    }

                } catch (Exception e) {
                    e.printStackTrace();
                    kpiGrid.removeAll();
                    kpiGrid.add(new JLabel("Gagal memuat data."));
                    kpiGrid.revalidate();
                    kpiGrid.repaint();
                }
            }
        };
        worker.execute();
    }

    private static class DashboardData {
        int totalBooks;
        int totalMembers;
        int todayVisits;
        int activeRoomBookingsToday;
        List<Visit> recentVisits;
        List<RoomBooking> todayBookings;
    }

    private class ScrollablePanel extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
