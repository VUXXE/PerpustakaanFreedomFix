package com.kelompok1.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.kelompok1.model.RoomBooking;
import com.kelompok1.model.User;
import com.kelompok1.service.RoomBookingService;
import com.kelompok1.util.DesignSystem;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URL;
import java.util.EnumMap;
import java.util.Map;

/**
 * Generates and displays scannable QR codes and Digital Member ID Cards.
 */
public final class QrCodeHelper {

    public static final int ID_CARD_WIDTH = 720;
    public static final int ID_CARD_HEIGHT = 440;

    private QrCodeHelper() {}

    public static BufferedImage generateQrImage(String content, int size) throws WriterException {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("QR content must not be blank");
        }
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 1);

        QRCodeWriter writer = new QRCodeWriter();
        BitMatrix matrix = writer.encode(content.trim(), BarcodeFormat.QR_CODE, size, size, hints);
        return MatrixToImageWriter.toBufferedImage(matrix);
    }

    /**
     * Renders a high-resolution Digital Member ID Card with member details and scannable QR code.
     */
    public static BufferedImage generateIdCardImage(User user) throws WriterException {
        if (user == null || user.getMemberCode() == null || user.getMemberCode().isBlank()) {
            throw new IllegalArgumentException("Member code must not be blank");
        }

        String memberCode = user.getMemberCode().trim();
        String fullName = user.getFullName() != null && !user.getFullName().isBlank()
                ? user.getFullName().trim() : memberCode;
        String category = user.getVisitorCategory() != null && !user.getVisitorCategory().isBlank()
                ? user.getVisitorCategory().trim() : "Umum";
        String status = user.getStatus() != null && !user.getStatus().isBlank()
                ? user.getStatus().trim() : "Active";
        boolean isActive = "Active".equalsIgnoreCase(status);

        BufferedImage qr = generateQrImage(memberCode, 200);
        BufferedImage card = new BufferedImage(ID_CARD_WIDTH, ID_CARD_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = card.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        // Clean white card base
        RoundRectangle2D cardShape = new RoundRectangle2D.Double(0, 0, ID_CARD_WIDTH, ID_CARD_HEIGHT, 24, 24);
        g2.setClip(cardShape);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, ID_CARD_WIDTH, ID_CARD_HEIGHT);

        // Simple flat header bar
        int headerH = 76;
        g2.setColor(DesignSystem.PRIMARY);
        g2.fillRect(0, 0, ID_CARD_WIDTH, headerH);

        int textStartX = 36;
        try {
            URL logoUrl = QrCodeHelper.class.getResource("/images/LOGO2.png");
            BufferedImage logo = logoUrl != null ? ImageIO.read(logoUrl) : null;
            if (logo != null) {
                int lh = 36;
                int lw = (logo.getWidth() * lh) / logo.getHeight();
                g2.drawImage(logo, 36, (headerH - lh) / 2, lw, lh, null);
                textStartX = 36 + lw + 12;
            }
        } catch (Exception ignored) {}

        g2.setColor(Color.WHITE);
        g2.setFont(DesignSystem.displayFont(17f, Font.BOLD));
        g2.drawString("PERPUSTAKAAN FREEDOM", textStartX, 44);

        g2.setColor(new Color(255, 255, 255, 200));
        g2.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
        String cardType = "KARTU ANGGOTA";
        int cardTypeW = g2.getFontMetrics().stringWidth(cardType);
        g2.drawString(cardType, ID_CARD_WIDTH - cardTypeW - 36, 43);

        // Left body: clean typography & essential details
        int bodyX = 36;
        int bodyY = headerH + 46;

        g2.setColor(DesignSystem.ON_SURFACE);
        g2.setFont(DesignSystem.displayFont(24f, Font.BOLD));
        String displayName = ellipsize(fullName, g2.getFontMetrics(), 370);
        g2.drawString(displayName, bodyX, bodyY);

        g2.setColor(DesignSystem.PRIMARY);
        g2.setFont(DesignSystem.bodyFont(15f, Font.BOLD));
        g2.drawString(memberCode, bodyX, bodyY + 28);

        int divY = bodyY + 52;
        g2.setColor(DesignSystem.OUTLINE_VARIANT);
        g2.drawLine(bodyX, divY, 410, divY);

        drawDetailRow(g2, "Kategori", category, bodyX, divY + 34);
        drawDetailRow(g2, "Status", isActive ? "Aktif" : "Non-Aktif", bodyX, divY + 66);

        g2.setColor(DesignSystem.ON_SURFACE_VARIANT);
        g2.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        g2.drawString("Berlaku seumur hidup", bodyX, ID_CARD_HEIGHT - 32);

        // Right body: clean QR code with subtle frame
        int qrSize = qr.getWidth();
        int pad = 12;
        int frameSize = qrSize + pad * 2;
        int qrBoxX = ID_CARD_WIDTH - frameSize - 36;
        int qrBoxY = headerH + (ID_CARD_HEIGHT - headerH - frameSize - 24) / 2;

        g2.setColor(Color.WHITE);
        g2.fillRoundRect(qrBoxX, qrBoxY, frameSize, frameSize, 14, 14);
        g2.setColor(DesignSystem.OUTLINE_VARIANT);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(qrBoxX, qrBoxY, frameSize, frameSize, 14, 14);
        g2.drawImage(qr, qrBoxX + pad, qrBoxY + pad, null);

        g2.setColor(DesignSystem.ON_SURFACE_VARIANT);
        g2.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        String scanCap = "Scan untuk Check-in";
        FontMetrics capFm = g2.getFontMetrics();
        g2.drawString(scanCap, qrBoxX + (frameSize - capFm.stringWidth(scanCap)) / 2, qrBoxY + frameSize + 20);

        // Subtle outer border
        g2.setClip(null);
        g2.setColor(DesignSystem.OUTLINE_VARIANT);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRoundRect(0, 0, ID_CARD_WIDTH - 1, ID_CARD_HEIGHT - 1, 24, 24);

        g2.dispose();
        return card;
    }

    private static void drawDetailRow(Graphics2D g2, String label, String value, int x, int y) {
        g2.setColor(DesignSystem.ON_SURFACE_VARIANT);
        g2.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
        g2.drawString(label, x, y);

        g2.setColor(DesignSystem.ON_SURFACE);
        g2.setFont(DesignSystem.bodyFont(13f, Font.PLAIN));
        g2.drawString(value, x + 90, y);
    }

    private static String ellipsize(String text, FontMetrics fm, int maxWidth) {
        if (fm.stringWidth(text) <= maxWidth) return text;
        String suffix = "...";
        int end = text.length();
        while (end > 0 && fm.stringWidth(text.substring(0, end) + suffix) > maxWidth) {
            end--;
        }
        return text.substring(0, Math.max(0, end)) + suffix;
    }

    /**
     * Generates and scales a Digital Member ID Card icon to the given width while preserving aspect ratio.
     */
    public static ImageIcon createScaledIdCardIcon(User user, int targetWidth) throws WriterException {
        BufferedImage cardImage = generateIdCardImage(user);
        return createScaledIdCardIcon(cardImage, targetWidth);
    }

    /**
     * Scales an already-rendered Digital Member ID Card image to the given width while preserving aspect ratio.
     */
    public static ImageIcon createScaledIdCardIcon(BufferedImage cardImage, int targetWidth) {
        if (cardImage == null) {
            throw new IllegalArgumentException("Card image must not be null");
        }
        if (targetWidth <= 0) {
            throw new IllegalArgumentException("Target width must be positive");
        }
        int targetHeight = (ID_CARD_HEIGHT * targetWidth) / ID_CARD_WIDTH;
        Image scaled = cardImage.getScaledInstance(targetWidth, targetHeight, Image.SCALE_SMOOTH);
        return new ImageIcon(scaled);
    }

    /**
     * Prompts the user to save a rendered Digital Member ID Card image as a PNG file.
     */
    public static void saveIdCardAsPng(Component parent, User user, BufferedImage cardImage) {
        if (cardImage == null) {
            return;
        }
        String memberCode = user != null && user.getMemberCode() != null && !user.getMemberCode().isBlank()
                ? user.getMemberCode().trim() : "member";
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan ID Card Digital");
        chooser.setSelectedFile(new File(memberCode + "-id-card.png"));
        chooser.setFileFilter(new FileNameExtensionFilter("PNG Image (*.png)", "png"));
        if (chooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            File target = chooser.getSelectedFile();
            if (!target.getName().toLowerCase().endsWith(".png")) {
                target = new File(target.getParentFile(), target.getName() + ".png");
            }
            try {
                ImageIO.write(cardImage, "PNG", target);
                JOptionPane.showMessageDialog(parent,
                        "ID Card Digital tersimpan di:\n" + target.getAbsolutePath(),
                        "Berhasil",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(parent,
                        "Gagal menyimpan PNG: " + ex.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public static void showMemberQrDialog(Component parent, String fullName, String memberCode, String visitorCategory) {
        User u = new User();
        u.setFullName(fullName);
        u.setMemberCode(memberCode);
        u.setVisitorCategory(visitorCategory);
        u.setStatus("Active");
        showMemberIdCardDialog(parent, u);
    }

    public static void showMemberIdCardDialog(Component parent, User user) {
        if (user == null || user.getMemberCode() == null || user.getMemberCode().isBlank()) {
            JOptionPane.showMessageDialog(parent,
                    "Anggota ini belum memiliki Kode Anggota.",
                    "ID Card Digital",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        final BufferedImage cardImage;
        try {
            cardImage = generateIdCardImage(user);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent,
                    "Gagal membuat ID Card Digital: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        String memberCode = user.getMemberCode().trim();
        Window owner = parent != null ? SwingUtilities.getWindowAncestor(parent) : null;
        JDialog dialog = new JDialog(owner, "ID Card Digital - " + memberCode, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setResizable(false);
        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(DesignSystem.SURFACE);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        // Display scaled preview cleanly while saving full-resolution PNG
        JLabel cardLabel = new JLabel(createScaledIdCardIcon(cardImage, 600));
        cardLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton btnSavePng = new JButton("Simpan ID Card (PNG)");
        DesignSystem.applyPrimaryButton(btnSavePng);
        btnSavePng.addActionListener(e -> saveIdCardAsPng(dialog, user, cardImage));

        JButton btnClose = new JButton("Tutup");
        DesignSystem.applySecondaryButton(btnClose);
        btnClose.addActionListener(e -> dialog.dispose());

        actions.add(btnSavePng);
        actions.add(btnClose);

        root.add(cardLabel);
        root.add(Box.createVerticalStrut(18));
        root.add(actions);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    /**
     * Renders a high-resolution Discussion Room Reservation Pass ("Tanda Reservasi") with scannable QR code.
     */
    public static BufferedImage generateReservationCardImage(RoomBooking booking) throws WriterException {
        if (booking == null || booking.getBookingId() <= 0) {
            throw new IllegalArgumentException("Booking ID must be positive");
        }

        String rsvCode = RoomBookingService.formatReservationCode(booking.getBookingId());
        String bookerName = booking.getBookerName() != null && !booking.getBookerName().isBlank()
                ? booking.getBookerName().trim()
                : (booking.getMemberCode() != null && !booking.getMemberCode().isBlank() ? booking.getMemberCode().trim() : "Anggota");
        String memberCode = booking.getMemberCode() != null && !booking.getMemberCode().isBlank()
                ? booking.getMemberCode().trim() : "-";
        String dateText = booking.getBookingDate() != null ? booking.getBookingDate() : "-";
        String timeText = (booking.getStartTime() != null ? booking.getStartTime() : "--:--")
                + " - " + (booking.getEndTime() != null ? booking.getEndTime() : "--:--");
        String participantsText = booking.getParticipantCount() + " orang";
        String purposeText = booking.getPurpose() != null && !booking.getPurpose().isBlank()
                ? booking.getPurpose().trim() : "-";
        String statusText = RoomBookingService.formatStatusIndo(booking.getStatus());

        BufferedImage qr = generateQrImage(rsvCode, 200);
        BufferedImage card = new BufferedImage(ID_CARD_WIDTH, ID_CARD_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = card.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        RoundRectangle2D cardShape = new RoundRectangle2D.Double(0, 0, ID_CARD_WIDTH, ID_CARD_HEIGHT, 24, 24);
        g2.setClip(cardShape);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, ID_CARD_WIDTH, ID_CARD_HEIGHT);

        int headerH = 76;
        g2.setColor(DesignSystem.PRIMARY);
        g2.fillRect(0, 0, ID_CARD_WIDTH, headerH);

        int textStartX = 36;
        try {
            URL logoUrl = QrCodeHelper.class.getResource("/images/LOGO2.png");
            BufferedImage logo = logoUrl != null ? ImageIO.read(logoUrl) : null;
            if (logo != null) {
                int lh = 36;
                int lw = (logo.getWidth() * lh) / logo.getHeight();
                g2.drawImage(logo, 36, (headerH - lh) / 2, lw, lh, null);
                textStartX = 36 + lw + 12;
            }
        } catch (Exception ignored) {}

        g2.setColor(Color.WHITE);
        g2.setFont(DesignSystem.displayFont(17f, Font.BOLD));
        g2.drawString("PERPUSTAKAAN FREEDOM", textStartX, 44);

        g2.setColor(new Color(255, 255, 255, 210));
        g2.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
        String cardType = "TANDA RESERVASI";
        int cardTypeW = g2.getFontMetrics().stringWidth(cardType);
        g2.drawString(cardType, ID_CARD_WIDTH - cardTypeW - 36, 43);

        int bodyX = 36;
        int bodyY = headerH + 42;

        g2.setColor(DesignSystem.ON_SURFACE);
        g2.setFont(DesignSystem.displayFont(22f, Font.BOLD));
        g2.drawString(ellipsize(bookerName, g2.getFontMetrics(), 370), bodyX, bodyY);

        g2.setColor(DesignSystem.PRIMARY);
        g2.setFont(DesignSystem.bodyFont(14.5f, Font.BOLD));
        g2.drawString(rsvCode + "  •  " + memberCode, bodyX, bodyY + 26);

        int divY = bodyY + 46;
        g2.setColor(DesignSystem.OUTLINE_VARIANT);
        g2.drawLine(bodyX, divY, 410, divY);

        drawDetailRow(g2, "Tanggal", dateText, bodyX, divY + 28);
        drawDetailRow(g2, "Waktu", timeText, bodyX, divY + 56);
        drawDetailRow(g2, "Peserta", participantsText, bodyX, divY + 84);
        drawDetailRow(g2, "Keperluan", ellipsize(purposeText, g2.getFontMetrics(), 275), bodyX, divY + 112);
        drawDetailRow(g2, "Status", statusText, bodyX, divY + 140);

        g2.setColor(DesignSystem.ON_SURFACE_VARIANT);
        g2.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        g2.drawString("Ruang Diskusi • Tunjukkan saat check-in", bodyX, ID_CARD_HEIGHT - 26);

        int qrSize = qr.getWidth();
        int pad = 12;
        int frameSize = qrSize + pad * 2;
        int qrBoxX = ID_CARD_WIDTH - frameSize - 36;
        int qrBoxY = headerH + (ID_CARD_HEIGHT - headerH - frameSize - 24) / 2;

        g2.setColor(Color.WHITE);
        g2.fillRoundRect(qrBoxX, qrBoxY, frameSize, frameSize, 14, 14);
        g2.setColor(DesignSystem.OUTLINE_VARIANT);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(qrBoxX, qrBoxY, frameSize, frameSize, 14, 14);
        g2.drawImage(qr, qrBoxX + pad, qrBoxY + pad, null);

        g2.setColor(DesignSystem.ON_SURFACE_VARIANT);
        g2.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        String scanCap = "Scan untuk Check-in";
        FontMetrics capFm = g2.getFontMetrics();
        g2.drawString(scanCap, qrBoxX + (frameSize - capFm.stringWidth(scanCap)) / 2, qrBoxY + frameSize + 20);

        g2.setClip(null);
        g2.setColor(DesignSystem.OUTLINE_VARIANT);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRoundRect(0, 0, ID_CARD_WIDTH - 1, ID_CARD_HEIGHT - 1, 24, 24);

        g2.dispose();
        return card;
    }

    public static void saveReservationCardAsPng(Component parent, RoomBooking booking, BufferedImage cardImage) {
        if (cardImage == null) {
            return;
        }
        String rsvCode = booking != null ? RoomBookingService.formatReservationCode(booking.getBookingId()) : "reservasi";
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Tanda Reservasi");
        chooser.setSelectedFile(new File(rsvCode + "-tanda-reservasi.png"));
        chooser.setFileFilter(new FileNameExtensionFilter("PNG Image (*.png)", "png"));
        if (chooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            File target = chooser.getSelectedFile();
            if (!target.getName().toLowerCase().endsWith(".png")) {
                target = new File(target.getParentFile(), target.getName() + ".png");
            }
            try {
                ImageIO.write(cardImage, "PNG", target);
                JOptionPane.showMessageDialog(parent,
                        "Tanda Reservasi tersimpan di:\n" + target.getAbsolutePath(),
                        "Berhasil",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(parent,
                        "Gagal menyimpan PNG: " + ex.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public static void showReservationPassDialog(Component parent, RoomBooking booking) {
        if (booking == null || booking.getBookingId() <= 0) {
            JOptionPane.showMessageDialog(parent,
                    "Data reservasi tidak valid.",
                    "Tanda Reservasi",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        final BufferedImage cardImage;
        try {
            cardImage = generateReservationCardImage(booking);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent,
                    "Gagal membuat Tanda Reservasi: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        String rsvCode = RoomBookingService.formatReservationCode(booking.getBookingId());
        Window owner = parent != null ? SwingUtilities.getWindowAncestor(parent) : null;
        JDialog dialog = new JDialog(owner, "Tanda Reservasi - " + rsvCode, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setResizable(false);
        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(DesignSystem.SURFACE);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel cardLabel = new JLabel(createScaledIdCardIcon(cardImage, 600));
        cardLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton btnSavePng = new JButton("Simpan Tanda Reservasi (PNG)");
        DesignSystem.applyPrimaryButton(btnSavePng);
        btnSavePng.addActionListener(e -> saveReservationCardAsPng(dialog, booking, cardImage));

        JButton btnClose = new JButton("Tutup");
        DesignSystem.applySecondaryButton(btnClose);
        btnClose.addActionListener(e -> dialog.dispose());

        actions.add(btnSavePng);
        actions.add(btnClose);

        root.add(cardLabel);
        root.add(Box.createVerticalStrut(18));
        root.add(actions);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}
