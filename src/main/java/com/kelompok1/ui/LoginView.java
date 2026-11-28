package com.kelompok1.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.kelompok1.model.User;
import com.kelompok1.service.UserService;
import com.kelompok1.service.VisitService;
import com.kelompok1.util.DesignSystem;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;

public class LoginView extends JFrame {

    private static final String CARD_LOGIN = "LOGIN";
    private static final String CARD_SCAN = "SCAN";

    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JButton btnLogin;
    private JLabel lblError;

    private JTextField txtScanMember;
    private JComboBox<String> comboScanCategory;
    private JButton btnScanCheckIn;
    private JLabel lblScanPreview;
    private JLabel lblScanFeedback;
    private JLabel lblTodayVisits;
    private MemberAutocompleteHelper.Controller scanAutocomplete;

    private JButton btnModeLogin;
    private JButton btnModeScan;
    private CardLayout modeCardLayout;
    private JPanel modeCardPanel;

    private final UserService userService;
    private final VisitService visitService;

    public LoginView() {
        this.userService = new UserService();
        this.visitService = new VisitService();
        setTitle(DesignSystem.APP_TITLE);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 640);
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
        containerPanel.setBorder(BorderFactory.createEmptyBorder(20, 48, 20, 48));

        // Heading / Logo
        JLabel lblTitle = new JLabel(DesignSystem.APP_TITLE);
        lblTitle.setFont(DesignSystem.displayFont(26f, Font.BOLD));
        lblTitle.setForeground(DesignSystem.ON_SURFACE);
        try {
            java.net.URL logoUrl = getClass().getResource("/images/LOGO.png");
            java.awt.image.BufferedImage img = logoUrl != null
                    ? javax.imageio.ImageIO.read(logoUrl)
                    : javax.imageio.ImageIO.read(new java.io.File("LOGO.png"));
            if (img != null) {
                int targetWidth = 240;
                int targetHeight = (img.getHeight() * targetWidth) / img.getWidth();
                java.awt.Image scaled = img.getScaledInstance(targetWidth, targetHeight, java.awt.Image.SCALE_SMOOTH);
                lblTitle.setIcon(new ImageIcon(scaled));
                lblTitle.setText("");
            }
        } catch (Exception ignored) {}
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Mode Switcher (Masuk Akun | Scan Pengunjung)
        JPanel switcherPanel = new JPanel(new GridLayout(1, 2, 6, 0));
        switcherPanel.setBackground(DesignSystem.SURFACE_CONTAINER_LOW);
        switcherPanel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        switcherPanel.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        switcherPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        switcherPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnModeLogin = new JButton("Masuk Akun");
        btnModeScan = new JButton("Scan Pengunjung");
        btnModeLogin.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        btnModeScan.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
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
        containerPanel.add(Box.createVerticalStrut(16));
        containerPanel.add(switcherPanel);
        containerPanel.add(Box.createVerticalStrut(18));
        containerPanel.add(modeCardPanel);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.weightx = 1.0; gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 40, 0, 40);
        leftPanel.add(containerPanel, gbc);

        // ═══════════════════════════════════════
        //  RIGHT — Brand panel
        // ═══════════════════════════════════════
        JPanel rightPanel = new JPanel() {
            private Image bgImage;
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
                if (bgImage != null) {
                    double pa = (double) getWidth() / getHeight();
                    double ia = (double) bgImage.getWidth(null) / bgImage.getHeight(null);
                    int w, h, x, y;
                    if (pa > ia) { w = getWidth(); h = (int)(getWidth() / ia); x = 0; y = (getHeight() - h) / 2; }
                    else         { h = getHeight(); w = (int)(getHeight() * ia); y = 0; x = (getWidth() - w) / 2; }
                    g2.drawImage(bgImage, x, y, w, h, this);
                    g2.setColor(new Color(20, 10, 10, 140));
                    g2.fillRect(0, 0, getWidth(), getHeight());
                } else {
                    GradientPaint gp = new GradientPaint(
                        0, 0, DesignSystem.PRIMARY,
                        0, getHeight(), new Color(0x1a0003)
                    );
                    g2.setPaint(gp);
                    g2.fillRect(0, 0, getWidth(), getHeight());
                }

                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 220));
                g2.setFont(DesignSystem.displayFont(18f, Font.BOLD));
                String tagline = "SISTEM APLIKASI ADMINISTRASI";
                String tagline2 = "PERPUSTAKAAN FREEDOM";
                FontMetrics fm = g2.getFontMetrics();
                int cx = (getWidth() - fm.stringWidth(tagline)) / 2;
                g2.drawString(tagline, cx, getHeight() / 2 - 16);
                cx = (getWidth() - fm.stringWidth(tagline2)) / 2;
                g2.drawString(tagline2, cx, getHeight() / 2 + 16);

                g2.dispose();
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
        txtUsername.putClientProperty(FlatClientProperties.STYLE, "margin: 8, 12, 8, 12; arc: 8");
        txtUsername.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        txtUsername.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblPass = new JLabel("Kata Sandi");
        lblPass.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblPass.setForeground(DesignSystem.ON_SURFACE);
        lblPass.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtPassword = new JPasswordField(20);
        txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan kata sandi");
        txtPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true; margin: 8, 12, 8, 12; arc: 8");
        txtPassword.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        txtPassword.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblError = new JLabel(" ");
        lblError.setFont(DesignSystem.bodyFont(12f, Font.PLAIN));
        lblError.setForeground(DesignSystem.ERROR);
        lblError.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnLogin = new JButton("Masuk");
        btnLogin.setFont(DesignSystem.bodyFont(14f, Font.BOLD));
        DesignSystem.applyPrimaryButton(btnLogin);
        btnLogin.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnLogin.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        btnLogin.addActionListener(this::handleLogin);

        card.add(lblSubtitle);
        card.add(Box.createVerticalStrut(18));
        card.add(lblUser);
        card.add(Box.createVerticalStrut(6));
        card.add(txtUsername);
        card.add(Box.createVerticalStrut(16));
        card.add(lblPass);
        card.add(Box.createVerticalStrut(6));
        card.add(txtPassword);
        card.add(Box.createVerticalStrut(6));
        card.add(lblError);
        card.add(Box.createVerticalStrut(8));
        card.add(btnLogin);
        return card;
    }

    private JPanel buildScanCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setOpaque(false);

        JLabel lblSubtitle = new JLabel("<html>Scan kartu atau masukkan Kode/ID Anggota untuk mencatat kunjungan tanpa perlu login Admin.</html>");
        lblSubtitle.setFont(DesignSystem.bodyFont(12.5f, Font.PLAIN));
        lblSubtitle.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        lblSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblMember = new JLabel("Kode / ID Anggota*");
        lblMember.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblMember.setForeground(DesignSystem.ON_SURFACE);
        lblMember.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtScanMember = new JTextField(20);
        txtScanMember.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Scan kartu atau ketik Kode (misal: MEM-0001)");
        txtScanMember.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        txtScanMember.putClientProperty(FlatClientProperties.STYLE, "margin: 8, 12, 8, 12; arc: 8");
        txtScanMember.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        txtScanMember.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblScanPreview = new JLabel("Siap menerima scan kartu anggota.");
        lblScanPreview.setFont(DesignSystem.bodyFont(11.5f, Font.PLAIN));
        lblScanPreview.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        lblScanPreview.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblCategory = new JLabel("Kategori Pengunjung");
        lblCategory.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblCategory.setForeground(DesignSystem.ON_SURFACE);
        lblCategory.setAlignmentX(Component.LEFT_ALIGNMENT);

        comboScanCategory = new JComboBox<>(User.VISITOR_CATEGORIES);
        comboScanCategory.setSelectedItem("Umum");
        comboScanCategory.putClientProperty(FlatClientProperties.STYLE, "arc: 8; padding: 6, 10, 6, 10");
        comboScanCategory.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        comboScanCategory.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblScanFeedback = new JLabel(" ");
        lblScanFeedback.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
        lblScanFeedback.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnScanCheckIn = new JButton("Catat Kunjungan");
        btnScanCheckIn.setFont(DesignSystem.bodyFont(14f, Font.BOLD));
        DesignSystem.applyPrimaryButton(btnScanCheckIn);
        btnScanCheckIn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnScanCheckIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        btnScanCheckIn.addActionListener(e -> handleQuickCheckIn());

        lblTodayVisits = new JLabel("Kunjungan hari ini: -");
        lblTodayVisits.setFont(DesignSystem.bodyFont(11.5f, Font.BOLD));
        lblTodayVisits.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        lblTodayVisits.setAlignmentX(Component.LEFT_ALIGNMENT);

        scanAutocomplete = MemberAutocompleteHelper.attach(
                txtScanMember, comboScanCategory, lblScanPreview,
                visitService, userService, this::handleQuickCheckIn
        );

        card.add(lblSubtitle);
        card.add(Box.createVerticalStrut(14));
        card.add(lblMember);
        card.add(Box.createVerticalStrut(6));
        card.add(txtScanMember);
        card.add(Box.createVerticalStrut(4));
        card.add(lblScanPreview);
        card.add(Box.createVerticalStrut(12));
        card.add(lblCategory);
        card.add(Box.createVerticalStrut(6));
        card.add(comboScanCategory);
        card.add(Box.createVerticalStrut(8));
        card.add(lblScanFeedback);
        card.add(Box.createVerticalStrut(8));
        card.add(btnScanCheckIn);
        card.add(Box.createVerticalStrut(14));
        card.add(lblTodayVisits);
        return card;
    }

    private void switchMode(String mode) {
        modeCardLayout.show(modeCardPanel, mode);
        boolean isScan = CARD_SCAN.equals(mode);

        styleSwitcherButton(btnModeLogin, !isScan);
        styleSwitcherButton(btnModeScan, isScan);

        if (isScan) {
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
                    "background: #86000d; foreground: #ffffff; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; arc: 8");
        } else {
            btn.putClientProperty(FlatClientProperties.STYLE,
                    "background: #f2f4f6; foreground: #5b403d; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; arc: 8");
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
                    lblTodayVisits.setText("Kunjungan hari ini: " + get() + " pengunjung");
                } catch (Exception ignored) {}
            }
        };
        worker.execute();
    }

    private void handleQuickCheckIn() {
        String input = txtScanMember.getText().trim();
        String category = (String) comboScanCategory.getSelectedItem();

        if (input.isEmpty()) {
            lblScanFeedback.setForeground(DesignSystem.ERROR);
            lblScanFeedback.setText("✕ Masukkan atau scan Kode/ID Anggota terlebih dahulu.");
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
                        lblScanFeedback.setForeground(DesignSystem.SUCCESS);
                        lblScanFeedback.setText("<html>✓ " + res.message + "</html>");
                        scanAutocomplete.clearInput("Siap menerima scan kartu anggota berikutnya.");
                        if (todayCount >= 0) {
                            lblTodayVisits.setText("Kunjungan hari ini: " + todayCount + " pengunjung");
                        }
                    } else {
                        lblScanFeedback.setForeground(DesignSystem.ERROR);
                        lblScanFeedback.setText("<html>✕ " + res.message + "</html>");
                        txtScanMember.selectAll();
                    }
                } catch (Exception ex) {
                    lblScanFeedback.setForeground(DesignSystem.ERROR);
                    lblScanFeedback.setText("Gagal mencatat kunjungan: " + ex.getMessage());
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
