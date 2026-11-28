package com.kelompok1.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.kelompok1.model.RoomBooking;
import com.kelompok1.service.RoomBookingService;
import com.kelompok1.util.DesignSystem;

import javax.swing.*;
import java.awt.*;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reusable visual date-pill + 1-hour slot grid (08:00–18:00) for reserving the discussion room.
 */
public class RoomSlotPickerPanel extends JPanel {

    public interface SelectionListener {
        void onSelectionChanged(LocalDate date, LocalTime startTime, LocalTime endTime);
    }

    private static final Locale ID_LOCALE = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter SHORT_DATE_FMT = DateTimeFormatter.ofPattern("d MMM", ID_LOCALE);
    private static final DateTimeFormatter DAY_SHORT_FMT = DateTimeFormatter.ofPattern("EEE, d MMM", ID_LOCALE);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final RoomBookingService bookingService = new RoomBookingService();
    private final boolean showBookerDetails;
    private SelectionListener selectionListener;

    private LocalDate selectedDate = LocalDate.now();
    private LocalTime selectedStart = null;
    private LocalTime selectedEnd = null;
    private List<RoomBooking> currentDayBookings = new ArrayList<>();

    private JLabel lblRoomStatusBadge;
    private JLabel lblRoomStatusDetail;
    private JLabel lblSelectionSummary;
    private final List<JToggleButton> dateButtons = new ArrayList<>();
    private final List<LocalDate> dateValues = new ArrayList<>();
    private final List<SlotButton> slotButtons = new ArrayList<>();

    public RoomSlotPickerPanel(boolean showBookerDetails) {
        this.showBookerDetails = showBookerDetails;
        setLayout(new BorderLayout(0, 10));
        setOpaque(false);
        initUI();
        refreshAvailability();
    }

    public void setSelectionListener(SelectionListener listener) {
        this.selectionListener = listener;
        notifyListener();
    }

    public LocalDate getSelectedDate() {
        return selectedDate;
    }

    public LocalTime getSelectedStart() {
        return selectedStart;
    }

    public LocalTime getSelectedEnd() {
        return selectedEnd;
    }

    public void clearSelection() {
        selectedStart = null;
        selectedEnd = null;
        updateSlotVisuals();
        notifyListener();
    }

    private void initUI() {
        // Top: Live room status + 7-day date pills
        JPanel topBar = new JPanel(new BorderLayout(12, 8));
        topBar.setOpaque(false);

        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        statusRow.setOpaque(false);

        lblRoomStatusBadge = new JLabel("Memeriksa status...");
        lblRoomStatusBadge.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
        lblRoomStatusBadge.setOpaque(true);
        lblRoomStatusBadge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        lblRoomStatusBadge.putClientProperty(FlatClientProperties.STYLE, "arc: 10");

        lblRoomStatusDetail = new JLabel("");
        lblRoomStatusDetail.setFont(DesignSystem.bodyFont(11.5f, Font.PLAIN));
        lblRoomStatusDetail.setForeground(DesignSystem.ON_SURFACE_VARIANT);

        statusRow.add(lblRoomStatusBadge);
        statusRow.add(lblRoomStatusDetail);
        topBar.add(statusRow, BorderLayout.NORTH);

        // Date pills (Today + next 6 days = 7 days)
        JPanel dateStrip = new JPanel(new GridLayout(1, 7, 6, 0));
        dateStrip.setOpaque(false);
        ButtonGroup dateGroup = new ButtonGroup();
        LocalDate today = LocalDate.now();

        for (int i = 0; i < 7; i++) {
            LocalDate d = today.plusDays(i);
            String label;
            if (i == 0) {
                label = "Hari Ini (" + d.format(SHORT_DATE_FMT) + ")";
            } else if (i == 1) {
                label = "Besok (" + d.format(SHORT_DATE_FMT) + ")";
            } else {
                label = d.format(DAY_SHORT_FMT);
            }

            JToggleButton btn = new JToggleButton(label);
            btn.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 10; margin: 6, 6, 6, 6; " +
                    "selectedBackground: #86000d; selectedForeground: #ffffff");
            if (i == 0) {
                btn.setSelected(true);
            }
            btn.addActionListener(e -> {
                selectedDate = d;
                selectedStart = null;
                selectedEnd = null;
                refreshAvailability();
                notifyListener();
            });
            dateGroup.add(btn);
            dateButtons.add(btn);
            dateValues.add(d);
            dateStrip.add(btn);
        }
        topBar.add(dateStrip, BorderLayout.CENTER);
        add(topBar, BorderLayout.NORTH);

        // Center: 10 hourly slots (08:00–18:00) in a 2x5 grid
        JPanel slotGrid = new JPanel(new GridLayout(2, 5, 8, 8));
        slotGrid.setOpaque(false);

        LocalTime t = RoomBookingService.OPEN_TIME;
        while (t.isBefore(RoomBookingService.CLOSE_TIME)) {
            LocalTime slotStart = t;
            LocalTime slotEnd = t.plusHours(1);
            SlotButton btn = new SlotButton(slotStart, slotEnd);
            btn.addActionListener(e -> handleSlotClick(slotStart, slotEnd));
            slotButtons.add(btn);
            slotGrid.add(btn);
            t = slotEnd;
        }
        add(slotGrid, BorderLayout.CENTER);

        // Bottom: Selection summary + legend
        JPanel bottomBar = new JPanel(new BorderLayout(12, 0));
        bottomBar.setOpaque(false);

        lblSelectionSummary = new JLabel("Pilih 1–" + RoomBookingService.MAX_DURATION_HOURS + " slot jam tersedia di atas.");
        lblSelectionSummary.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblSelectionSummary.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        bottomBar.add(lblSelectionSummary, BorderLayout.WEST);

        JLabel lblLegend = new JLabel("Hijau/Putih: Tersedia  •  Merah: Dipilih  •  Abu: Terisi/Lewat");
        lblLegend.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        lblLegend.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        bottomBar.add(lblLegend, BorderLayout.EAST);

        add(bottomBar, BorderLayout.SOUTH);
    }

    public void refreshAvailability() {
        LocalDate targetDate = selectedDate;
        SwingWorker<AvailabilityData, Void> worker = new SwingWorker<>() {
            @Override
            protected AvailabilityData doInBackground() {
                List<RoomBooking> dayBookings = bookingService.getActiveBookingsForDate(targetDate);
                RoomBookingService.RoomStatusSnapshot status = bookingService.getCurrentRoomStatus();
                return new AvailabilityData(dayBookings, status);
            }

            @Override
            protected void done() {
                try {
                    AvailabilityData data = get();
                    if (targetDate.equals(selectedDate)) {
                        currentDayBookings = data.dayBookings;
                        updateStatusBadge(data.status);
                        validateCurrentSelectionAgainstBookings();
                        updateSlotVisuals();
                        notifyListener();
                    }
                } catch (Exception ignored) {
                }
            }
        };
        worker.execute();
    }

    private void updateStatusBadge(RoomBookingService.RoomStatusSnapshot status) {
        if (status == null) return;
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

    private void validateCurrentSelectionAgainstBookings() {
        if (selectedStart == null || selectedEnd == null) return;
        for (SlotButton sb : slotButtons) {
            if (!sb.slotStart.isBefore(selectedStart) && sb.slotStart.isBefore(selectedEnd)) {
                if (!isSlotAvailable(sb.slotStart, sb.slotEnd)) {
                    selectedStart = null;
                    selectedEnd = null;
                    return;
                }
            }
        }
    }

    private boolean isSlotPast(LocalTime slotEnd) {
        return selectedDate.equals(LocalDate.now()) && !slotEnd.isAfter(LocalTime.now());
    }

    private RoomBooking getBlockingBooking(LocalTime slotStart) {
        return RoomBookingService.findBlockingBooking(slotStart, currentDayBookings);
    }

    private boolean isSlotAvailable(LocalTime slotStart, LocalTime slotEnd) {
        return !isSlotPast(slotEnd) && getBlockingBooking(slotStart) == null;
    }

    private void handleSlotClick(LocalTime clickedStart, LocalTime clickedEnd) {
        if (!isSlotAvailable(clickedStart, clickedEnd)) {
            return;
        }

        if (selectedStart == null || selectedEnd == null) {
            selectedStart = clickedStart;
            selectedEnd = clickedEnd;
        } else if (clickedStart.equals(selectedStart) && clickedEnd.equals(selectedEnd)) {
            // Clicking the single selected slot clears it
            selectedStart = null;
            selectedEnd = null;
        } else {
            LocalTime candidateStart = clickedStart.isBefore(selectedStart) ? clickedStart : selectedStart;
            LocalTime candidateEnd = clickedEnd.isAfter(selectedEnd) ? clickedEnd : selectedEnd;
            long hours = Duration.between(candidateStart, candidateEnd).toHours();

            if (hours >= 1 && hours <= RoomBookingService.MAX_DURATION_HOURS && isRangeContiguousAvailable(candidateStart, candidateEnd)) {
                selectedStart = candidateStart;
                selectedEnd = candidateEnd;
            } else {
                // Start a fresh 1-hour selection on the clicked slot
                selectedStart = clickedStart;
                selectedEnd = clickedEnd;
            }
        }

        updateSlotVisuals();
        notifyListener();
    }

    private boolean isRangeContiguousAvailable(LocalTime start, LocalTime end) {
        LocalTime t = start;
        while (t.isBefore(end)) {
            LocalTime next = t.plusHours(1);
            if (!isSlotAvailable(t, next)) {
                return false;
            }
            t = next;
        }
        return true;
    }

    private void updateSlotVisuals() {
        for (SlotButton sb : slotButtons) {
            boolean past = isSlotPast(sb.slotEnd);
            RoomBooking blocking = getBlockingBooking(sb.slotStart);
            boolean selected = selectedStart != null && selectedEnd != null
                    && !sb.slotStart.isBefore(selectedStart)
                    && sb.slotStart.isBefore(selectedEnd);

            sb.updateState(past, blocking, selected, showBookerDetails);
        }

        if (selectedStart != null && selectedEnd != null) {
            long hours = Duration.between(selectedStart, selectedEnd).toHours();
            String dateLabel = selectedDate.equals(LocalDate.now())
                    ? "Hari Ini"
                    : (selectedDate.equals(LocalDate.now().plusDays(1)) ? "Besok" : selectedDate.format(DAY_SHORT_FMT));
            lblSelectionSummary.setForeground(DesignSystem.PRIMARY);
            lblSelectionSummary.setText("Dipilih: " + dateLabel + ", "
                    + selectedStart.format(TIME_FMT) + " – " + selectedEnd.format(TIME_FMT)
                    + " (" + hours + " jam)");
        } else {
            lblSelectionSummary.setForeground(DesignSystem.ON_SURFACE_VARIANT);
            lblSelectionSummary.setText("Klik slot tersedia untuk memilih waktu (maks. "
                    + RoomBookingService.MAX_DURATION_HOURS + " jam).");
        }
    }

    private void notifyListener() {
        if (selectionListener != null) {
            selectionListener.onSelectionChanged(selectedDate, selectedStart, selectedEnd);
        }
    }

    private static class AvailabilityData {
        final List<RoomBooking> dayBookings;
        final RoomBookingService.RoomStatusSnapshot status;

        AvailabilityData(List<RoomBooking> dayBookings, RoomBookingService.RoomStatusSnapshot status) {
            this.dayBookings = dayBookings;
            this.status = status;
        }
    }

    private static class SlotButton extends JButton {
        final LocalTime slotStart;
        final LocalTime slotEnd;

        SlotButton(LocalTime slotStart, LocalTime slotEnd) {
            this.slotStart = slotStart;
            this.slotEnd = slotEnd;
            setFocusPainted(false);
            setFont(DesignSystem.bodyFont(12f, Font.BOLD));
            setPreferredSize(new Dimension(115, 48));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 1");
        }

        void updateState(boolean past, RoomBooking blocking, boolean selected, boolean showBookerDetails) {
            String timeRange = slotStart.format(TIME_FMT) + "–" + slotEnd.format(TIME_FMT);
            if (blocking != null) {
                setEnabled(false);
                setText("<html><center>" + timeRange + "<br><span style='font-size:9px;font-weight:normal'>Terisi</span></center></html>");
                setBackground(new Color(0xF1F3F4));
                setForeground(new Color(0x9AA0A6));
                if (showBookerDetails) {
                    setToolTipText("Dipesan oleh " + blocking.getBookerName() + " (" + blocking.getPurpose() + ")");
                } else {
                    setToolTipText("Slot waktu ini sudah dipesan.");
                }
            } else if (past) {
                setEnabled(false);
                setText("<html><center>" + timeRange + "<br><span style='font-size:9px;font-weight:normal'>Lewat</span></center></html>");
                setBackground(new Color(0xF5F5F5));
                setForeground(new Color(0xBDC1C6));
                setToolTipText("Waktu sudah terlewat.");
            } else if (selected) {
                setEnabled(true);
                setText("<html><center>" + timeRange + "<br><span style='font-size:9px'>Dipilih ✓</span></center></html>");
                setBackground(DesignSystem.PRIMARY);
                setForeground(Color.WHITE);
                setToolTipText("Klik untuk mengubah atau membatalkan pilihan slot ini.");
            } else {
                setEnabled(true);
                setText("<html><center>" + timeRange + "<br><span style='font-size:9px;color:#006619'>Tersedia</span></center></html>");
                setBackground(Color.WHITE);
                setForeground(DesignSystem.ON_SURFACE);
                setToolTipText("Klik untuk memilih slot " + timeRange);
            }
        }
    }
}
