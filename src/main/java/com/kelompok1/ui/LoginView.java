package com.kelompok1.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.icons.FlatSearchIcon;
import com.kelompok1.model.User;
import com.kelompok1.service.UserService;
import com.kelompok1.service.VisitService;
import com.kelompok1.util.DesignSystem;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class LoginView extends JFrame {

    private static final String CARD_LOGIN = "LOGIN";
    private static final String CARD_SCAN = "SCAN";
    private static final String CARD_REGISTER = "REGISTER";

    private static final Color SUCCESS_BG = new Color(0xe8f5e9);
    private static final Color SUCCESS_BORDER = new Color(0xa5d6a7);
    private static final Color ERROR_BG = new Color(0xffebee);
    private static final Color ERROR_BORDER = new Color(0xef9a9a);

    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JButton btnLogin;
    private JLabel lblError;

    private JTextField txtScanMember;
    private JButton btnScanCheckIn;
    private JButton btnToggleCamera;
    private JPanel previewBanner;
    private JLabel lblScanPreview;
    private JPanel feedbackBanner;
    private JLabel lblScanFeedback;
    private MemberAutocompleteHelper.Controller scanAutocomplete;

    private JTextField txtRegFullName;
    private JTextField txtRegUsername;
    private JTextField txtRegEmail;
    private JComboBox<String> comboRegCategory;
    private JPasswordField txtRegPassword;
    private JButton btnRegister;
    private JLabel lblRegFeedback;

    private JButton btnModeLogin;
    private JButton btnModeScan;
    private JButton btnModeRegister;
    private CardLayout modeCardLayout;
    private JPanel modeCardPanel;
    private JPanel rightPanel;
    private String activeMode = CARD_LOGIN;

    private final CameraQrScanner cameraScanner = new CameraQrScanner();
    private volatile BufferedImage cameraFrame = null;
    private boolean cameraStarting = false;

    private final UserService userService;
    private final VisitService visitService;

    public LoginView() {
        this.userService = new UserService();
        this.visitService = new VisitService();
        setTitle(DesignSystem.APP_TITLE);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1040, 660);
        setLocationRelativeTo(null);
        setResizable(false);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cameraScanner.stop();
            }
        });
        initComponents();
    }

    private void initComponents() {
        JPanel mainPanel = new JPanel(new GridLayout(1, 2));
        mainPanel.setBackground(DesignSystem.SURFACE);

        // ═══════════════════════════════════════
        //  LEFT — Login & Visitor Check-in Modes
        // ═══════════════════════════════════════
        JPanel leftPanel = new JPanel(new GridBagLayout());
        leftPanel.setBackground(DesignSystem.SURFACE_CONTAINER_LOWEST);

        JPanel containerPanel = new JPanel();
        containerPanel.setLayout(new BoxLayout(containerPanel, BoxLayout.Y_AXIS));
        containerPanel.setBackground(DesignSystem.SURFACE_CONTAINER_LOWEST);
        containerPanel.setBorder(BorderFactory.createEmptyBorder(16, 32, 16, 32));

        // Logo / Title
        JLabel lblTitle = new JLabel(DesignSystem.APP_TITLE);
        lblTitle.setFont(DesignSystem.displayFont(24f, Font.BOLD));
        lblTitle.setForeground(DesignSystem.ON_SURFACE);
        try {
            java.net.URL logoUrl = getClass().getResource("/images/LOGO.png");
            java.awt.image.BufferedImage img = logoUrl != null
                    ? javax.imageio.ImageIO.read(logoUrl)
                    : javax.imageio.ImageIO.read(new java.io.File("LOGO.png"));
            if (img != null) {
                int targetWidth = 220;
                int targetHeight = (img.getHeight() * targetWidth) / img.getWidth();
                java.awt.Image scaled = img.getScaledInstance(targetWidth, targetHeight, java.awt.Image.SCALE_SMOOTH);
                lblTitle.setIcon(new ImageIcon(scaled));
                lblTitle.setText("");
            }
        } catch (Exception ignored) {}
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Segmented Mode Switcher (Masuk Akun | Scan Pengunjung | Daftar Anggota)
        JPanel switcherPanel = new JPanel(new GridLayout(1, 3, 4, 0));
        switcherPanel.setBackground(DesignSystem.SURFACE_CONTAINER);
        switcherPanel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        switcherPanel.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        switcherPanel.setPreferredSize(new Dimension(100, 44));
        switcherPanel.setMinimumSize(new Dimension(100, 44));
        switcherPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        switcherPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnModeLogin = new JButton("Masuk");
        btnModeScan = new JButton("Scan QR");
        btnModeRegister = new JButton("Daftar");
        btnModeLogin.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        btnModeScan.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        btnModeRegister.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        btnModeLogin.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnModeScan.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnModeRegister.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        btnModeLogin.addActionListener(e -> switchMode(CARD_LOGIN));
        btnModeScan.addActionListener(e -> switchMode(CARD_SCAN));
        btnModeRegister.addActionListener(e -> switchMode(CARD_REGISTER));

        switcherPanel.add(btnModeLogin);
        switcherPanel.add(btnModeScan);
        switcherPanel.add(btnModeRegister);

        // Card Container
        modeCardLayout = new CardLayout();
        modeCardPanel = new JPanel(modeCardLayout);
        modeCardPanel.setOpaque(false);
        modeCardPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        modeCardPanel.add(buildLoginCard(), CARD_LOGIN);
        modeCardPanel.add(buildScanCard(), CARD_SCAN);
        modeCardPanel.add(buildRegisterCard(), CARD_REGISTER);

        containerPanel.add(lblTitle);
        containerPanel.add(Box.createVerticalStrut(18));
        containerPanel.add(switcherPanel);
        containerPanel.add(Box.createVerticalStrut(20));
        containerPanel.add(modeCardPanel);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.weightx = 1.0; gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 20, 0, 20);
        leftPanel.add(containerPanel, gbc);

        // ═══════════════════════════════════════
        //  RIGHT — Context-aware Brand & Kiosk Panel
        // ═══════════════════════════════════════
        rightPanel = new JPanel() {
            private Image bgImage;
            private final String todayText = LocalDate.now().format(
                    DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Locale.forLanguageTag("id-ID"))
            );

            {
                try {
                    java.net.URL imgUrl = getClass().getResource("/images/login_bg.png");
                    if (imgUrl != null) bgImage = new ImageIcon(imgUrl).getImage();
                } catch (Exception ignored) {}
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                if (CARD_SCAN.equals(activeMode) && (cameraFrame != null || cameraStarting)) {
                    if (cameraFrame != null) {
                        drawCoverImage(g2, cameraFrame);
                    } else {
                        g2.setColor(new Color(18, 18, 20));
                        g2.fillRect(0, 0, getWidth(), getHeight());
                    }

                    // Subtle vignette for overlay readability
                    GradientPaint camOverlay = new GradientPaint(
                            0, 0, new Color(0, 0, 0, 95),
                            0, getHeight(), new Color(0, 0, 0, 150)
                    );
                    g2.setPaint(camOverlay);
                    g2.fillRect(0, 0, getWidth(), getHeight());

                    // Top-left live camera badge
                    String liveText = cameraFrame != null ? "● KAMERA QR AKTIF" : "MENYIAPKAN KAMERA...";
                    g2.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
                    FontMetrics liveFm = g2.getFontMetrics();
                    int liveW = liveFm.stringWidth(liveText) + 24;
                    g2.setColor(cameraFrame != null ? new Color(134, 0, 13, 215) : new Color(40, 40, 44, 215));
                    g2.fillRoundRect(32, 28, liveW, 28, 14, 14);
                    g2.setColor(Color.WHITE);
                    g2.drawString(liveText, 44, 46);

                    // Center ID card viewfinder brackets (matching 720x440 card aspect ratio)
                    int boxW = Math.min(360, getWidth() - 64);
                    int boxH = (boxW * QrCodeHelper.ID_CARD_HEIGHT) / QrCodeHelper.ID_CARD_WIDTH;
                    int bx = (getWidth() - boxW) / 2;
                    int by = (getHeight() - boxH) / 2 - 10;
                    int corner = 28;
                    g2.setColor(new Color(255, 255, 255, 220));
                    g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    // Top-left
                    g2.drawLine(bx, by + corner, bx, by);
                    g2.drawLine(bx, by, bx + corner, by);
                    // Top-right
                    g2.drawLine(bx + boxW - corner, by, bx + boxW, by);
                    g2.drawLine(bx + boxW, by, bx + boxW, by + corner);
                    // Bottom-left
                    g2.drawLine(bx, by + boxH - corner, bx, by + boxH);
                    g2.drawLine(bx, by + boxH, bx + corner, by + boxH);
                    // Bottom-right
                    g2.drawLine(bx + boxW - corner, by + boxH, bx + boxW, by + boxH);
                    g2.drawLine(bx + boxW, by + boxH - corner, bx + boxW, by + boxH);

                    // Bottom instruction pill
                    String hint = "Arahkan QR Code kartu anggota ke dalam kotak";
                    g2.setFont(DesignSystem.bodyFont(12.5f, Font.BOLD));
                    FontMetrics hintFm = g2.getFontMetrics();
                    int hintW = hintFm.stringWidth(hint) + 32;
                    int hx = (getWidth() - hintW) / 2;
                    int hy = getHeight() - 62;
                    g2.setColor(new Color(0, 0, 0, 165));
                    g2.fillRoundRect(hx, hy, hintW, 34, 17, 17);
                    g2.setColor(Color.WHITE);
                    g2.drawString(hint, hx + 16, hy + 22);

                    g2.dispose();
                    return;
                }

                if (bgImage != null) {
                    drawCoverImage(g2, bgImage);
                } else {
                    GradientPaint gp = new GradientPaint(
                            0, 0, DesignSystem.PRIMARY,
                            0, getHeight(), new Color(0x1a0003)
                    );
                    g2.setPaint(gp);
                    g2.fillRect(0, 0, getWidth(), getHeight());
                }

                // Rich vertical gradient overlay for crisp editorial readability
                GradientPaint overlay = new GradientPaint(
                        0, 0, new Color(25, 8, 10, 115),
                        0, getHeight(), new Color(18, 4, 6, 210)
                );
                g2.setPaint(overlay);
                g2.fillRect(0, 0, getWidth(), getHeight());

                int padX = 44;
                int maxTextWidth = getWidth() - (padX * 2);

                // Top-left date pill
                g2.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
                FontMetrics dateFm = g2.getFontMetrics();
                int pillW = dateFm.stringWidth(todayText) + 24;
                g2.setColor(new Color(255, 255, 255, 32));
                g2.fillRoundRect(padX, 36, pillW, 28, 14, 14);
                g2.setColor(new Color(255, 255, 255, 225));
                g2.drawString(todayText, padX + 12, 54);

                // Bottom editorial block
                int baseBottomY = getHeight() - 54;
                String subcopy;
                String headline;
                String badge;
                if (CARD_SCAN.equals(activeMode)) {
                    badge = "KIOSK KUNJUNGAN HARIAN";
                    headline = "Check-in Pengunjung";
                    subcopy = "Scan kartu anggota untuk mencatat kunjungan harian sebelum membaca di tempat atau menggunakan ruang diskusi.";
                } else if (CARD_REGISTER.equals(activeMode)) {
                    badge = "KEANGGOTAAN SEUMUR HIDUP";
                    headline = "Daftar Anggota Baru";
                    subcopy = "Pendaftaran tanpa masa kedaluwarsa. Nikmati akses baca di tempat (open access), Wi-Fi, & ruang diskusi 8 orang.";
                } else {
                    badge = "LAYANAN BACA DI TEMPAT (OPEN ACCESS)";
                    headline = "Perpustakaan Freedom";
                    subcopy = "Bebas membaca seluruh koleksi di tempat tanpa peminjaman ke luar, dilengkapi Wi-Fi gratis & ruang diskusi berkapasitas 8 orang.";
                }

                g2.setFont(DesignSystem.bodyFont(13.5f, Font.PLAIN));
                java.util.List<String> lines = wrapText(subcopy, g2.getFontMetrics(), maxTextWidth);
                int lineHeight = g2.getFontMetrics().getHeight() + 2;
                int subStartY = baseBottomY - (lines.size() - 1) * lineHeight;
                g2.setColor(new Color(255, 255, 255, 200));
                for (int i = 0; i < lines.size(); i++) {
                    g2.drawString(lines.get(i), padX, subStartY + (i * lineHeight));
                }

                // Headline
                g2.setFont(DesignSystem.displayFont(28f, Font.BOLD));
                g2.setColor(Color.WHITE);
                int headlineY = subStartY - 26;
                g2.drawString(headline, padX, headlineY);

                // Institutional tag above headline
                g2.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
                g2.setColor(new Color(255, 196, 196));
                g2.drawString(badge, padX, headlineY - 34);

                g2.dispose();
            }

            private void drawCoverImage(Graphics2D g2, Image img) {
                double pa = (double) getWidth() / getHeight();
                double ia = (double) img.getWidth(null) / img.getHeight(null);
                int w, h, x, y;
                if (pa > ia) { w = getWidth(); h = (int)(getWidth() / ia); x = 0; y = (getHeight() - h) / 2; }
                else         { h = getHeight(); w = (int)(getHeight() * ia); y = 0; x = (getWidth() - w) / 2; }
                g2.drawImage(img, x, y, w, h, this);
            }

            private java.util.List<String> wrapText(String text, FontMetrics fm, int maxWidth) {
                java.util.List<String> lines = new java.util.ArrayList<>();
                StringBuilder current = new StringBuilder();
                for (String word : text.split(" ")) {
                    String candidate = current.isEmpty() ? word : current + " " + word;
                    if (fm.stringWidth(candidate) <= maxWidth) {
                        current.setLength(0);
                        current.append(candidate);
                    } else {
                        if (!current.isEmpty()) lines.add(current.toString());
                        current.setLength(0);
                        current.append(word);
                    }
                }
                if (!current.isEmpty()) lines.add(current.toString());
                return lines;
            }
        };
        rightPanel.setBackground(DesignSystem.PRIMARY);

        mainPanel.add(leftPanel);
        mainPanel.add(rightPanel);

        setLayout(new BorderLayout());
        add(mainPanel, BorderLayout.CENTER);

        switchMode(CARD_LOGIN);
    }

    private JPanel buildLoginCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setOpaque(false);

        JLabel lblHeading = new JLabel("Selamat Datang");
        lblHeading.setFont(DesignSystem.displayFont(20f, Font.BOLD));
        lblHeading.setForeground(DesignSystem.ON_SURFACE);
        lblHeading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblSubtitle = new JLabel("Masuk ke akun Anda untuk melanjutkan");
        lblSubtitle.setFont(DesignSystem.bodyFont(13f, Font.PLAIN));
        lblSubtitle.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        lblSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblUser = new JLabel("Nama Pengguna");
        lblUser.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblUser.setForeground(DesignSystem.ON_SURFACE);
        lblUser.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtUsername = new JTextField(20);
        txtUsername.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan nama pengguna");
        txtUsername.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        txtUsername.putClientProperty(FlatClientProperties.STYLE, "margin: 8, 12, 8, 12; arc: 10; focusedBorderColor: #86000d; focusColor: #86000d33");
        txtUsername.setPreferredSize(new Dimension(100, 44));
        txtUsername.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        txtUsername.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblPass = new JLabel("Kata Sandi");
        lblPass.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblPass.setForeground(DesignSystem.ON_SURFACE);
        lblPass.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtPassword = new JPasswordField(20);
        txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan kata sandi");
        txtPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true; margin: 8, 12, 8, 12; arc: 10; focusedBorderColor: #86000d; focusColor: #86000d33");
        txtPassword.setPreferredSize(new Dimension(100, 44));
        txtPassword.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        txtPassword.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblError = new JLabel(" ");
        lblError.setFont(DesignSystem.bodyFont(12f, Font.PLAIN));
        lblError.setForeground(DesignSystem.ERROR);
        lblError.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnLogin = new JButton("Masuk");
        btnLogin.setFont(DesignSystem.bodyFont(14f, Font.BOLD));
        DesignSystem.applyPrimaryButton(btnLogin);
        btnLogin.putClientProperty(FlatClientProperties.STYLE,
                "background: #86000d; foreground: #ffffff; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; " +
                "default.borderWidth: 0; default.background: #86000d; default.foreground: #ffffff; " +
                "arc: 10; margin: 10, 18, 10, 18; font: bold");
        btnLogin.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnLogin.setPreferredSize(new Dimension(100, 46));
        btnLogin.setMinimumSize(new Dimension(100, 46));
        btnLogin.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        btnLogin.addActionListener(this::handleLogin);

        card.add(lblHeading);
        card.add(Box.createVerticalStrut(4));
        card.add(lblSubtitle);
        card.add(Box.createVerticalStrut(20));
        card.add(lblUser);
        card.add(Box.createVerticalStrut(6));
        card.add(txtUsername);
        card.add(Box.createVerticalStrut(14));
        card.add(lblPass);
        card.add(Box.createVerticalStrut(6));
        card.add(txtPassword);
        card.add(Box.createVerticalStrut(8));
        card.add(lblError);
        card.add(Box.createVerticalStrut(10));
        card.add(btnLogin);
        return card;
    }

    private JPanel buildScanCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setOpaque(false);

        JLabel lblHeading = new JLabel("Check-in Pengunjung");
        lblHeading.setFont(DesignSystem.displayFont(20f, Font.BOLD));
        lblHeading.setForeground(DesignSystem.ON_SURFACE);
        lblHeading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblSubtitle = new JLabel("Scan kartu atau ketik Kode/ID Anggota tanpa perlu login");
        lblSubtitle.setFont(DesignSystem.bodyFont(12.5f, Font.PLAIN));
        lblSubtitle.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        lblSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblMember = new JLabel("Kode / ID Anggota*");
        lblMember.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblMember.setForeground(DesignSystem.ON_SURFACE);
        lblMember.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtScanMember = new JTextField(20);
        txtScanMember.setFont(DesignSystem.bodyFont(13.5f, Font.PLAIN));
        txtScanMember.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Scan kartu atau ketik Kode (misal: MEM-0001)");
        txtScanMember.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, new FlatSearchIcon());
        txtScanMember.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        txtScanMember.putClientProperty(FlatClientProperties.STYLE, "margin: 8, 12, 8, 12; arc: 10; focusedBorderColor: #86000d; focusColor: #86000d33");
        txtScanMember.setPreferredSize(new Dimension(100, 44));
        txtScanMember.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        txtScanMember.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Styled member preview strip
        previewBanner = new JPanel(new BorderLayout());
        previewBanner.setBackground(DesignSystem.SURFACE_CONTAINER_LOW);
        previewBanner.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        previewBanner.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        previewBanner.setPreferredSize(new Dimension(100, 38));
        previewBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        previewBanner.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblScanPreview = new JLabel("Siap menerima scan kartu anggota.");
        lblScanPreview.setFont(DesignSystem.bodyFont(11.5f, Font.PLAIN));
        lblScanPreview.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        previewBanner.add(lblScanPreview, BorderLayout.CENTER);

        btnScanCheckIn = new JButton("Catat Kunjungan");
        btnScanCheckIn.setFont(DesignSystem.bodyFont(14f, Font.BOLD));
        DesignSystem.applyPrimaryButton(btnScanCheckIn);
        btnScanCheckIn.putClientProperty(FlatClientProperties.STYLE,
                "background: #86000d; foreground: #ffffff; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; " +
                "default.borderWidth: 0; default.background: #86000d; default.foreground: #ffffff; " +
                "arc: 10; margin: 10, 18, 10, 18; font: bold");
        btnScanCheckIn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnScanCheckIn.setPreferredSize(new Dimension(100, 46));
        btnScanCheckIn.setMinimumSize(new Dimension(100, 46));
        btnScanCheckIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        btnScanCheckIn.addActionListener(e -> handleQuickCheckIn());

        btnToggleCamera = new JButton("Matikan Kamera QR");
        btnToggleCamera.setFont(DesignSystem.bodyFont(12.5f, Font.BOLD));
        DesignSystem.applySecondaryButton(btnToggleCamera);
        btnToggleCamera.putClientProperty(FlatClientProperties.STYLE,
                "background: #f2f4f6; foreground: #191c1e; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; arc: 10; margin: 8, 16, 8, 16");
        btnToggleCamera.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnToggleCamera.setPreferredSize(new Dimension(100, 38));
        btnToggleCamera.setMinimumSize(new Dimension(100, 38));
        btnToggleCamera.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnToggleCamera.addActionListener(e -> toggleCameraFeed());

        // Feedback toast banner
        feedbackBanner = new JPanel(new BorderLayout());
        feedbackBanner.setOpaque(true);
        feedbackBanner.setBackground(DesignSystem.SURFACE_CONTAINER_LOWEST);
        feedbackBanner.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        feedbackBanner.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        feedbackBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        feedbackBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
        feedbackBanner.setVisible(false);

        lblScanFeedback = new JLabel(" ");
        lblScanFeedback.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        feedbackBanner.add(lblScanFeedback, BorderLayout.CENTER);

        scanAutocomplete = MemberAutocompleteHelper.attach(
                txtScanMember, null, lblScanPreview,
                visitService, userService, this::handleQuickCheckIn
        );

        card.add(lblHeading);
        card.add(Box.createVerticalStrut(4));
        card.add(lblSubtitle);
        card.add(Box.createVerticalStrut(16));
        card.add(lblMember);
        card.add(Box.createVerticalStrut(6));
        card.add(txtScanMember);
        card.add(Box.createVerticalStrut(8));
        card.add(previewBanner);
        card.add(Box.createVerticalStrut(14));
        card.add(btnScanCheckIn);
        card.add(Box.createVerticalStrut(8));
        card.add(btnToggleCamera);
        card.add(Box.createVerticalStrut(10));
        card.add(feedbackBanner);
        return card;
    }

    private JPanel buildRegisterCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setOpaque(false);

        JLabel lblHeading = new JLabel("Daftar Anggota");
        lblHeading.setFont(DesignSystem.displayFont(20f, Font.BOLD));
        lblHeading.setForeground(DesignSystem.ON_SURFACE);
        lblHeading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblSubtitle = new JLabel("Berlaku seumur hidup tanpa masa kedaluwarsa");
        lblSubtitle.setFont(DesignSystem.bodyFont(13f, Font.PLAIN));
        lblSubtitle.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        lblSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtRegFullName = createRegField("Masukkan nama lengkap");
        JPanel fullNameBlock = wrapLabeledField("Nama Lengkap*", txtRegFullName);
        fullNameBlock.setAlignmentX(Component.LEFT_ALIGNMENT);
        fullNameBlock.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));

        txtRegUsername = createRegField("Nama pengguna");
        txtRegPassword = new JPasswordField();
        txtRegPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Buat kata sandi");
        txtRegPassword.putClientProperty(FlatClientProperties.STYLE,
                "showRevealButton: true; margin: 8, 12, 8, 12; arc: 10; focusedBorderColor: #86000d; focusColor: #86000d33");
        txtRegPassword.setPreferredSize(new Dimension(100, 42));

        JPanel rowAccount = new JPanel(new GridLayout(1, 2, 12, 0));
        rowAccount.setOpaque(false);
        rowAccount.setAlignmentX(Component.LEFT_ALIGNMENT);
        rowAccount.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        rowAccount.add(wrapLabeledField("Nama Pengguna*", txtRegUsername));
        rowAccount.add(wrapLabeledField("Kata Sandi*", txtRegPassword));

        txtRegEmail = createRegField("email@contoh.com");
        comboRegCategory = new JComboBox<>(User.VISITOR_CATEGORIES);
        comboRegCategory.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; focusedBorderColor: #86000d; focusColor: #86000d33");
        comboRegCategory.setPreferredSize(new Dimension(100, 42));

        JPanel rowContact = new JPanel(new GridLayout(1, 2, 12, 0));
        rowContact.setOpaque(false);
        rowContact.setAlignmentX(Component.LEFT_ALIGNMENT);
        rowContact.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        rowContact.add(wrapLabeledField("Email*", txtRegEmail));
        rowContact.add(wrapLabeledField("Kategori*", comboRegCategory));

        lblRegFeedback = new JLabel(" ");
        lblRegFeedback.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblRegFeedback.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnRegister = new JButton("Daftar");
        btnRegister.setFont(DesignSystem.bodyFont(14f, Font.BOLD));
        DesignSystem.applyPrimaryButton(btnRegister);
        btnRegister.putClientProperty(FlatClientProperties.STYLE,
                "background: #86000d; foreground: #ffffff; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; " +
                "default.borderWidth: 0; default.background: #86000d; default.foreground: #ffffff; " +
                "arc: 10; margin: 10, 18, 10, 18; font: bold");
        btnRegister.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnRegister.setPreferredSize(new Dimension(100, 46));
        btnRegister.setMinimumSize(new Dimension(100, 46));
        btnRegister.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        btnRegister.addActionListener(e -> handleSelfRegister());

        card.add(lblHeading);
        card.add(Box.createVerticalStrut(4));
        card.add(lblSubtitle);
        card.add(Box.createVerticalStrut(18));
        card.add(fullNameBlock);
        card.add(Box.createVerticalStrut(12));
        card.add(rowAccount);
        card.add(Box.createVerticalStrut(12));
        card.add(rowContact);
        card.add(Box.createVerticalStrut(10));
        card.add(lblRegFeedback);
        card.add(Box.createVerticalStrut(10));
        card.add(btnRegister);
        return card;
    }

    private JTextField createRegField(String placeholder) {
        JTextField tf = new JTextField();
        tf.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        tf.putClientProperty(FlatClientProperties.STYLE,
                "margin: 8, 12, 8, 12; arc: 10; focusedBorderColor: #86000d; focusColor: #86000d33");
        tf.setPreferredSize(new Dimension(100, 42));
        return tf;
    }

    private JPanel wrapLabeledField(String label, JComponent field) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lbl.setForeground(DesignSystem.ON_SURFACE);
        p.add(lbl, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private void handleSelfRegister() {
        String fullName = txtRegFullName.getText().trim();
        String username = txtRegUsername.getText().trim();
        String email = txtRegEmail.getText().trim();
        String category = (String) comboRegCategory.getSelectedItem();
        String password = new String(txtRegPassword.getPassword());

        if (fullName.isEmpty() || username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            lblRegFeedback.setForeground(DesignSystem.ERROR);
            lblRegFeedback.setText("✕ Nama lengkap, username, email, dan kata sandi wajib diisi.");
            return;
        }

        btnRegister.setEnabled(false);
        User newUser = new User();
        newUser.setFullName(fullName);
        newUser.setUsername(username);
        newUser.setEmail(email);
        newUser.setPhone("");
        newUser.setVisitorCategory(category != null ? category : "Umum");
        newUser.setPasswordHash(password);
        newUser.setAddress("");
        newUser.setRole("Member");
        newUser.setStatus("Active");

        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            String errMsg = null;

            @Override
            protected Boolean doInBackground() {
                try {
                    return userService.addUser(newUser);
                } catch (Exception ex) {
                    errMsg = ex.getMessage();
                    return false;
                }
            }

            @Override
            protected void done() {
                btnRegister.setEnabled(true);
                try {
                    if (Boolean.TRUE.equals(get())) {
                        lblRegFeedback.setForeground(DesignSystem.SUCCESS);
                        lblRegFeedback.setText("✓ Terdaftar! Kode Anggota Anda: " + newUser.getMemberCode());
                        txtRegFullName.setText("");
                        txtRegUsername.setText("");
                        txtRegEmail.setText("");
                        txtRegPassword.setText("");
                        QrCodeHelper.showMemberIdCardDialog(LoginView.this, newUser);
                    } else {
                        lblRegFeedback.setForeground(DesignSystem.ERROR);
                        lblRegFeedback.setText("<html>✕ Gagal mendaftar: " + (errMsg != null ? errMsg : "Username/Email mungkin sudah terdaftar.") + "</html>");
                    }
                } catch (Exception ex) {
                    lblRegFeedback.setForeground(DesignSystem.ERROR);
                    lblRegFeedback.setText("✕ Terjadi kesalahan: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void switchMode(String mode) {
        modeCardLayout.show(modeCardPanel, mode);
        activeMode = mode;

        styleSwitcherButton(btnModeLogin, CARD_LOGIN.equals(mode));
        styleSwitcherButton(btnModeScan, CARD_SCAN.equals(mode));
        styleSwitcherButton(btnModeRegister, CARD_REGISTER.equals(mode));

        if (rightPanel != null) {
            rightPanel.repaint();
        }

        if (CARD_SCAN.equals(mode)) {
            getRootPane().setDefaultButton(btnScanCheckIn);
            startCameraFeed();
            SwingUtilities.invokeLater(() -> txtScanMember.requestFocusInWindow());
        } else if (CARD_REGISTER.equals(mode)) {
            stopCameraFeed();
            getRootPane().setDefaultButton(btnRegister);
            SwingUtilities.invokeLater(() -> txtRegFullName.requestFocusInWindow());
        } else {
            stopCameraFeed();
            getRootPane().setDefaultButton(btnLogin);
            SwingUtilities.invokeLater(() -> txtUsername.requestFocusInWindow());
        }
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
        rightPanel.repaint();

        cameraScanner.start(
                frame -> {
                    cameraStarting = false;
                    cameraFrame = frame;
                    rightPanel.repaint();
                },
                decodedText -> {
                    if (!CARD_SCAN.equals(activeMode)) return;
                    scanAutocomplete.setTextSilently(decodedText);
                    lblScanPreview.setText("QR Terbaca: " + decodedText);
                    handleQuickCheckIn();
                },
                errorMessage -> {
                    cameraStarting = false;
                    cameraFrame = null;
                    btnToggleCamera.setText("Aktifkan Kamera QR");
                    rightPanel.repaint();
                    showScanFeedback(false, errorMessage);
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
        if (rightPanel != null) {
            rightPanel.repaint();
        }
    }

    private void styleSwitcherButton(JButton btn, boolean active) {
        if (active) {
            btn.putClientProperty(FlatClientProperties.STYLE,
                    "background: #86000d; foreground: #ffffff; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; arc: 9; margin: 6, 12, 6, 12; font: bold");
        } else {
            btn.putClientProperty(FlatClientProperties.STYLE,
                    "background: #eceef0; foreground: #5b403d; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; arc: 9; margin: 6, 12, 6, 12");
        }
    }

    private void showScanFeedback(boolean success, String message) {
        feedbackBanner.setBackground(success ? SUCCESS_BG : ERROR_BG);
        feedbackBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(success ? SUCCESS_BORDER : ERROR_BORDER, 1, true),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        lblScanFeedback.setForeground(success ? DesignSystem.SUCCESS : DesignSystem.ERROR);
        lblScanFeedback.setText("<html>" + (success ? "✓ " : "✕ ") + message + "</html>");
        feedbackBanner.setVisible(true);
        feedbackBanner.revalidate();
    }

    private void handleQuickCheckIn() {
        String input = txtScanMember.getText().trim();

        if (input.isEmpty()) {
            showScanFeedback(false, "Masukkan atau scan Kode/ID Anggota terlebih dahulu.");
            txtScanMember.putClientProperty(FlatClientProperties.OUTLINE, "error");
            txtScanMember.requestFocusInWindow();
            return;
        }

        txtScanMember.putClientProperty(FlatClientProperties.OUTLINE, null);
        btnScanCheckIn.setEnabled(false);

        SwingWorker<VisitService.CheckInResult, Void> worker = new SwingWorker<>() {
            @Override
            protected VisitService.CheckInResult doInBackground() {
                return visitService.checkIn(input, null);
            }

            @Override
            protected void done() {
                btnScanCheckIn.setEnabled(true);
                try {
                    VisitService.CheckInResult res = get();
                    if (res.success) {
                        showScanFeedback(true, res.message);
                        scanAutocomplete.clearInput("Siap menerima scan kartu anggota berikutnya.");
                    } else {
                        showScanFeedback(false, res.message);
                        txtScanMember.selectAll();
                    }
                } catch (Exception ex) {
                    showScanFeedback(false, "Gagal mencatat kunjungan: " + ex.getMessage());
                }
                txtScanMember.requestFocusInWindow();
            }
        };
        worker.execute();
    }

    private void handleLogin(ActionEvent e) {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            showError("Kolom input tidak boleh kosong.");
            return;
        }

        lblError.setText(" ");

        try {
            User user = userService.authenticate(username, password);
            if (user != null) {
                txtUsername.putClientProperty(FlatClientProperties.OUTLINE, null);
                txtPassword.putClientProperty(FlatClientProperties.OUTLINE, null);
                if ("Admin".equalsIgnoreCase(user.getRole())) {
                    new AdminDashboard(user).setVisible(true);
                } else {
                    new MemberDashboard(user).setVisible(true);
                }
                stopCameraFeed();
                LoginView.this.dispose();
            } else {
                showError("Nama pengguna atau kata sandi salah.");
            }
        } catch (Exception ex) {
            showError("Kesalahan saat menghubungkan ke database.");
            ex.printStackTrace();
        }
    }

    private void showError(String message) {
        lblError.setText(message);
        txtUsername.putClientProperty(FlatClientProperties.OUTLINE, "error");
        txtPassword.putClientProperty(FlatClientProperties.OUTLINE, "error");
    }
}
