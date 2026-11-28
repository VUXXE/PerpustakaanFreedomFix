package com.kelompok1.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.kelompok1.model.User;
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
        String email = user.getEmail() != null && !user.getEmail().isBlank() ? user.getEmail().trim() : "-";
        String phone = user.getPhone() != null && !user.getPhone().isBlank() ? user.getPhone().trim() : "-";

        BufferedImage qr = generateQrImage(memberCode, 196);
        BufferedImage card = new BufferedImage(ID_CARD_WIDTH, ID_CARD_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = card.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        // Card base with rounded clip
        RoundRectangle2D cardShape = new RoundRectangle2D.Double(0, 0, ID_CARD_WIDTH, ID_CARD_HEIGHT, 28, 28);
        g2.setClip(cardShape);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, ID_CARD_WIDTH, ID_CARD_HEIGHT);

        // Header gradient band
        int headerH = 104;
        GradientPaint headerGp = new GradientPaint(
                0, 0, DesignSystem.PRIMARY,
                ID_CARD_WIDTH, headerH, DesignSystem.PRIMARY_CONTAINER
        );
        g2.setPaint(headerGp);
        g2.fillRect(0, 0, ID_CARD_WIDTH, headerH);

        // Decorative subtle circle accent in header
        g2.setColor(new Color(255, 255, 255, 18));
        g2.fillOval(ID_CARD_WIDTH - 150, -60, 210, 210);
        g2.fillOval(ID_CARD_WIDTH - 230, 20, 120, 120);

        // Header logo + title
        int textStartX = 32;
        try {
            URL logoUrl = QrCodeHelper.class.getResource("/images/LOGO2.png");
            BufferedImage logo = logoUrl != null ? ImageIO.read(logoUrl) : null;
            if (logo != null) {
                int lh = 48;
                int lw = (logo.getWidth() * lh) / logo.getHeight();
                g2.drawImage(logo, 32, (headerH - lh) / 2, lw, lh, null);
                textStartX = 32 + lw + 14;
            }
        } catch (Exception ignored) {}

        g2.setColor(new Color(255, 210, 210));
        g2.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
        g2.drawString("KARTU ANGGOTA DIGITAL • SEUMUR HIDUP", textStartX, 42);

        g2.setColor(Color.WHITE);
        g2.setFont(DesignSystem.displayFont(20f, Font.BOLD));
        g2.drawString("PERPUSTAKAAN FREEDOM", textStartX, 68);

        // Status pill on top-right of header
        String statusLabel = isActive ? "AKTIF" : "NON-AKTIF";
        g2.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
        FontMetrics statusFm = g2.getFontMetrics();
        int pillW = statusFm.stringWidth(statusLabel) + 26;
        int pillX = ID_CARD_WIDTH - pillW - 32;
        g2.setColor(isActive ? new Color(0x1b7f37) : new Color(0xba1a1a));
        g2.fillRoundRect(pillX, 36, pillW, 30, 15, 15);
        g2.setColor(Color.WHITE);
        g2.drawString(statusLabel, pillX + 13, 55);

        // Left body: Member details
        int bodyX = 34;
        int bodyY = headerH + 34;

        // Initials avatar + Name
        String initial = fullName.substring(0, 1).toUpperCase();
        g2.setColor(new Color(0xfaeaec));
        g2.fillOval(bodyX, bodyY - 6, 48, 48);
        g2.setColor(DesignSystem.PRIMARY);
        g2.setFont(DesignSystem.displayFont(20f, Font.BOLD));
        FontMetrics initFm = g2.getFontMetrics();
        g2.drawString(initial, bodyX + (48 - initFm.stringWidth(initial)) / 2, bodyY + 25);

        g2.setColor(DesignSystem.ON_SURFACE);
        g2.setFont(DesignSystem.displayFont(21f, Font.BOLD));
        String displayName = ellipsize(fullName, g2.getFontMetrics(), 340);
        g2.drawString(displayName, bodyX + 62, bodyY + 14);

        g2.setColor(DesignSystem.PRIMARY);
        g2.setFont(DesignSystem.bodyFont(13f, Font.BOLD));
        g2.drawString(memberCode + "  •  " + category, bodyX + 62, bodyY + 36);

        // Divider line
        int divY = bodyY + 62;
        g2.setColor(DesignSystem.OUTLINE_VARIANT);
        g2.drawLine(bodyX, divY, 430, divY);

        // Detail rows
        drawDetailRow(g2, "Email", ellipsize(email, g2.getFontMetrics(), 270), bodyX, divY + 32);
        drawDetailRow(g2, "Telepon", ellipsize(phone, g2.getFontMetrics(), 270), bodyX, divY + 68);
        drawDetailRow(g2, "Kategori", category, bodyX, divY + 104);

        // Right body: QR container
        int qrBoxSize = 216;
        int qrBoxX = ID_CARD_WIDTH - qrBoxSize - 32;
        int qrBoxY = headerH + 26;
        g2.setColor(DesignSystem.SURFACE_CONTAINER_LOW);
        g2.fillRoundRect(qrBoxX, qrBoxY, qrBoxSize, qrBoxSize + 34, 18, 18);
        g2.setColor(DesignSystem.OUTLINE_VARIANT);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRoundRect(qrBoxX, qrBoxY, qrBoxSize, qrBoxSize + 34, 18, 18);

        g2.setColor(Color.WHITE);
        g2.fillRoundRect(qrBoxX + 10, qrBoxY + 10, qr.getWidth(), qr.getHeight(), 10, 10);
        g2.drawImage(qr, qrBoxX + 10, qrBoxY + 10, null);

        g2.setColor(DesignSystem.ON_SURFACE_VARIANT);
        g2.setFont(DesignSystem.bodyFont(10.5f, Font.BOLD));
        String scanCap = "SCAN UNTUK CHECK-IN";
        FontMetrics capFm = g2.getFontMetrics();
        g2.drawString(scanCap, qrBoxX + (qrBoxSize - capFm.stringWidth(scanCap)) / 2, qrBoxY + qrBoxSize + 20);

        // Footer bar
        g2.setColor(DesignSystem.SURFACE_CONTAINER_LOW);
        g2.fillRect(0, ID_CARD_HEIGHT - 44, ID_CARD_WIDTH, 44);
        g2.setColor(DesignSystem.ON_SURFACE_VARIANT);
        g2.setFont(DesignSystem.bodyFont(11f, Font.PLAIN));
        g2.drawString("Berlaku seumur hidup untuk check-in kunjungan, baca di tempat (open access) & ruang diskusi.", 32, ID_CARD_HEIGHT - 18);

        // Subtle outer border
        g2.setClip(null);
        g2.setColor(DesignSystem.OUTLINE_VARIANT);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(0, 0, ID_CARD_WIDTH - 1, ID_CARD_HEIGHT - 1, 28, 28);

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
        JDialog dialog = new JDialog(owner, "ID Card Digital — " + memberCode, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setResizable(false);

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(DesignSystem.SURFACE);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        // Display scaled preview cleanly while saving full-resolution PNG
        int previewW = 600;
        int previewH = (ID_CARD_HEIGHT * previewW) / ID_CARD_WIDTH;
        Image previewScaled = cardImage.getScaledInstance(previewW, previewH, Image.SCALE_SMOOTH);
        JLabel cardLabel = new JLabel(new ImageIcon(previewScaled));
        cardLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton btnSavePng = new JButton("Simpan ID Card (PNG)");
        DesignSystem.applyPrimaryButton(btnSavePng);
        btnSavePng.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Simpan ID Card Digital");
            chooser.setSelectedFile(new File(memberCode + "-id-card.png"));
            chooser.setFileFilter(new FileNameExtensionFilter("PNG Image (*.png)", "png"));
            if (chooser.showSaveDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                File target = chooser.getSelectedFile();
                if (!target.getName().toLowerCase().endsWith(".png")) {
                    target = new File(target.getParentFile(), target.getName() + ".png");
                }
                try {
                    ImageIO.write(cardImage, "PNG", target);
                    JOptionPane.showMessageDialog(dialog,
                            "ID Card Digital tersimpan di:\n" + target.getAbsolutePath(),
                            "Berhasil",
                            JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dialog,
                            "Gagal menyimpan PNG: " + ex.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        });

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
