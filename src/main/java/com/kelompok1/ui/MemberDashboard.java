package com.kelompok1.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.kelompok1.model.User;
import com.kelompok1.model.Book;
import com.kelompok1.model.Transaction;
import com.kelompok1.model.Fine;
import com.kelompok1.service.BookService;
import com.kelompok1.service.TransactionService;
import com.kelompok1.service.FineService;
import com.kelompok1.service.SettingsService;
import com.kelompok1.service.UserService;
import com.kelompok1.ui.panel.MemberRoomBookingPanel;
import com.kelompok1.ui.panel.UIUtils;
import com.kelompok1.util.DesignSystem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class MemberDashboard extends JFrame {

    private User loggedInUser;
    
    private CardLayout cardLayout;
    private JPanel mainContentPanel;
    private MemberSidebarPanel sidebar;

    private MemberHomePanel homePanel;
    private SearchCatalogPanel catalogPanel;
    private MemberRoomBookingPanel roomPanel;
    private DigitalIdCardPanel idCardPanel;
    private BorrowedBooksPanel borrowedPanel;
    private FinesLedgerPanel finesPanel;
    private MemberSettingsPanel settingsPanel;

    public MemberDashboard(User user) {
        this.loggedInUser = user;
        setTitle(DesignSystem.APP_TITLE + " - Anggota");
        setSize(1100, 750);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(DesignSystem.SURFACE);
        initComponents();
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        // 1. Sidebar
        sidebar = new MemberSidebarPanel(loggedInUser, new MemberSidebarPanel.SidebarListener() {
            @Override
            public void onTabSelected(String tabName) {
                MemberDashboard.this.onTabSelected(tabName);
            }

            @Override
            public void onLogout() {
                MemberDashboard.this.onLogout();
            }
        });
        add(sidebar, BorderLayout.WEST);

        // 2. Main Area Container
        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setBackground(DesignSystem.SURFACE);



        // Card Content
        cardLayout = new CardLayout();
        mainContentPanel = new JPanel(cardLayout);
        mainContentPanel.setBackground(DesignSystem.SURFACE);
        mainContentPanel.setBorder(BorderFactory.createEmptyBorder(0, 8, 16, 16));

        // Initialize Panels
        homePanel = new MemberHomePanel(loggedInUser, () -> {
            sidebar.setSelectedTab("IdCard");
            onTabSelected("IdCard");
        });
        catalogPanel = new SearchCatalogPanel();
        roomPanel = new MemberRoomBookingPanel(loggedInUser);
        idCardPanel = new DigitalIdCardPanel(loggedInUser);
        borrowedPanel = new BorrowedBooksPanel(loggedInUser.getUserId());
        finesPanel = new FinesLedgerPanel(loggedInUser.getUserId());
        settingsPanel = new MemberSettingsPanel();

        mainContentPanel.add(homePanel, "Dashboard");
        mainContentPanel.add(catalogPanel, "Catalog");
        mainContentPanel.add(roomPanel, "Room");
        mainContentPanel.add(idCardPanel, "IdCard");
        mainContentPanel.add(borrowedPanel, "Borrowed");
        mainContentPanel.add(finesPanel, "Fines");
        mainContentPanel.add(settingsPanel, "Settings");

        mainArea.add(mainContentPanel, BorderLayout.CENTER);
        add(mainArea, BorderLayout.CENTER);

        // Show Dashboard by default
        onTabSelected("Dashboard");
    }

    public void onTabSelected(String tabName) {
        cardLayout.show(mainContentPanel, tabName);
        
        // Refresh data when tabs are opened
        if (tabName.equals("Dashboard")) {
            homePanel.refreshData();
        } else if (tabName.equals("Catalog")) {
            catalogPanel.refreshTable();
        } else if (tabName.equals("Room")) {
            roomPanel.refreshData();
        } else if (tabName.equals("IdCard")) {
            idCardPanel.refreshData();
        } else if (tabName.equals("Borrowed")) {
            borrowedPanel.refreshTable();
        } else if (tabName.equals("Fines")) {
            finesPanel.refreshTable();
        }
    }

    public void onLogout() {
        int confirm = JOptionPane.showConfirmDialog(this, "Apakah Anda yakin ingin keluar?", "Konfirmasi Keluar", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            new LoginView().setVisible(true);
            this.dispose();
        }
    }

    // ─── Nested Sidebar Panel Class ──────────────────────────────────────────
    
    private static class MemberSidebarPanel extends JPanel {
        
        public interface SidebarListener {
            void onTabSelected(String tabName);
            void onLogout();
        }

        private final SidebarListener listener;
        private final SidebarNavButton btnDashboard;
        private final SidebarNavButton btnCatalog;
        private final SidebarNavButton btnRoom;
        private final SidebarNavButton btnIdCard;
        private final SidebarNavButton btnBorrowed;
        private final SidebarNavButton btnFines;
        private final SidebarNavButton btnSettings;

        public MemberSidebarPanel(User loggedInUser, SidebarListener listener) {
            this.listener = listener;

            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setPreferredSize(new Dimension(240, 800));
            setBackground(DesignSystem.SURFACE);
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, DesignSystem.OUTLINE_VARIANT),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
            ));

            // Brand logo text
            JLabel lblHeader = new JLabel(DesignSystem.APP_TITLE);
            lblHeader.setFont(DesignSystem.displayFont(15f, Font.BOLD));
            lblHeader.setForeground(DesignSystem.PRIMARY);
            try {
                java.net.URL logoUrl = getClass().getResource("/images/LOGO.png");
                java.awt.image.BufferedImage img = logoUrl != null
                        ? javax.imageio.ImageIO.read(logoUrl)
                        : javax.imageio.ImageIO.read(new java.io.File("LOGO.png"));
                if (img != null) {
                    int targetWidth = 180;
                    int targetHeight = (img.getHeight() * targetWidth) / img.getWidth();
                    java.awt.Image scaled = img.getScaledInstance(targetWidth, targetHeight, java.awt.Image.SCALE_SMOOTH);
                    lblHeader.setIcon(new ImageIcon(scaled));
                    lblHeader.setText("");
                }
            } catch (Exception e) {}
            lblHeader.setBorder(BorderFactory.createEmptyBorder(24, 16, 24, 16));
            lblHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(lblHeader);

            // Section divider
            JSeparator sep = new JSeparator();
            sep.setForeground(DesignSystem.OUTLINE_VARIANT);
            sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
            sep.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(sep);
            add(Box.createVerticalStrut(16));

            // Nav buttons
            ButtonGroup group = new ButtonGroup();
            btnDashboard = createNavButton("Beranda",         "Dashboard", IconType.HOME);
            btnCatalog   = createNavButton("Katalog Buku",    "Catalog",   IconType.BOOK);
            btnRoom      = createNavButton("Ruang Diskusi",   "Room",      IconType.ROOM);
            btnIdCard    = createNavButton("ID Card Digital", "IdCard",    IconType.ID_CARD);
            btnBorrowed  = createNavButton("Pinjaman Saya",   "Borrowed",  IconType.TRANSACTION);
            btnFines     = createNavButton("Tagihan Denda",   "Fines",     IconType.FINE);
            btnSettings  = createNavButton("Pengaturan",      "Settings",  IconType.SETTINGS);

            group.add(btnDashboard);
            group.add(btnCatalog);
            group.add(btnRoom);
            group.add(btnIdCard);
            group.add(btnBorrowed);
            group.add(btnFines);
            group.add(btnSettings);
            btnDashboard.setSelected(true);

            add(btnDashboard);
            add(Box.createVerticalStrut(8));
            add(btnCatalog);
            add(Box.createVerticalStrut(8));
            add(btnRoom);
            add(Box.createVerticalStrut(8));
            add(btnIdCard);
            add(Box.createVerticalStrut(8));
            add(btnSettings);
            add(Box.createVerticalGlue());

            // Logout button
            JButton btnLogout = new JButton("Keluar");
            btnLogout.setIcon(new SidebarIcon(IconType.LOGOUT));
            btnLogout.setIconTextGap(14);
            btnLogout.setFont(DesignSystem.bodyFont(14f, Font.BOLD));
            btnLogout.setForeground(new Color(0x5f6368));
            btnLogout.setHorizontalAlignment(SwingConstants.LEFT);
            btnLogout.setAlignmentX(Component.LEFT_ALIGNMENT);
            btnLogout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            btnLogout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnLogout.setOpaque(false);
            btnLogout.setBorderPainted(false);
            btnLogout.setFocusPainted(false);
            btnLogout.setContentAreaFilled(true);
            btnLogout.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
            btnLogout.putClientProperty(FlatClientProperties.STYLE,
                "arc: 12; " +
                "margin: 8, 16, 8, 16; " +
                "hoverBackground: #f1f3f4; " +
                "font: +0"
            );
            btnLogout.addActionListener(e -> {
                if (listener != null) {
                    listener.onLogout();
                }
            });
            add(btnLogout);
            add(Box.createVerticalStrut(10));
        }

        private SidebarNavButton createNavButton(String label, String tabName, IconType iconType) {
            SidebarNavButton btn = new SidebarNavButton(label, iconType);
            btn.addActionListener(e -> notifyTabSelected(tabName));
            return btn;
        }

        private void notifyTabSelected(String tabName) {
            if (listener != null) {
                listener.onTabSelected(tabName);
            }
        }

        public void setSelectedTab(String tabName) {
            switch (tabName) {
                case "Dashboard" -> btnDashboard.setSelected(true);
                case "Catalog"   -> btnCatalog.setSelected(true);
                case "Room"      -> btnRoom.setSelected(true);
                case "IdCard"    -> btnIdCard.setSelected(true);
                case "Borrowed"  -> btnBorrowed.setSelected(true);
                case "Fines"     -> btnFines.setSelected(true);
                case "Settings"  -> btnSettings.setSelected(true);
            }
        }

        private enum IconType { HOME, USERS, BOOK, ROOM, ID_CARD, TRANSACTION, FINE, DOCUMENT, SETTINGS, LOGOUT }

        private static class SidebarIcon implements Icon {
            private final IconType type;
            public SidebarIcon(IconType type) { this.type = type; }
            @Override public int getIconWidth() { return 20; }
            @Override public int getIconHeight() { return 20; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                
                boolean selected = false;
                if (c instanceof JToggleButton) {
                    selected = ((JToggleButton)c).isSelected();
                }
                
                // Color matches text color (white if selected, gray if not)
                g2.setColor(selected ? Color.WHITE : new Color(0x5f6368));
                g2.translate(x, y);
                
                switch(type) {
                    case HOME -> {
                        g2.drawPolygon(new int[]{2, 10, 18}, new int[]{10, 2, 10}, 3);
                        g2.drawRect(4, 10, 12, 8);
                        g2.drawRect(8, 14, 4, 4);
                    }
                    case USERS -> {
                        g2.drawOval(6, 2, 6, 6);
                        g2.drawArc(2, 11, 14, 14, 0, 180);
                    }
                    case BOOK -> {
                        g2.drawRect(3, 3, 14, 14);
                        g2.drawLine(10, 3, 10, 17);
                    }
                    case ROOM -> {
                        g2.drawRect(3, 4, 14, 13);
                        g2.drawLine(3, 8, 17, 8);
                        g2.drawLine(7, 2, 7, 5);
                        g2.drawLine(13, 2, 13, 5);
                    }
                    case ID_CARD -> {
                        g2.drawRoundRect(2, 4, 16, 12, 3, 3);
                        g2.drawOval(5, 7, 4, 4);
                        g2.drawLine(11, 8, 15, 8);
                        g2.drawLine(11, 11, 15, 11);
                        g2.drawLine(5, 13, 9, 13);
                    }
                    case TRANSACTION -> {
                        g2.drawLine(3, 7, 15, 7);
                        g2.drawLine(15, 7, 12, 4);
                        g2.drawLine(5, 13, 17, 13);
                        g2.drawLine(5, 13, 8, 16);
                    }
                    case FINE -> {
                        g2.drawOval(3, 3, 14, 14);
                        g2.drawLine(10, 6, 10, 14);
                        g2.drawArc(7, 6, 6, 4, 90, 180);
                        g2.drawArc(7, 10, 6, 4, 270, 180);
                    }
                    case DOCUMENT -> {
                        g2.drawRect(4, 2, 12, 16);
                        g2.drawLine(7, 6, 13, 6);
                        g2.drawLine(7, 10, 13, 10);
                        g2.drawLine(7, 14, 10, 14);
                    }
                    case SETTINGS -> {
                        g2.drawOval(6, 6, 8, 8);
                        g2.drawLine(10, 2, 10, 4); g2.drawLine(10, 16, 10, 18);
                        g2.drawLine(2, 10, 4, 10); g2.drawLine(16, 10, 18, 10);
                        g2.drawLine(4, 4, 6, 6);   g2.drawLine(14, 14, 16, 16);
                        g2.drawLine(14, 4, 16, 6); g2.drawLine(4, 14, 6, 16);
                    }
                    case LOGOUT -> {
                        g2.drawRect(3, 3, 8, 14);
                        g2.drawLine(16, 10, 8, 10);
                        g2.drawLine(16, 10, 13, 7);
                        g2.drawLine(16, 10, 13, 13);
                    }
                }
                g2.dispose();
            }
        }

        private static class SidebarNavButton extends JToggleButton {
            SidebarNavButton(String label, IconType iconType) {
                super(label);
                setIcon(new SidebarIcon(iconType));
                setIconTextGap(14);
                setFont(DesignSystem.bodyFont(14f, Font.BOLD)); // Always bold for modern look
                setForeground(new Color(0x5f6368));
                setHorizontalAlignment(SwingConstants.LEFT);
                setAlignmentX(Component.LEFT_ALIGNMENT);
                setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                setOpaque(false);
                setBorderPainted(false);
                setFocusPainted(false);
                setContentAreaFilled(true);
                putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
                putClientProperty(FlatClientProperties.STYLE,
                    "arc: 12; " +
                    "margin: 8, 16, 8, 16; " +
                    "selectedBackground: #ba1a1a; " + // Vibrant red instead of blue
                    "selectedForeground: #ffffff; " +
                    "hoverBackground: #f1f3f4; " +
                    "font: +0"
                );
            }

            @Override
            protected void paintComponent(Graphics g) {
                if (isSelected()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(0xba1a1a)); // Vibrant red
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                    g2.dispose();
                    setForeground(Color.WHITE);
                } else {
                    setForeground(new Color(0x5f6368));
                }
                
                boolean wasFilled = isContentAreaFilled();
                if (isSelected()) {
                    setContentAreaFilled(false);
                }
                super.paintComponent(g);
                setContentAreaFilled(wasFilled);
            }
        }
    }

    // ─── Shared Digital ID Card Preview Helpers ─────────────────────────────

    private static JLabel createClickableCardPreviewLabel(Component owner, User user, float fontSize) {
        JLabel label = new JLabel("Memuat ID Card Digital...", SwingConstants.CENTER);
        label.setFont(DesignSystem.bodyFont(fontSize, Font.PLAIN));
        label.setForeground(DesignSystem.ON_SURFACE_VARIANT);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        label.setToolTipText("Klik untuk memperbesar ID Card Digital");
        label.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                QrCodeHelper.showMemberIdCardDialog(owner, user);
            }
        });
        return label;
    }

    private static java.awt.image.BufferedImage renderIdCardPreview(User user, JLabel label, int previewWidth) {
        if (label == null) {
            return null;
        }
        if (user == null || user.getMemberCode() == null || user.getMemberCode().isBlank()) {
            label.setIcon(null);
            label.setText("Akun ini belum memiliki Kode Anggota.");
            return null;
        }
        try {
            java.awt.image.BufferedImage cardImage = QrCodeHelper.generateIdCardImage(user);
            label.setText(null);
            label.setIcon(QrCodeHelper.createScaledIdCardIcon(cardImage, previewWidth));
            return cardImage;
        } catch (Exception ex) {
            label.setIcon(null);
            label.setText("Gagal membuat ID Card Digital: " + ex.getMessage());
            return null;
        }
    }

    private static void handleSaveIdCardPng(Component owner, User user, java.awt.image.BufferedImage cachedCardImage) {
        if (cachedCardImage != null) {
            QrCodeHelper.saveIdCardAsPng(owner, user, cachedCardImage);
        } else {
            QrCodeHelper.showMemberIdCardDialog(owner, user);
        }
    }

    // ─── Nested MemberHomePanel Class ────────────────────────────────────────

    public static class MemberHomePanel extends JPanel {
        private final User user;
        private final Runnable openIdCardTabAction;
        private JLabel homeCardPreviewLabel;
        private JButton btnZoom;
        private JButton btnSavePng;
        private java.awt.image.BufferedImage cachedCardImage;

        public MemberHomePanel(User user) {
            this(user, null);
        }

        public MemberHomePanel(User user, Runnable openIdCardTabAction) {
            this.user = user;
            this.openIdCardTabAction = openIdCardTabAction;
            setLayout(new BorderLayout(0, 20));
            setBackground(DesignSystem.SURFACE);
            setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));

            initComponents();
            refreshData();
        }

        private void initComponents() {
            // Welcome Banner
            JPanel welcomePanel = new JPanel(new BorderLayout(16, 0));
            welcomePanel.setOpaque(true);
            welcomePanel.setBackground(DesignSystem.PRIMARY);
            welcomePanel.putClientProperty(FlatClientProperties.STYLE, "arc: 16");
            welcomePanel.setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));

            JPanel welcomeTextPanel = new JPanel();
            welcomeTextPanel.setLayout(new BoxLayout(welcomeTextPanel, BoxLayout.Y_AXIS));
            welcomeTextPanel.setOpaque(false);

            JLabel lblGreeting = new JLabel("Halo, " + user.getFullName() + "!");
            lblGreeting.setFont(DesignSystem.displayFont(26f, Font.BOLD));
            lblGreeting.setForeground(Color.WHITE);
            lblGreeting.setAlignmentX(Component.LEFT_ALIGNMENT);

            String memberCode = user.getMemberCode() != null ? user.getMemberCode() : "-";
            String statusText = "Active".equalsIgnoreCase(user.getStatus()) ? "Aktif" : "Ditangguhkan";
            JLabel lblSubGreeting = new JLabel("Kode Anggota: " + memberCode + "  •  Status Akun: " + statusText);
            lblSubGreeting.setFont(DesignSystem.bodyFont(13.5f, Font.PLAIN));
            lblSubGreeting.setForeground(new Color(255, 255, 255, 220));
            lblSubGreeting.setAlignmentX(Component.LEFT_ALIGNMENT);

            welcomeTextPanel.add(lblGreeting);
            welcomeTextPanel.add(Box.createVerticalStrut(6));
            welcomeTextPanel.add(lblSubGreeting);

            JButton btnShowQr = new JButton("Buka ID Card");
            btnShowQr.setFont(DesignSystem.bodyFont(12.5f, Font.BOLD));
            btnShowQr.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnShowQr.putClientProperty(FlatClientProperties.STYLE,
                    "background: #ffffff; foreground: #86000d; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; arc: 10; margin: 10, 16, 10, 16; font: bold");
            btnShowQr.addActionListener(e -> {
                if (openIdCardTabAction != null) {
                    openIdCardTabAction.run();
                } else {
                    QrCodeHelper.showMemberIdCardDialog(this, user);
                }
            });

            JPanel qrBtnWrapper = new JPanel(new GridBagLayout());
            qrBtnWrapper.setOpaque(false);
            qrBtnWrapper.add(btnShowQr);

            welcomePanel.add(welcomeTextPanel, BorderLayout.CENTER);
            welcomePanel.add(qrBtnWrapper, BorderLayout.EAST);

            add(welcomePanel, BorderLayout.NORTH);

            // Middle row: Embedded Digital ID Card on the left + Facility/Policy stat cards on the right
            JPanel middleGrid = new JPanel(new GridBagLayout());
            middleGrid.setOpaque(false);
            GridBagConstraints mgbc = new GridBagConstraints();
            mgbc.fill = GridBagConstraints.BOTH;
            mgbc.gridy = 0;
            mgbc.weighty = 1.0;

            JPanel idCardWidget = UIUtils.createCardPanel(new BorderLayout(0, 10));
            idCardWidget.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

            JPanel idCardHeader = new JPanel(new BorderLayout());
            idCardHeader.setOpaque(false);
            JLabel lblCardTitle = new JLabel("ID Card Digital");
            lblCardTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +2");
            lblCardTitle.setForeground(DesignSystem.ON_SURFACE);
            JLabel lblCardSub = new JLabel("Tunjukkan QR untuk check-in & ruang diskusi");
            lblCardSub.setFont(DesignSystem.bodyFont(11.5f, Font.PLAIN));
            lblCardSub.setForeground(DesignSystem.ON_SURFACE_VARIANT);
            JPanel idHeaderTexts = new JPanel();
            idHeaderTexts.setLayout(new BoxLayout(idHeaderTexts, BoxLayout.Y_AXIS));
            idHeaderTexts.setOpaque(false);
            idHeaderTexts.add(lblCardTitle);
            idHeaderTexts.add(lblCardSub);
            idCardHeader.add(idHeaderTexts, BorderLayout.WEST);

            homeCardPreviewLabel = createClickableCardPreviewLabel(this, user, 12.5f);

            JPanel idActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            idActions.setOpaque(false);
            btnZoom = new JButton("Perbesar");
            DesignSystem.applySecondaryButton(btnZoom);
            btnZoom.addActionListener(e -> QrCodeHelper.showMemberIdCardDialog(this, user));
            btnSavePng = new JButton("Simpan PNG");
            DesignSystem.applyPrimaryButton(btnSavePng);
            btnSavePng.addActionListener(e -> handleSaveIdCardPng(this, user, cachedCardImage));
            idActions.add(btnZoom);
            idActions.add(btnSavePng);

            idCardWidget.add(idCardHeader, BorderLayout.NORTH);
            idCardWidget.add(homeCardPreviewLabel, BorderLayout.CENTER);
            idCardWidget.add(idActions, BorderLayout.SOUTH);

            mgbc.gridx = 0;
            mgbc.weightx = 0.52;
            mgbc.insets = new Insets(0, 0, 0, 16);
            middleGrid.add(idCardWidget, mgbc);

            // Right stacked stat cards
            JPanel statsContainer = new JPanel(new GridLayout(2, 1, 0, 16));
            statsContainer.setOpaque(false);

            // Card 1: Open Access Policy
            JPanel cardOpenAccess = createStatCard("Layanan Perpustakaan (Open Access)", DesignSystem.PRIMARY);
            JLabel lblPolicy = new JLabel("Baca di Tempat");
            lblPolicy.setFont(DesignSystem.displayFont(22f, Font.BOLD));
            lblPolicy.setForeground(DesignSystem.ON_SURFACE);
            JLabel lblPolicySub = new JLabel("Tidak melayani peminjaman ke luar • Keanggotaan gratis seumur hidup");
            lblPolicySub.setFont(DesignSystem.bodyFont(11.5f, Font.PLAIN));
            lblPolicySub.setForeground(DesignSystem.ON_SURFACE_VARIANT);
            cardOpenAccess.add(lblPolicy, BorderLayout.CENTER);
            cardOpenAccess.add(lblPolicySub, BorderLayout.SOUTH);
            statsContainer.add(cardOpenAccess);

            // Card 2: Facilities
            JPanel cardFacilities = createStatCard("Fasilitas Pengunjung", new Color(0x006619));
            JLabel lblFac = new JLabel("Wi-Fi Gratis & Ruang Diskusi");
            lblFac.setFont(DesignSystem.displayFont(22f, Font.BOLD));
            lblFac.setForeground(DesignSystem.ON_SURFACE);
            JLabel lblFacSub = new JLabel("Akses Wi-Fi gratis • Ruang diskusi berkapasitas 8 orang");
            lblFacSub.setFont(DesignSystem.bodyFont(11.5f, Font.PLAIN));
            lblFacSub.setForeground(DesignSystem.ON_SURFACE_VARIANT);
            cardFacilities.add(lblFac, BorderLayout.CENTER);
            cardFacilities.add(lblFacSub, BorderLayout.SOUTH);
            statsContainer.add(cardFacilities);

            mgbc.gridx = 1;
            mgbc.weightx = 0.48;
            mgbc.insets = new Insets(0, 0, 0, 0);
            middleGrid.add(statsContainer, mgbc);

            // Service Info Card
            JPanel infoCard = UIUtils.createCardPanel(new BorderLayout(0, 10));
            infoCard.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));

            JLabel lblInfoTitle = new JLabel("Informasi Layanan & Ketentuan Pengunjung");
            lblInfoTitle.putClientProperty(FlatClientProperties.STYLE, "font: bold +2");
            infoCard.add(lblInfoTitle, BorderLayout.NORTH);

            JPanel infoList = new JPanel();
            infoList.setLayout(new BoxLayout(infoList, BoxLayout.Y_AXIS));
            infoList.setOpaque(false);
            String[] points = {
                    "• Keanggotaan Gratis Seumur Hidup: Kartu anggota (ID Card Digital / QR) berlaku tanpa masa kedaluwarsa.",
                    "• Scan Kedatangan: Tunjukkan QR pada ID Card Digital di layar Scan Pengunjung saat tiba di perpustakaan.",
                    "• Murni Baca di Tempat (Open Access): Pengunjung bebas mencari dan membaca seluruh koleksi di area perpustakaan (tidak ada peminjaman ke luar).",
                    "• Fasilitas Tersedia: Akses Wi-Fi gratis untuk seluruh pengunjung serta Ruang Diskusi berkapasitas ±8 orang untuk rapat atau diskusi kelompok."
            };
            for (String p : points) {
                JLabel lbl = new JLabel("<html>" + p + "</html>");
                lbl.setFont(DesignSystem.bodyFont(12.5f, Font.PLAIN));
                lbl.setForeground(DesignSystem.ON_SURFACE);
                lbl.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
                infoList.add(lbl);
            }
            infoCard.add(infoList, BorderLayout.CENTER);

            JPanel centerPanel = new JPanel(new BorderLayout(0, 18));
            centerPanel.setOpaque(false);
            centerPanel.add(middleGrid, BorderLayout.CENTER);
            centerPanel.add(infoCard, BorderLayout.SOUTH);

            add(centerPanel, BorderLayout.CENTER);
        }

        private JPanel createStatCard(String title, Color accentColor) {
            JPanel card = new JPanel(new BorderLayout(0, 8));
            card.setBackground(DesignSystem.SURFACE_CONTAINER_LOW);
            card.putClientProperty(FlatClientProperties.STYLE, "arc: 16");
            card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, accentColor),
                BorderFactory.createEmptyBorder(16, 20, 16, 20)
            ));

            JLabel lblTitle = new JLabel(title);
            lblTitle.setFont(DesignSystem.bodyFont(13f, Font.PLAIN));
            lblTitle.setForeground(DesignSystem.ON_SURFACE_VARIANT);
            card.add(lblTitle, BorderLayout.NORTH);

            return card;
        }

        public void refreshData() {
            cachedCardImage = renderIdCardPreview(user, homeCardPreviewLabel, 360);
            boolean hasCard = cachedCardImage != null;
            if (btnZoom != null) btnZoom.setEnabled(hasCard);
            if (btnSavePng != null) btnSavePng.setEnabled(hasCard);
        }
    }

    // ─── Nested DigitalIdCardPanel Class ─────────────────────────────────────

    public static class DigitalIdCardPanel extends JPanel {
        private final User user;
        private JLabel cardPreviewLabel;
        private JLabel feedbackLabel;
        private JButton btnSavePng;
        private JButton btnCopyCode;
        private JButton btnZoom;
        private java.awt.image.BufferedImage cachedCardImage;

        public DigitalIdCardPanel(User user) {
            this.user = user;
            setLayout(new BorderLayout(0, 20));
            setBackground(DesignSystem.SURFACE);
            setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));

            initComponents();
            refreshData();
        }

        private void initComponents() {
            JPanel headerPanel = new JPanel();
            headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
            headerPanel.setOpaque(false);

            JLabel title = new JLabel("ID Card Digital Anggota");
            title.putClientProperty(FlatClientProperties.STYLE, "font: bold +6");
            title.setForeground(DesignSystem.ON_SURFACE);
            title.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel subtitle = new JLabel("Tunjukkan QR Code ini saat check-in pengunjung atau saat memulai sesi ruang diskusi.");
            subtitle.setFont(DesignSystem.bodyFont(13f, Font.PLAIN));
            subtitle.setForeground(DesignSystem.ON_SURFACE_VARIANT);
            subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

            headerPanel.add(title);
            headerPanel.add(Box.createVerticalStrut(4));
            headerPanel.add(subtitle);
            add(headerPanel, BorderLayout.NORTH);

            JPanel cardContainer = UIUtils.createCardPanel(new BorderLayout(0, 18));
            cardContainer.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));

            cardPreviewLabel = createClickableCardPreviewLabel(this, user, 14f);

            JPanel metaStrip = new JPanel(new GridLayout(1, 3, 16, 0));
            metaStrip.setOpaque(false);
            String memberCode = user != null && user.getMemberCode() != null && !user.getMemberCode().isBlank()
                    ? user.getMemberCode().trim() : "-";
            String category = user != null && user.getVisitorCategory() != null && !user.getVisitorCategory().isBlank()
                    ? user.getVisitorCategory().trim() : "Umum";
            String statusText = user != null && "Active".equalsIgnoreCase(user.getStatus()) ? "Aktif" : "Ditangguhkan";

            metaStrip.add(createMetaTile("Kode Anggota", memberCode));
            metaStrip.add(createMetaTile("Kategori Pengunjung", category));
            metaStrip.add(createMetaTile("Masa Berlaku & Status", statusText + " (Seumur Hidup)"));

            JPanel actionsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
            actionsRow.setOpaque(false);

            btnSavePng = new JButton("Simpan ID Card (PNG)");
            DesignSystem.applyPrimaryButton(btnSavePng);
            btnSavePng.addActionListener(e -> handleSaveIdCardPng(this, user, cachedCardImage));

            btnCopyCode = new JButton("Salin Kode Anggota");
            DesignSystem.applySecondaryButton(btnCopyCode);
            btnCopyCode.addActionListener(e -> copyMemberCode());

            btnZoom = new JButton("Perbesar");
            DesignSystem.applySecondaryButton(btnZoom);
            btnZoom.addActionListener(e -> QrCodeHelper.showMemberIdCardDialog(this, user));

            actionsRow.add(btnSavePng);
            actionsRow.add(btnCopyCode);
            actionsRow.add(btnZoom);

            feedbackLabel = new JLabel(" ", SwingConstants.CENTER);
            feedbackLabel.setFont(DesignSystem.bodyFont(12f, Font.PLAIN));
            feedbackLabel.setForeground(DesignSystem.SUCCESS);

            JPanel bottomPanel = new JPanel();
            bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));
            bottomPanel.setOpaque(false);
            metaStrip.setAlignmentX(Component.CENTER_ALIGNMENT);
            actionsRow.setAlignmentX(Component.CENTER_ALIGNMENT);
            feedbackLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            bottomPanel.add(metaStrip);
            bottomPanel.add(Box.createVerticalStrut(18));
            bottomPanel.add(actionsRow);
            bottomPanel.add(Box.createVerticalStrut(8));
            bottomPanel.add(feedbackLabel);

            cardContainer.add(cardPreviewLabel, BorderLayout.CENTER);
            cardContainer.add(bottomPanel, BorderLayout.SOUTH);

            JPanel centerWrapper = new JPanel(new GridBagLayout());
            centerWrapper.setOpaque(false);
            centerWrapper.add(cardContainer);
            add(centerWrapper, BorderLayout.CENTER);
        }

        private JPanel createMetaTile(String label, String value) {
            JPanel tile = new JPanel(new BorderLayout(0, 4));
            tile.setBackground(DesignSystem.SURFACE_CONTAINER_LOW);
            tile.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
            tile.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

            JLabel lblKey = new JLabel(label);
            lblKey.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
            lblKey.setForeground(DesignSystem.ON_SURFACE_VARIANT);

            JLabel lblVal = new JLabel(value);
            lblVal.setFont(DesignSystem.bodyFont(13f, Font.BOLD));
            lblVal.setForeground(DesignSystem.ON_SURFACE);

            tile.add(lblKey, BorderLayout.NORTH);
            tile.add(lblVal, BorderLayout.CENTER);
            return tile;
        }

        private void copyMemberCode() {
            if (user == null || user.getMemberCode() == null || user.getMemberCode().isBlank()) {
                feedbackLabel.setForeground(DesignSystem.ERROR);
                feedbackLabel.setText("Kode anggota tidak tersedia untuk disalin.");
                return;
            }
            String code = user.getMemberCode().trim();
            java.awt.datatransfer.StringSelection selection = new java.awt.datatransfer.StringSelection(code);
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, null);
            feedbackLabel.setForeground(DesignSystem.SUCCESS);
            feedbackLabel.setText("Kode anggota " + code + " berhasil disalin ke clipboard.");
        }

        public void refreshData() {
            cachedCardImage = renderIdCardPreview(user, cardPreviewLabel, 540);
            boolean hasCard = cachedCardImage != null;
            btnSavePng.setEnabled(hasCard);
            btnCopyCode.setEnabled(hasCard);
            btnZoom.setEnabled(hasCard);
        }
    }

    private static String formatDueNote(String dueDateStr, java.time.LocalDate today) {
        if (dueDateStr == null || dueDateStr.length() < 10) return "-";
        try {
            java.time.LocalDate due = java.time.LocalDate.parse(dueDateStr.substring(0, 10));
            long diff = java.time.temporal.ChronoUnit.DAYS.between(today, due);
            if (diff < 0) return "Terlambat " + Math.abs(diff) + " hari";
            if (diff == 0) return "Jatuh tempo hari ini";
            return "Sisa " + diff + " hari";
        } catch (Exception e) {
            return "-";
        }
    }

    // ─── Nested BorrowedBooksPanel Class ─────────────────────────────────────

    public static class BorrowedBooksPanel extends JPanel {
        private final TransactionService transactionService;
        private final int userId;
        private DefaultTableModel borrowedTableModel;
        private JTable borrowedTable;
        private JLabel borrowedTitleLabel;
        private int currentPage = 1;
        private final int pageSize = 15;
        private JButton btnPrevPage;
        private JButton btnNextPage;
        private JLabel lblPage;

        public BorrowedBooksPanel(int userId) {
            this.transactionService = new TransactionService();
            this.userId = userId;

            setLayout(new BorderLayout());
            setBackground(UIManager.getColor("Panel.background"));
            setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

            initPanel();
        }

        private void initPanel() {
            JPanel headerPanel = new JPanel(new BorderLayout());
            headerPanel.setBackground(UIManager.getColor("Panel.background"));

            borrowedTitleLabel = new JLabel("Pinjaman Saya");
            borrowedTitleLabel.putClientProperty(FlatClientProperties.STYLE, "font: bold +6");
            headerPanel.add(borrowedTitleLabel, BorderLayout.WEST);

            add(headerPanel, BorderLayout.NORTH);

            String[] cols = {"ID Transaksi", "Judul Buku", "Tgl Pinjam", "Tenggat Waktu", "Tgl Kembali", "Status", "Keterangan"};
            borrowedTableModel = new DefaultTableModel(new Object[][]{}, cols) {
                @Override public boolean isCellEditable(int row, int col) { return false; }
            };
            borrowedTable = UIUtils.createStyledTable(new Object[][]{}, cols);
            borrowedTable.setModel(borrowedTableModel);

            JScrollPane scroll = new JScrollPane(borrowedTable);
            add(scroll, BorderLayout.CENTER);

            btnPrevPage = new JButton();
            btnNextPage = new JButton();
            lblPage = new JLabel("Halaman 1");

            btnPrevPage.addActionListener(e -> {
                if (currentPage > 1) {
                    currentPage--;
                    loadBorrowedData();
                }
            });

            btnNextPage.addActionListener(e -> {
                currentPage++;
                loadBorrowedData();
            });

            add(UIUtils.createPaginationPanel(btnPrevPage, btnNextPage, lblPage), BorderLayout.SOUTH);

            loadBorrowedData();
        }

        private void loadBorrowedData() {
            borrowedTitleLabel.setText("Pinjaman Saya (Memuat...)");
            borrowedTableModel.setRowCount(0);
            if (btnPrevPage != null) btnPrevPage.setEnabled(false);
            if (btnNextPage != null) btnNextPage.setEnabled(false);

            new SwingWorker<List<Transaction>, Void>() {
                @Override
                protected List<Transaction> doInBackground() {
                    return transactionService.getTransactionsByUser(userId, currentPage, pageSize);
                }

                @Override
                protected void done() {
                    try {
                        List<Transaction> txs = get();
                        java.time.LocalDate today = java.time.LocalDate.now();
                        for (Transaction tx : txs) {
                            String statusIndo = tx.getStatus();
                            String note = "-";
                            if ("Issued".equalsIgnoreCase(statusIndo)) {
                                statusIndo = "Dipinjam";
                                note = formatDueNote(tx.getDueDate(), today);
                            } else if ("Returned".equalsIgnoreCase(statusIndo)) {
                                statusIndo = "Dikembalikan";
                            } else if ("Lost".equalsIgnoreCase(statusIndo)) {
                                statusIndo = "Hilang";
                            }

                            borrowedTableModel.addRow(new Object[]{
                                tx.getTransactionId(), tx.getBookTitle(),
                                tx.getIssueDate(), tx.getDueDate(),
                                tx.getReturnDate() == null ? "-" : tx.getReturnDate(),
                                statusIndo, note
                            });
                        }
                        if (lblPage != null) {
                            lblPage.setText("Halaman " + currentPage);
                            btnPrevPage.setEnabled(currentPage > 1);
                            btnNextPage.setEnabled(txs.size() == pageSize);
                        }
                        borrowedTitleLabel.setText("Pinjaman Saya (" + borrowedTableModel.getRowCount() + " data ditampilkan)");
                    } catch (Exception e) {
                        e.printStackTrace();
                        borrowedTitleLabel.setText("Pinjaman Saya (Gagal memuat data)");
                    }
                }
            }.execute();
        }

        public void refreshTable() {
            loadBorrowedData();
        }
    }

    // ─── Nested FinesLedgerPanel Class ───────────────────────────────────────

    public static class FinesLedgerPanel extends JPanel {
        private final FineService fineService;
        private final int userId;
        private DefaultTableModel finesTableModel;
        private JTable finesTable;
        private JLabel finesTitleLabel;
        private int currentPage = 1;
        private final int pageSize = 15;
        private JButton btnPrevPage;
        private JButton btnNextPage;
        private JLabel lblPage;

        public FinesLedgerPanel(int userId) {
            this.fineService = new FineService();
            this.userId = userId;

            setLayout(new BorderLayout());
            setBackground(UIManager.getColor("Panel.background"));
            setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

            initPanel();
        }

        private void initPanel() {
            JPanel headerPanel = new JPanel(new BorderLayout());
            headerPanel.setBackground(UIManager.getColor("Panel.background"));

            finesTitleLabel = new JLabel("Tagihan Denda Saya");
            finesTitleLabel.putClientProperty(FlatClientProperties.STYLE, "font: bold +6");
            headerPanel.add(finesTitleLabel, BorderLayout.WEST);

            add(headerPanel, BorderLayout.NORTH);

            String[] cols = {"ID Denda", "ID Transaksi", "Judul Buku", "Jenis Denda", "Jumlah Denda", "Status", "Diperbarui Pada"};
            finesTableModel = new DefaultTableModel(new Object[][]{}, cols) {
                @Override public boolean isCellEditable(int row, int col) { return false; }
            };
            finesTable = UIUtils.createStyledTable(new Object[][]{}, cols);
            finesTable.setModel(finesTableModel);

            JScrollPane scroll = new JScrollPane(finesTable);
            add(scroll, BorderLayout.CENTER);

            btnPrevPage = new JButton();
            btnNextPage = new JButton();
            lblPage = new JLabel("Halaman 1");

            btnPrevPage.addActionListener(e -> {
                if (currentPage > 1) {
                    currentPage--;
                    loadFinesData();
                }
            });

            btnNextPage.addActionListener(e -> {
                currentPage++;
                loadFinesData();
            });

            add(UIUtils.createPaginationPanel(btnPrevPage, btnNextPage, lblPage), BorderLayout.SOUTH);

            loadFinesData();
        }

        private void loadFinesData() {
            finesTitleLabel.setText("Tagihan Denda Saya (Memuat...)");
            finesTableModel.setRowCount(0);
            if (btnPrevPage != null) btnPrevPage.setEnabled(false);
            if (btnNextPage != null) btnNextPage.setEnabled(false);

            new SwingWorker<List<Fine>, Void>() {
                @Override
                protected List<Fine> doInBackground() {
                    return fineService.getFinesByUser(userId, currentPage, pageSize);
                }

                @Override
                protected void done() {
                    try {
                        List<Fine> fines = get();
                        for (Fine f : fines) {
                            String statusIndo = "Paid".equalsIgnoreCase(f.getStatus()) ? "Lunas" : "Belum Lunas";
                            String fineTypeIndo = "Lost".equalsIgnoreCase(f.getFineType()) ? "Buku Hilang" : "Keterlambatan";
                            finesTableModel.addRow(new Object[]{
                                f.getFineId(), f.getTransactionId(), f.getBookTitle(),
                                fineTypeIndo,
                                String.format("Rp %,.2f", f.getAmount()), statusIndo,
                                f.getUpdatedAt() == null ? "-" : f.getUpdatedAt()
                            });
                        }
                        if (lblPage != null) {
                            lblPage.setText("Halaman " + currentPage);
                            btnPrevPage.setEnabled(currentPage > 1);
                            btnNextPage.setEnabled(fines.size() == pageSize);
                        }
                        finesTitleLabel.setText("Tagihan Denda Saya (" + finesTableModel.getRowCount() + " data ditampilkan)");
                    } catch (Exception e) {
                        e.printStackTrace();
                        finesTitleLabel.setText("Tagihan Denda Saya (Gagal memuat data)");
                    }
                }
            }.execute();
        }

        public void refreshTable() {
            loadFinesData();
        }
    }

    // ─── Nested SearchCatalogPanel Class ─────────────────────────────────────

    public static class SearchCatalogPanel extends JPanel {
        private final BookService bookService;
        private DefaultTableModel catalogTableModel;
        private JTable catalogTable;
        private JLabel catalogTitleLabel;
        private int currentPage = 1;
        private final int pageSize = 15;
        private JButton btnPrevPage;
        private JButton btnNextPage;
        private JLabel lblPage;
        private JTextField txtSearch;

        public SearchCatalogPanel() {
            this.bookService = new BookService();

            setLayout(new BorderLayout());
            setBackground(UIManager.getColor("Panel.background"));
            setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

            initPanel();
        }

        private void initPanel() {
            JPanel headerPanel = new JPanel(new BorderLayout());
            headerPanel.setBackground(UIManager.getColor("Panel.background"));

            catalogTitleLabel = new JLabel("Katalog Perpustakaan");
            catalogTitleLabel.putClientProperty(FlatClientProperties.STYLE, "font: bold +6");
            headerPanel.add(catalogTitleLabel, BorderLayout.WEST);

            JPanel controlsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            controlsPanel.setBackground(UIManager.getColor("Panel.background"));

            txtSearch = new JTextField(20);
            txtSearch.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari judul, penulis, kata kunci...");
            txtSearch.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, new com.formdev.flatlaf.icons.FlatSearchIcon());
            txtSearch.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
            txtSearch.putClientProperty(FlatClientProperties.STYLE, "arc: 999; margin: 4, 10, 4, 10");
            txtSearch.addActionListener(e -> {
                currentPage = 1;
                loadCatalogData(txtSearch.getText());
            });
            txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                @Override public void insertUpdate(javax.swing.event.DocumentEvent e) {}
                @Override public void removeUpdate(javax.swing.event.DocumentEvent e) {
                    if (txtSearch.getText().trim().isEmpty()) {
                        currentPage = 1;
                        loadCatalogData(null);
                    }
                }
                @Override public void changedUpdate(javax.swing.event.DocumentEvent e) {}
            });

            JButton btnSearch = new JButton("Cari");
            DesignSystem.applyPrimaryButton(btnSearch);
            btnSearch.addActionListener(e -> {
                currentPage = 1;
                loadCatalogData(txtSearch.getText());
            });

            controlsPanel.add(txtSearch);
            controlsPanel.add(btnSearch);
            headerPanel.add(controlsPanel, BorderLayout.EAST);

            add(headerPanel, BorderLayout.NORTH);

            String[] cols = {"Judul", "Penulis", "Penerbit", "Nomor Panggil", "Tersedia"};
            catalogTableModel = new DefaultTableModel(new Object[][]{}, cols) {
                @Override public boolean isCellEditable(int row, int col) { return false; }
            };
            catalogTable = UIUtils.createStyledTable(new Object[][]{}, cols);
            catalogTable.setModel(catalogTableModel);

            catalogTable.setRowHeight(40);

            JScrollPane scroll = new JScrollPane(catalogTable);
            add(scroll, BorderLayout.CENTER);

            btnPrevPage = new JButton();
            btnNextPage = new JButton();
            lblPage = new JLabel("Halaman 1");

            btnPrevPage.addActionListener(e -> {
                if (currentPage > 1) {
                    currentPage--;
                    loadCatalogData(txtSearch.getText());
                }
            });

            btnNextPage.addActionListener(e -> {
                currentPage++;
                loadCatalogData(txtSearch.getText());
            });

            add(UIUtils.createPaginationPanel(btnPrevPage, btnNextPage, lblPage), BorderLayout.SOUTH);

            loadCatalogData(null);
        }

        private void loadCatalogData(String searchQuery) {
            catalogTitleLabel.setText("Katalog Perpustakaan (Memuat...)");
            catalogTableModel.setRowCount(0);
            if (btnPrevPage != null) btnPrevPage.setEnabled(false);
            if (btnNextPage != null) btnNextPage.setEnabled(false);

            final String trimmedQuery = searchQuery == null ? "" : searchQuery.trim();
            new SwingWorker<List<Book>, Void>() {
                @Override
                protected List<Book> doInBackground() {
                    if (trimmedQuery.isEmpty()) {
                        return bookService.getAllBooks(currentPage, pageSize);
                    } else {
                        return bookService.searchBooks(trimmedQuery, currentPage, pageSize);
                    }
                }

                @Override
                protected void done() {
                    try {
                        List<Book> books = get();
                        for (Book b : books) {
                            catalogTableModel.addRow(new Object[]{
                                b.getTitle(), b.getAuthor(), b.getPublisher(),
                                b.getCallNumber(), b.getAvailableCopies() + " / " + b.getTotalCopies()
                            });
                        }
                        if (lblPage != null) {
                            lblPage.setText("Halaman " + currentPage);
                            btnPrevPage.setEnabled(currentPage > 1);
                            btnNextPage.setEnabled(books.size() == pageSize);
                        }
                        catalogTitleLabel.setText("Katalog Perpustakaan (" + catalogTableModel.getRowCount() + " data ditampilkan)");
                    } catch (Exception e) {
                        e.printStackTrace();
                        catalogTitleLabel.setText("Katalog Perpustakaan (Gagal memuat data)");
                    }
                }
            }.execute();
        }

        public void refreshTable() {
            loadCatalogData(txtSearch != null ? txtSearch.getText() : null);
        }
    }

    // ─── Settings Panel (Member Password Change) ─────────────────────────────
    
    private class MemberSettingsPanel extends JPanel {
        private final UserService userService = new UserService();
        private JPasswordField txtOldPassword;
        private JPasswordField txtNewPassword;
        private JPasswordField txtConfirmPassword;
        private JButton btnSave;

        public MemberSettingsPanel() {
            setLayout(new BorderLayout());
            setBackground(DesignSystem.SURFACE);
            setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

            JPanel headerPanel = new JPanel(new BorderLayout());
            headerPanel.setBackground(DesignSystem.SURFACE);
            JLabel title = new JLabel("Ubah Kata Sandi");
            title.putClientProperty(FlatClientProperties.STYLE, "font: bold +6");
            headerPanel.add(title, BorderLayout.WEST);
            add(headerPanel, BorderLayout.NORTH);

            JPanel card = UIUtils.createCardPanel(new GridBagLayout());
            card.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.insets = new Insets(10, 10, 10, 10);
            gbc.weightx = 1.0;

            int row = 0;

            gbc.gridx = 0; gbc.gridy = row++;
            JLabel lblOld = new JLabel("Kata Sandi Lama");
            lblOld.setFont(DesignSystem.bodyFont(13f, Font.BOLD));
            card.add(lblOld, gbc);

            gbc.gridy = row++;
            txtOldPassword = new JPasswordField(20);
            txtOldPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true; arc: 8; margin: 8, 12, 8, 12");
            card.add(txtOldPassword, gbc);

            gbc.gridy = row++;
            card.add(Box.createVerticalStrut(10), gbc);

            gbc.gridy = row++;
            JLabel lblNew = new JLabel("Kata Sandi Baru");
            lblNew.setFont(DesignSystem.bodyFont(13f, Font.BOLD));
            card.add(lblNew, gbc);

            gbc.gridy = row++;
            txtNewPassword = new JPasswordField(20);
            txtNewPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true; arc: 8; margin: 8, 12, 8, 12");
            card.add(txtNewPassword, gbc);

            gbc.gridy = row++;
            JLabel lblConfirm = new JLabel("Konfirmasi Kata Sandi Baru");
            lblConfirm.setFont(DesignSystem.bodyFont(13f, Font.BOLD));
            card.add(lblConfirm, gbc);

            gbc.gridy = row++;
            txtConfirmPassword = new JPasswordField(20);
            txtConfirmPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true; arc: 8; margin: 8, 12, 8, 12");
            card.add(txtConfirmPassword, gbc);

            gbc.gridy = row++;
            card.add(Box.createVerticalStrut(20), gbc);

            gbc.gridy = row++;
            btnSave = new JButton("Simpan Perubahan");
            DesignSystem.applyPrimaryButton(btnSave);
            btnSave.setFont(DesignSystem.bodyFont(14f, Font.BOLD));
            btnSave.setPreferredSize(new Dimension(0, 44));
            btnSave.addActionListener(e -> handleChangePassword());
            card.add(btnSave, gbc);

            JPanel centerWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER));
            centerWrapper.setBackground(DesignSystem.SURFACE);
            centerWrapper.add(card);

            add(centerWrapper, BorderLayout.CENTER);
        }

        private void handleChangePassword() {
            String oldPass = new String(txtOldPassword.getPassword());
            String newPass = new String(txtNewPassword.getPassword());
            String confirmPass = new String(txtConfirmPassword.getPassword());

            if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Semua kolom harus diisi!", "Kesalahan Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!newPass.equals(confirmPass)) {
                JOptionPane.showMessageDialog(this, "Kata sandi baru tidak cocok dengan konfirmasi!", "Kesalahan Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (newPass.length() < 6) {
                JOptionPane.showMessageDialog(this, "Kata sandi baru minimal 6 karakter!", "Kesalahan Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }

            btnSave.setEnabled(false);
            new SwingWorker<Boolean, Void>() {
                @Override
                protected Boolean doInBackground() throws Exception {
                    return userService.changePassword(loggedInUser.getUserId(), oldPass, newPass);
                }

                @Override
                protected void done() {
                    try {
                        boolean success = get();
                        if (success) {
                            JOptionPane.showMessageDialog(MemberSettingsPanel.this, "Kata sandi berhasil diubah!", "Sukses", JOptionPane.INFORMATION_MESSAGE);
                            txtOldPassword.setText("");
                            txtNewPassword.setText("");
                            txtConfirmPassword.setText("");
                        } else {
                            JOptionPane.showMessageDialog(MemberSettingsPanel.this, "Kata sandi lama salah!", "Kesalahan", JOptionPane.ERROR_MESSAGE);
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(MemberSettingsPanel.this, "Gagal mengubah kata sandi: " + ex.getMessage(), "Error Database", JOptionPane.ERROR_MESSAGE);
                    } finally {
                        btnSave.setEnabled(true);
                    }
                }
            }.execute();
        }
    }
}
