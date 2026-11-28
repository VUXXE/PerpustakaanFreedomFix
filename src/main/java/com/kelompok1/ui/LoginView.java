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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class LoginView extends JFrame {

    private static final String CARD_LOGIN = "LOGIN";
    private static final String CARD_SCAN = "SCAN";

    private static final Color SUCCESS_BG = new Color(0xe8f5e9);
    private static final Color SUCCESS_BORDER = new Color(0xa5d6a7);
    private static final Color ERROR_BG = new Color(0xffebee);
    private static final Color ERROR_BORDER = new Color(0xef9a9a);

    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JButton btnLogin;
    private JLabel lblError;

    private JTextField txtScanMember;
    private JComboBox<String> comboScanCategory;
    private JButton btnScanCheckIn;
    private JPanel previewBanner;
    private JLabel lblScanPreview;
    private JPanel feedbackBanner;
    private JLabel lblScanFeedback;
    private JLabel lblTodayVisitsBadge;
    private MemberAutocompleteHelper.Controller scanAutocomplete;

    private JButton btnModeLogin;
    private JButton btnModeScan;
    private CardLayout modeCardLayout;
    private JPanel modeCardPanel;
    private JPanel rightPanel;
    private boolean isScanMode = false;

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
        containerPanel.setBorder(BorderFactory.createEmptyBorder(16, 44, 16, 44));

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

        // Segmented Mode Switcher (Masuk Akun | Scan Pengunjung)
        JPanel switcherPanel = new JPanel(new GridLayout(1, 2, 6, 0));
        switcherPanel.setBackground(DesignSystem.SURFACE_CONTAINER_LOW);
        switcherPanel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        switcherPanel.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        switcherPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        switcherPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnModeLogin = new JButton("Masuk Akun");
        btnModeScan = new JButton("Scan Pengunjung");
        btnModeLogin.setFont(DesignSystem.bodyFont(12.5f, Font.BOLD));
        btnModeScan.setFont(DesignSystem.bodyFont(12.5f, Font.BOLD));
        btnModeLogin.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnModeScan.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        btnModeLogin.addActionListener(e -> switchMode(CARD_LOGIN));
        btnModeScan.addActionListener(e -> switchMode(CARD_SCAN));

        switcherPanel.add(btnModeLogin);
        switcherPanel.add(btnModeScan);

        // Card Container
        modeCardLayout = new CardLayout();
        modeCardPanel = new JPanel(modeCardLayout);
        modeCardPanel.setOpaque(false);
        modeCardPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        modeCardPanel.add(buildLoginCard(), CARD_LOGIN);
        modeCardPanel.add(buildScanCard(), CARD_SCAN);

        containerPanel.add(lblTitle);
        containerPanel.add(Box.createVerticalStrut(18));
        containerPanel.add(switcherPanel);
        containerPanel.add(Box.createVerticalStrut(20));
        containerPanel.add(modeCardPanel);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.weightx = 1.0; gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 32, 0, 32);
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

                if (bgImage != null) {
                    double pa = (double) getWidth() / getHeight();
                    double ia = (double) bgImage.getWidth(null) / bgImage.getHeight(null);
                    int w, h, x, y;
                    if (pa > ia) { w = getWidth(); h = (int)(getWidth() / ia); x = 0; y = (getHeight() - h) / 2; }
                    else         { h = getHeight(); w = (int)(getHeight() * ia); y = 0; x = (getWidth() - w) / 2; }
                    g2.drawImage(bgImage, x, y, w, h, this);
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
                String subcopy = isScanMode
                        ? "Layanan Check-in Mandiri — Scan kartu anggota atau masukkan kode anggota untuk mencatat kunjungan harian."
                        : "Kelola koleksi buku, sirkulasi peminjaman, denda, serta statistik kunjungan dalam satu sistem terpadu.";

                g2.setFont(DesignSystem.bodyFont(13.5f, Font.PLAIN));
                java.util.List<String> lines = wrapText(subcopy, g2.getFontMetrics(), maxTextWidth);
                int lineHeight = g2.getFontMetrics().getHeight() + 2;
                int subStartY = baseBottomY - (lines.size() - 1) * lineHeight;
                g2.setColor(new Color(255, 255, 255, 200));
                for (int i = 0; i < lines.size(); i++) {
                    g2.drawString(lines.get(i), padX, subStartY + (i * lineHeight));
                }

                // Headline
                String headline = isScanMode ? "Check-in Pengunjung" : "Perpustakaan Freedom";
                g2.setFont(DesignSystem.displayFont(28f, Font.BOLD));
                g2.setColor(Color.WHITE);
                int headlineY = subStartY - 26;
                g2.drawString(headline, padX, headlineY);

                // Institutional tag above headline
                String badge = isScanMode ? "KIOSK KUNJUNGAN HARIAN" : "SISTEM APLIKASI ADMINISTRASI";
                g2.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
                g2.setColor(new Color(255, 196, 196));
                g2.drawString(badge, padX, headlineY - 34);

                g2.dispose();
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
        txtUsername.putClientProperty(FlatClientProperties.STYLE, "margin: 8, 12, 8, 12; arc: 10");
        txtUsername.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        txtUsername.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblPass = new JLabel("Kata Sandi");
        lblPass.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblPass.setForeground(DesignSystem.ON_SURFACE);
        lblPass.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtPassword = new JPasswordField(20);
        txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan kata sandi");
        txtPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true; margin: 8, 12, 8, 12; arc: 10");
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
                "background: #86000d; foreground: #ffffff; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; arc: 10; font: bold");
        btnLogin.setAlignmentX(Component.LEFT_ALIGNMENT);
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
        txtScanMember.setFont(DesignSystem.bodyFont(14f, Font.PLAIN));
        txtScanMember.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Scan kartu atau ketik Kode (misal: MEM-0001)");
        txtScanMember.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, new FlatSearchIcon());
        txtScanMember.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        txtScanMember.putClientProperty(FlatClientProperties.STYLE, "margin: 8, 12, 8, 12; arc: 10");
        txtScanMember.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        txtScanMember.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Styled member preview strip
        previewBanner = new JPanel(new BorderLayout());
        previewBanner.setBackground(DesignSystem.SURFACE_CONTAINER_LOW);
        previewBanner.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        previewBanner.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        previewBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        previewBanner.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblScanPreview = new JLabel("Siap menerima scan kartu anggota.");
        lblScanPreview.setFont(DesignSystem.bodyFont(11.5f, Font.PLAIN));
        lblScanPreview.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        previewBanner.add(lblScanPreview, BorderLayout.CENTER);

        JLabel lblCategory = new JLabel("Kategori Pengunjung");
        lblCategory.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblCategory.setForeground(DesignSystem.ON_SURFACE);
        lblCategory.setAlignmentX(Component.LEFT_ALIGNMENT);

        comboScanCategory = new JComboBox<>(User.VISITOR_CATEGORIES);
        comboScanCategory.setSelectedItem("Umum");
        comboScanCategory.putClientProperty(FlatClientProperties.STYLE, "arc: 10; padding: 6, 10, 6, 10");
        comboScanCategory.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        comboScanCategory.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnScanCheckIn = new JButton("Catat Kunjungan");
        btnScanCheckIn.setFont(DesignSystem.bodyFont(14f, Font.BOLD));
        DesignSystem.applyPrimaryButton(btnScanCheckIn);
        btnScanCheckIn.putClientProperty(FlatClientProperties.STYLE,
                "background: #86000d; foreground: #ffffff; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; arc: 10; font: bold");
        btnScanCheckIn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnScanCheckIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        btnScanCheckIn.addActionListener(e -> handleQuickCheckIn());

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

        // Footer live count strip
        JPanel footerStrip = new JPanel(new BorderLayout());
        footerStrip.setOpaque(false);
        footerStrip.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, DesignSystem.OUTLINE_VARIANT),
                BorderFactory.createEmptyBorder(10, 0, 0, 0)
        ));
        footerStrip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        footerStrip.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblCounterTitle = new JLabel("Total kunjungan hari ini");
        lblCounterTitle.setFont(DesignSystem.bodyFont(12f, Font.PLAIN));
        lblCounterTitle.setForeground(DesignSystem.ON_SURFACE_VARIANT);

        lblTodayVisitsBadge = new JLabel("- pengunjung");
        lblTodayVisitsBadge.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblTodayVisitsBadge.setForeground(DesignSystem.PRIMARY);

        footerStrip.add(lblCounterTitle, BorderLayout.WEST);
        footerStrip.add(lblTodayVisitsBadge, BorderLayout.EAST);

        scanAutocomplete = MemberAutocompleteHelper.attach(
                txtScanMember, comboScanCategory, lblScanPreview,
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
        card.add(Box.createVerticalStrut(12));
        card.add(lblCategory);
        card.add(Box.createVerticalStrut(6));
        card.add(comboScanCategory);
        card.add(Box.createVerticalStrut(14));
        card.add(btnScanCheckIn);
        card.add(Box.createVerticalStrut(10));
        card.add(feedbackBanner);
        card.add(Box.createVerticalStrut(12));
        card.add(footerStrip);
        return card;
    }

    private void switchMode(String mode) {
        modeCardLayout.show(modeCardPanel, mode);
        isScanMode = CARD_SCAN.equals(mode);

        styleSwitcherButton(btnModeLogin, !isScanMode);
        styleSwitcherButton(btnModeScan, isScanMode);

        if (rightPanel != null) {
            rightPanel.repaint();
        }

        if (isScanMode) {
            getRootPane().setDefaultButton(btnScanCheckIn);
            refreshTodayVisitsCount();
            SwingUtilities.invokeLater(() -> txtScanMember.requestFocusInWindow());
        } else {
            getRootPane().setDefaultButton(btnLogin);
            SwingUtilities.invokeLater(() -> txtUsername.requestFocusInWindow());
        }
    }

    private void styleSwitcherButton(JButton btn, boolean active) {
        if (active) {
            btn.putClientProperty(FlatClientProperties.STYLE,
                    "background: #86000d; foreground: #ffffff; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; arc: 9; font: bold");
        } else {
            btn.putClientProperty(FlatClientProperties.STYLE,
                    "background: #f2f4f6; foreground: #5b403d; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; arc: 9");
        }
    }

    private void refreshTodayVisitsCount() {
        SwingWorker<Integer, Void> worker = new SwingWorker<>() {
            @Override
            protected Integer doInBackground() {
                return visitService.getTodayVisitsCount();
            }

            @Override
            protected void done() {
                try {
                    lblTodayVisitsBadge.setText(get() + " pengunjung");
                } catch (Exception ignored) {}
            }
        };
        worker.execute();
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
        String category = (String) comboScanCategory.getSelectedItem();

        if (input.isEmpty()) {
            showScanFeedback(false, "Masukkan atau scan Kode/ID Anggota terlebih dahulu.");
            txtScanMember.putClientProperty(FlatClientProperties.OUTLINE, "error");
            txtScanMember.requestFocusInWindow();
            return;
        }

        txtScanMember.putClientProperty(FlatClientProperties.OUTLINE, null);
        btnScanCheckIn.setEnabled(false);

        SwingWorker<VisitService.CheckInResult, Void> worker = new SwingWorker<>() {
            int todayCount = -1;

            @Override
            protected VisitService.CheckInResult doInBackground() {
                VisitService.CheckInResult res = visitService.checkIn(input, category);
                if (res.success) {
                    todayCount = visitService.getTodayVisitsCount();
                }
                return res;
            }

            @Override
            protected void done() {
                btnScanCheckIn.setEnabled(true);
                try {
                    VisitService.CheckInResult res = get();
                    if (res.success) {
                        showScanFeedback(true, res.message);
                        scanAutocomplete.clearInput("Siap menerima scan kartu anggota berikutnya.");
                        if (todayCount >= 0) {
                            lblTodayVisitsBadge.setText(todayCount + " pengunjung");
                        }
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
