package com.kelompok1.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.kelompok1.model.User;
import com.kelompok1.model.Book;
import com.kelompok1.service.BookService;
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
        mainContentPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        // Initialize Panels
        homePanel = new MemberHomePanel(loggedInUser, tabName -> {
            sidebar.setSelectedTab(tabName);
            onTabSelected(tabName);
        });
        catalogPanel = new SearchCatalogPanel();
        roomPanel = new MemberRoomBookingPanel(loggedInUser);
        idCardPanel = new DigitalIdCardPanel(loggedInUser);
        settingsPanel = new MemberSettingsPanel();

        mainContentPanel.add(homePanel, "Dashboard");
        mainContentPanel.add(catalogPanel, "Catalog");
        mainContentPanel.add(roomPanel, "Room");
        mainContentPanel.add(idCardPanel, "IdCard");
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
            btnSettings  = createNavButton("Pengaturan",      "Settings",  IconType.SETTINGS);

            group.add(btnDashboard);
            group.add(btnCatalog);
            group.add(btnRoom);
            group.add(btnIdCard);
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
                "borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; " +
                "hoverBackground: #eef0f3; " +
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
                case "Settings"  -> btnSettings.setSelected(true);
            }
        }

        private enum IconType { HOME, USERS, BOOK, ROOM, ID_CARD, DOCUMENT, SETTINGS, LOGOUT }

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
                    "borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; " +
                    "selectedBackground: #86000d; " +
                    "selectedForeground: #ffffff; " +
                    "hoverBackground: #eef0f3; " +
                    "font: +0"
                );
            }

            @Override
            protected void paintComponent(Graphics g) {
                if (isSelected()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(DesignSystem.PRIMARY);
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
        private final java.util.function.Consumer<String> navigateTabAction;
        private final BookService bookService = new BookService();
        private final com.kelompok1.service.RoomBookingService roomBookingService = new com.kelompok1.service.RoomBookingService();

        private JLabel homeQrLabel;
        private JLabel lblQrHint;
        private JButton btnCopyCode;
        private Timer copyFeedbackTimer;

        private JLabel lblCatalogSummary;
        private JLabel lblRoomStatus;
        private JLabel lblRoomDetail;
        private JLabel lblBookingSummary;
        private JLabel lblBookingSub;
        private JPanel bookingsContentPanel;

        public MemberHomePanel(User user) {
            this(user, (java.util.function.Consumer<String>) null);
        }

        public MemberHomePanel(User user, Runnable openIdCardTabAction) {
            this(user, tabName -> {
                if ("IdCard".equals(tabName) && openIdCardTabAction != null) {
                    openIdCardTabAction.run();
                }
            });
        }

        public MemberHomePanel(User user, java.util.function.Consumer<String> navigateTabAction) {
            this.user = user;
            this.navigateTabAction = navigateTabAction;
            setLayout(new BorderLayout());
            setBackground(DesignSystem.SURFACE);

            initComponents();
            refreshData();
        }

        private void initComponents() {
            JPanel dashPanel = new ScrollablePanel();
            dashPanel.setLayout(new BoxLayout(dashPanel, BoxLayout.Y_AXIS));
            dashPanel.setBackground(DesignSystem.SURFACE);
            dashPanel.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));

            // 1. Hero Welcome Banner + Integrated Quick QR Pass
            JPanel welcomePanel = new JPanel(new BorderLayout(24, 0)) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(DesignSystem.PRIMARY);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.dispose();
                    super.paintComponent(g);
                }

                @Override
                public Dimension getMaximumSize() {
                    return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
                }
            };
            welcomePanel.setOpaque(false);
            welcomePanel.setBorder(BorderFactory.createEmptyBorder(20, 26, 20, 24));
            welcomePanel.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel welcomeTextPanel = new JPanel();
            welcomeTextPanel.setLayout(new BoxLayout(welcomeTextPanel, BoxLayout.Y_AXIS));
            welcomeTextPanel.setOpaque(false);

            String displayName = user != null && user.getFullName() != null && !user.getFullName().isBlank()
                    ? user.getFullName() : "Anggota";
            JLabel lblGreeting = new JLabel("Halo, " + displayName + "!");
            lblGreeting.setFont(DesignSystem.displayFont(24f, Font.BOLD));
            lblGreeting.setForeground(Color.WHITE);
            lblGreeting.setAlignmentX(Component.LEFT_ALIGNMENT);

            String memberCode = user != null && user.getMemberCode() != null && !user.getMemberCode().isBlank()
                    ? user.getMemberCode().trim() : "-";
            String category = user != null && user.getVisitorCategory() != null && !user.getVisitorCategory().isBlank()
                    ? user.getVisitorCategory() : "Umum";
            String statusText = user != null && "Active".equalsIgnoreCase(user.getStatus()) ? "Aktif" : "Ditangguhkan";
            JLabel lblSubGreeting = new JLabel("Kode Anggota: " + memberCode + "  •  Kategori: " + category + "  •  Status Akun: " + statusText);
            lblSubGreeting.setFont(DesignSystem.bodyFont(13f, Font.PLAIN));
            lblSubGreeting.setForeground(new Color(255, 255, 255, 225));
            lblSubGreeting.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel heroActions = new JPanel();
            heroActions.setLayout(new BoxLayout(heroActions, BoxLayout.X_AXIS));
            heroActions.setOpaque(false);
            heroActions.setAlignmentX(Component.LEFT_ALIGNMENT);

            JButton btnRoomQuick = new JButton("Reservasi Ruang");
            btnRoomQuick.setFont(DesignSystem.bodyFont(12.5f, Font.BOLD));
            btnRoomQuick.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnRoomQuick.putClientProperty(FlatClientProperties.STYLE,
                    "background: #ffffff; foreground: #86000d; borderWidth: 0; " +
                    "focusWidth: 0; innerFocusWidth: 0; arc: 8; margin: 8, 16, 8, 16; font: bold");
            btnRoomQuick.addActionListener(e -> navigateTo("Room", null));

            JButton btnCatalogQuick = new JButton("Katalog Buku");
            btnCatalogQuick.setFont(DesignSystem.bodyFont(12.5f, Font.BOLD));
            btnCatalogQuick.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnCatalogQuick.putClientProperty(FlatClientProperties.STYLE,
                    "background: #9e1b26; foreground: #ffffff; borderColor: #d48289; borderWidth: 1; " +
                    "focusWidth: 0; innerFocusWidth: 0; arc: 8; margin: 8, 16, 8, 16; font: bold");
            btnCatalogQuick.addActionListener(e -> navigateTo("Catalog", null));

            btnCopyCode = new JButton("Salin Kode");
            btnCopyCode.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
            btnCopyCode.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnCopyCode.putClientProperty(FlatClientProperties.STYLE,
                    "background: #70000b; foreground: #ffffff; borderColor: #b85d65; borderWidth: 1; " +
                    "focusWidth: 0; innerFocusWidth: 0; arc: 8; margin: 8, 14, 8, 14; font: bold");
            btnCopyCode.addActionListener(e -> copyMemberCodeInline());

            heroActions.add(btnRoomQuick);
            heroActions.add(Box.createHorizontalStrut(10));
            heroActions.add(btnCatalogQuick);
            heroActions.add(Box.createHorizontalStrut(10));
            heroActions.add(btnCopyCode);

            welcomeTextPanel.add(lblGreeting);
            welcomeTextPanel.add(Box.createVerticalStrut(6));
            welcomeTextPanel.add(lblSubGreeting);
            welcomeTextPanel.add(Box.createVerticalStrut(16));
            welcomeTextPanel.add(heroActions);

            JPanel welcomeTextWrap = new JPanel(new GridBagLayout());
            welcomeTextWrap.setOpaque(false);
            GridBagConstraints tgbc = new GridBagConstraints();
            tgbc.gridx = 0;
            tgbc.gridy = 0;
            tgbc.weightx = 1.0;
            tgbc.anchor = GridBagConstraints.WEST;
            tgbc.fill = GridBagConstraints.HORIZONTAL;
            welcomeTextWrap.add(welcomeTextPanel, tgbc);

            // Compact Quick QR Check-In Pass integrated on the right of the Hero
            JPanel qrPassBox = new JPanel();
            qrPassBox.setLayout(new BoxLayout(qrPassBox, BoxLayout.Y_AXIS));
            qrPassBox.setOpaque(false);

            JPanel qrWhiteTile = new JPanel(new BorderLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Color.WHITE);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            qrWhiteTile.setOpaque(false);
            qrWhiteTile.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
            qrWhiteTile.setPreferredSize(new Dimension(100, 100));
            qrWhiteTile.setMinimumSize(new Dimension(100, 100));
            qrWhiteTile.setMaximumSize(new Dimension(100, 100));
            qrWhiteTile.setAlignmentX(Component.CENTER_ALIGNMENT);
            qrWhiteTile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            qrWhiteTile.setToolTipText("Klik untuk memperbesar & menyimpan ID Card Digital");
            qrWhiteTile.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    QrCodeHelper.showMemberIdCardDialog(MemberHomePanel.this, user);
                }
            });

            homeQrLabel = new JLabel("QR", SwingConstants.CENTER);
            homeQrLabel.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
            homeQrLabel.setForeground(DesignSystem.ON_SURFACE_VARIANT);
            qrWhiteTile.add(homeQrLabel, BorderLayout.CENTER);

            lblQrHint = new JLabel("Perbesar ID Card", SwingConstants.CENTER);
            lblQrHint.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
            lblQrHint.setForeground(new Color(255, 255, 255, 225));
            lblQrHint.setAlignmentX(Component.CENTER_ALIGNMENT);
            lblQrHint.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            lblQrHint.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    QrCodeHelper.showMemberIdCardDialog(MemberHomePanel.this, user);
                }
            });

            qrPassBox.add(qrWhiteTile);
            qrPassBox.add(Box.createVerticalStrut(6));
            qrPassBox.add(lblQrHint);

            JPanel qrPassWrap = new JPanel(new GridBagLayout());
            qrPassWrap.setOpaque(false);
            qrPassWrap.add(qrPassBox);

            welcomePanel.add(welcomeTextWrap, BorderLayout.CENTER);
            welcomePanel.add(qrPassWrap, BorderLayout.EAST);

            dashPanel.add(welcomePanel);
            dashPanel.add(Box.createVerticalStrut(18));

            // 2. Single Unified 3-Column Summary Bar (replaces 3 separate cards)
            JPanel summaryBar = UIUtils.createCardPanel(new GridLayout(1, 3, 0, 0));
            summaryBar.setBorder(BorderFactory.createEmptyBorder(14, 0, 14, 0));
            summaryBar.setAlignmentX(Component.LEFT_ALIGNMENT);

            lblCatalogSummary = new JLabel("Open Access");
            JPanel segCatalog = createSummarySegment(
                    "KOLEKSI PERPUSTAKAAN",
                    lblCatalogSummary,
                    new JLabel("Baca di tempat • Bebas cari di katalog"),
                    true
            );

            lblRoomStatus = new JLabel("08:00 - 18:00");
            lblRoomDetail = new JLabel("Maks. 3 jam/sesi • Wi-Fi gratis");
            JPanel segRoom = createSummarySegment(
                    "RUANG DISKUSI (KAP. 8 ORANG)",
                    lblRoomStatus,
                    lblRoomDetail,
                    true
            );

            lblBookingSummary = new JLabel("0 Reservasi Aktif");
            lblBookingSub = new JLabel("Maks. 2 reservasi aktif per anggota");
            JPanel segBookings = createSummarySegment(
                    "RESERVASI RUANG SAYA",
                    lblBookingSummary,
                    lblBookingSub,
                    false
            );

            summaryBar.add(segCatalog);
            summaryBar.add(segRoom);
            summaryBar.add(segBookings);

            JPanel summaryWrap = new JPanel(new BorderLayout()) {
                @Override
                public Dimension getMaximumSize() {
                    return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
                }
            };
            summaryWrap.setOpaque(false);
            summaryWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
            summaryWrap.add(summaryBar, BorderLayout.CENTER);

            dashPanel.add(summaryWrap);
            dashPanel.add(Box.createVerticalStrut(18));

            // 3. Member Room Bookings Card (flat hairline-divided rows inside)
            JPanel bookingsCard = UIUtils.createCardPanel(new BorderLayout(0, 12));
            bookingsCard.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
            bookingsCard.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel bookingsHeader = new JPanel(new BorderLayout(8, 0));
            bookingsHeader.setOpaque(false);
            JPanel bookingsHeaderTexts = new JPanel();
            bookingsHeaderTexts.setLayout(new BoxLayout(bookingsHeaderTexts, BoxLayout.Y_AXIS));
            bookingsHeaderTexts.setOpaque(false);

            JLabel lblBookingsTitle = new JLabel("Reservasi Ruang Diskusi");
            lblBookingsTitle.setFont(DesignSystem.displayFont(15.5f, Font.BOLD));
            lblBookingsTitle.setForeground(DesignSystem.ON_SURFACE);
            JLabel lblBookingsSub = new JLabel("Jadwal aktif & riwayat reservasi terbaru Anda");
            lblBookingsSub.setFont(DesignSystem.bodyFont(12f, Font.PLAIN));
            lblBookingsSub.setForeground(DesignSystem.ON_SURFACE_VARIANT);
            bookingsHeaderTexts.add(lblBookingsTitle);
            bookingsHeaderTexts.add(Box.createVerticalStrut(2));
            bookingsHeaderTexts.add(lblBookingsSub);
            bookingsHeader.add(bookingsHeaderTexts, BorderLayout.WEST);

            JButton btnManageRooms = new JButton("Kelola Reservasi");
            DesignSystem.applySecondaryButton(btnManageRooms);
            btnManageRooms.setFont(DesignSystem.bodyFont(12f, Font.BOLD));
            btnManageRooms.addActionListener(e -> navigateTo("Room", null));
            JPanel manageWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            manageWrap.setOpaque(false);
            manageWrap.add(btnManageRooms);
            bookingsHeader.add(manageWrap, BorderLayout.EAST);

            bookingsContentPanel = new JPanel(new BorderLayout());
            bookingsContentPanel.setOpaque(false);
            renderBookingsList(java.util.Collections.emptyList());

            bookingsCard.add(bookingsHeader, BorderLayout.NORTH);
            bookingsCard.add(bookingsContentPanel, BorderLayout.CENTER);

            JPanel bookingsWrap = new JPanel(new BorderLayout()) {
                @Override
                public Dimension getMaximumSize() {
                    return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
                }
            };
            bookingsWrap.setOpaque(false);
            bookingsWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
            bookingsWrap.add(bookingsCard, BorderLayout.CENTER);

            dashPanel.add(bookingsWrap);
            dashPanel.add(Box.createVerticalStrut(22));

            // 4. Flat Service Info Section directly on surface (no card wrapper, no nested tile cards)
            JPanel infoSection = new JPanel(new BorderLayout(0, 12)) {
                @Override
                public Dimension getMaximumSize() {
                    return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
                }
            };
            infoSection.setOpaque(false);
            infoSection.setAlignmentX(Component.LEFT_ALIGNMENT);
            infoSection.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, DesignSystem.SURFACE_CONTAINER_HIGH),
                    BorderFactory.createEmptyBorder(18, 2, 4, 2)
            ));

            JLabel lblInfoTitle = new JLabel("INFORMASI LAYANAN & KETENTUAN PENGUNJUNG");
            lblInfoTitle.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
            lblInfoTitle.setForeground(DesignSystem.ON_SURFACE_VARIANT);
            infoSection.add(lblInfoTitle, BorderLayout.NORTH);

            JPanel infoGrid = new JPanel(new GridLayout(2, 2, 32, 14));
            infoGrid.setOpaque(false);
            infoGrid.add(createFlatInfoItem(
                    "Keanggotaan Gratis Seumur Hidup",
                    "Kartu anggota digital (QR) aktif selamanya tanpa biaya perpanjangan atau masa kedaluwarsa."
            ));
            infoGrid.add(createFlatInfoItem(
                    "Scan Kedatangan (Check-In)",
                    "Tunjukkan QR di pojok kanan atas atau menu ID Card Digital di layar Scan Pengunjung setiap kali tiba."
            ));
            infoGrid.add(createFlatInfoItem(
                    "Layanan Baca di Tempat (Open Access)",
                    "Pengunjung bebas mencari dan membaca seluruh koleksi di area perpustakaan tanpa peminjaman ke luar."
            ));
            infoGrid.add(createFlatInfoItem(
                    "Wi-Fi Gratis & Ruang Diskusi",
                    "Tersedia akses Wi-Fi gratis serta Ruang Diskusi berkapasitas 8 orang (maks. 3 jam per sesi)."
            ));
            infoSection.add(infoGrid, BorderLayout.CENTER);

            dashPanel.add(infoSection);

            JScrollPane scrollPane = new JScrollPane(dashPanel);
            scrollPane.setBorder(BorderFactory.createEmptyBorder());
            scrollPane.getVerticalScrollBar().setUnitIncrement(16);
            scrollPane.setBackground(DesignSystem.SURFACE);
            scrollPane.getViewport().setBackground(DesignSystem.SURFACE);
            add(scrollPane, BorderLayout.CENTER);
        }

        private JPanel createSummarySegment(String label, JLabel valueLabel, JLabel subLabel, boolean rightDivider) {
            JPanel seg = new JPanel(new BorderLayout(0, 4));
            seg.setOpaque(false);
            seg.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 0, rightDivider ? 1 : 0, DesignSystem.SURFACE_CONTAINER_HIGH),
                    BorderFactory.createEmptyBorder(2, 22, 2, 22)
            ));

            JLabel lblTitle = new JLabel(label);
            lblTitle.setFont(DesignSystem.bodyFont(10.5f, Font.BOLD));
            lblTitle.setForeground(DesignSystem.ON_SURFACE_VARIANT);

            valueLabel.setFont(DesignSystem.displayFont(20f, Font.BOLD));
            valueLabel.setForeground(DesignSystem.ON_SURFACE);

            subLabel.setFont(DesignSystem.bodyFont(11.5f, Font.PLAIN));
            subLabel.setForeground(DesignSystem.ON_SURFACE_VARIANT);

            seg.add(lblTitle, BorderLayout.NORTH);
            seg.add(valueLabel, BorderLayout.CENTER);
            seg.add(subLabel, BorderLayout.SOUTH);
            return seg;
        }

        private JPanel createFlatInfoItem(String title, String description) {
            JPanel item = new JPanel(new BorderLayout(0, 3));
            item.setOpaque(false);

            JLabel lblTitle = new JLabel("•  " + title);
            lblTitle.setFont(DesignSystem.bodyFont(12.5f, Font.BOLD));
            lblTitle.setForeground(DesignSystem.ON_SURFACE);

            JLabel lblDesc = new JLabel("<html>" + description + "</html>");
            lblDesc.setFont(DesignSystem.bodyFont(11.5f, Font.PLAIN));
            lblDesc.setForeground(DesignSystem.ON_SURFACE_VARIANT);
            lblDesc.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));

            item.add(lblTitle, BorderLayout.NORTH);
            item.add(lblDesc, BorderLayout.CENTER);
            return item;
        }

        private void navigateTo(String tabName, Runnable fallback) {
            if (navigateTabAction != null) {
                navigateTabAction.accept(tabName);
            } else if (fallback != null) {
                fallback.run();
            }
        }

        private void copyMemberCodeInline() {
            if (user == null || user.getMemberCode() == null || user.getMemberCode().isBlank()) {
                return;
            }
            String code = user.getMemberCode().trim();
            java.awt.datatransfer.StringSelection selection = new java.awt.datatransfer.StringSelection(code);
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, null);
            if (btnCopyCode != null) {
                btnCopyCode.setText("Tersalin: " + code);
                if (copyFeedbackTimer != null) {
                    copyFeedbackTimer.stop();
                }
                copyFeedbackTimer = new Timer(2200, e -> btnCopyCode.setText("Salin Kode"));
                copyFeedbackTimer.setRepeats(false);
                copyFeedbackTimer.start();
            }
        }

        private void renderBookingsList(List<com.kelompok1.model.RoomBooking> bookings) {
            bookingsContentPanel.removeAll();
            if (bookings == null || bookings.isEmpty()) {
                JPanel emptyBox = new JPanel(new GridBagLayout());
                emptyBox.setOpaque(false);
                emptyBox.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(1, 0, 0, 0, DesignSystem.SURFACE_CONTAINER_HIGH),
                        BorderFactory.createEmptyBorder(24, 16, 16, 16)
                ));

                JPanel stack = new JPanel();
                stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
                stack.setOpaque(false);

                JLabel lblEmptyTitle = new JLabel("Belum ada reservasi ruang diskusi", SwingConstants.CENTER);
                lblEmptyTitle.setFont(DesignSystem.bodyFont(13.5f, Font.BOLD));
                lblEmptyTitle.setForeground(DesignSystem.ON_SURFACE);
                lblEmptyTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

                JLabel lblEmptySub = new JLabel("Pesan ruang diskusi berkapasitas 8 orang secara gratis untuk rapat atau belajar kelompok.", SwingConstants.CENTER);
                lblEmptySub.setFont(DesignSystem.bodyFont(12f, Font.PLAIN));
                lblEmptySub.setForeground(DesignSystem.ON_SURFACE_VARIANT);
                lblEmptySub.setAlignmentX(Component.CENTER_ALIGNMENT);

                JButton btnCreate = new JButton("Buat Reservasi Sekarang");
                DesignSystem.applyPrimaryButton(btnCreate);
                btnCreate.setAlignmentX(Component.CENTER_ALIGNMENT);
                btnCreate.addActionListener(e -> navigateTo("Room", null));

                stack.add(lblEmptyTitle);
                stack.add(Box.createVerticalStrut(4));
                stack.add(lblEmptySub);
                stack.add(Box.createVerticalStrut(14));
                stack.add(btnCreate);

                emptyBox.add(stack);
                bookingsContentPanel.add(emptyBox, BorderLayout.CENTER);
            } else {
                JPanel listStack = new JPanel();
                listStack.setLayout(new BoxLayout(listStack, BoxLayout.Y_AXIS));
                listStack.setOpaque(false);

                int limit = Math.min(4, bookings.size());
                for (int i = 0; i < limit; i++) {
                    com.kelompok1.model.RoomBooking b = bookings.get(i);
                    listStack.add(createBookingRow(b, i == 0, i < limit - 1));
                }
                bookingsContentPanel.add(listStack, BorderLayout.NORTH);
            }
            bookingsContentPanel.revalidate();
            bookingsContentPanel.repaint();
        }

        private JPanel createBookingRow(com.kelompok1.model.RoomBooking b, boolean topBorder, boolean bottomBorder) {
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setOpaque(false);
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(topBorder ? 1 : 0, 0, bottomBorder ? 1 : 0, 0, DesignSystem.SURFACE_CONTAINER_HIGH),
                    BorderFactory.createEmptyBorder(11, 2, 11, 2)
            ));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

            String rsvCode = com.kelompok1.service.RoomBookingService.formatReservationCode(b.getBookingId());
            String purpose = b.getPurpose() != null && !b.getPurpose().isBlank() ? b.getPurpose() : "Diskusi Kelompok";
            String dateStr = b.getBookingDate() != null ? b.getBookingDate() : "-";
            String timeStr = (b.getStartTime() != null ? b.getStartTime() : "--:--")
                    + " - " + (b.getEndTime() != null ? b.getEndTime() : "--:--");

            JPanel left = new JPanel();
            left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
            left.setOpaque(false);

            JLabel lblTop = new JLabel(rsvCode + "  •  " + dateStr + " (" + timeStr + ")");
            lblTop.setFont(DesignSystem.bodyFont(13f, Font.BOLD));
            lblTop.setForeground(DesignSystem.ON_SURFACE);

            JLabel lblBottom = new JLabel(purpose + "  •  " + b.getParticipantCount() + " peserta");
            lblBottom.setFont(DesignSystem.bodyFont(11.5f, Font.PLAIN));
            lblBottom.setForeground(DesignSystem.ON_SURFACE_VARIANT);

            left.add(lblTop);
            left.add(Box.createVerticalStrut(2));
            left.add(lblBottom);

            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
            right.setOpaque(false);

            String statusIndo = com.kelompok1.service.RoomBookingService.formatStatusIndo(b.getStatus());
            JLabel badge = createStatusBadge(b.getStatus(), statusIndo);
            right.add(badge);

            if ("Booked".equalsIgnoreCase(b.getStatus()) || "In Use".equalsIgnoreCase(b.getStatus())) {
                JButton btnPass = new JButton("QR");
                DesignSystem.applySecondaryButton(btnPass);
                btnPass.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
                btnPass.putClientProperty(FlatClientProperties.STYLE,
                        "background: #ffffff; foreground: #191c1e; borderColor: #e4beba; borderWidth: 1; " +
                        "focusWidth: 0; innerFocusWidth: 0; arc: 8; margin: 4, 10, 4, 10; font: bold");
                btnPass.addActionListener(e -> QrCodeHelper.showReservationPassDialog(MemberHomePanel.this, b));
                right.add(btnPass);
            }

            row.add(left, BorderLayout.CENTER);
            row.add(right, BorderLayout.EAST);
            return row;
        }

        private JLabel createStatusBadge(String rawStatus, String label) {
            final Color bg;
            final Color fg;
            if ("In Use".equalsIgnoreCase(rawStatus)) {
                bg = new Color(0xe6f4ea);
                fg = DesignSystem.SUCCESS;
            } else if ("Booked".equalsIgnoreCase(rawStatus)) {
                bg = new Color(0xe8eaf6);
                fg = DesignSystem.TERTIARY;
            } else if ("Cancelled".equalsIgnoreCase(rawStatus)) {
                bg = new Color(0xfce8e6);
                fg = DesignSystem.ERROR;
            } else {
                bg = DesignSystem.SURFACE_CONTAINER;
                fg = DesignSystem.SECONDARY;
            }
            JLabel badge = new JLabel(label) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(bg);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            badge.setOpaque(false);
            badge.setFont(DesignSystem.bodyFont(11f, Font.BOLD));
            badge.setForeground(fg);
            badge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            return badge;
        }

        public void refreshData() {
            boolean hasCode = user != null && user.getMemberCode() != null && !user.getMemberCode().isBlank();
            if (btnCopyCode != null) {
                btnCopyCode.setEnabled(hasCode);
            }
            if (homeQrLabel != null) {
                if (hasCode) {
                    try {
                        java.awt.image.BufferedImage qr = QrCodeHelper.generateQrImage(user.getMemberCode().trim(), 88);
                        homeQrLabel.setText(null);
                        homeQrLabel.setIcon(new ImageIcon(qr));
                    } catch (Exception ex) {
                        homeQrLabel.setIcon(null);
                        homeQrLabel.setText("QR");
                    }
                } else {
                    homeQrLabel.setIcon(null);
                    homeQrLabel.setText("-");
                }
            }

            if (user == null || user.getUserId() <= 0) {
                return;
            }

            new SwingWorker<HomeLiveData, Void>() {
                @Override
                protected HomeLiveData doInBackground() {
                    HomeLiveData d = new HomeLiveData();
                    d.totalBooks = bookService.getTotalBooksCount();
                    d.roomStatus = roomBookingService.getCurrentRoomStatus();
                    d.myBookings = roomBookingService.getBookingsByUser(user.getUserId());
                    return d;
                }

                @Override
                protected void done() {
                    try {
                        HomeLiveData d = get();
                        if (d.totalBooks > 0 && lblCatalogSummary != null) {
                            lblCatalogSummary.setText(d.totalBooks + " Judul");
                        }
                        if (d.roomStatus != null && lblRoomStatus != null && lblRoomDetail != null) {
                            lblRoomStatus.setText(d.roomStatus.statusText);
                            if (d.roomStatus.occupiedNow) {
                                lblRoomStatus.setForeground(DesignSystem.PRIMARY);
                            } else if ("Tersedia Sekarang".equals(d.roomStatus.statusText)) {
                                lblRoomStatus.setForeground(DesignSystem.SUCCESS);
                            } else {
                                lblRoomStatus.setForeground(DesignSystem.ON_SURFACE);
                            }
                            lblRoomDetail.setText(d.roomStatus.detailText);
                        }
                        if (d.myBookings != null) {
                            int activeCount = 0;
                            com.kelompok1.model.RoomBooking nextBooking = null;
                            String todayStr = java.time.LocalDate.now().toString();
                            for (com.kelompok1.model.RoomBooking b : d.myBookings) {
                                boolean active = "Booked".equalsIgnoreCase(b.getStatus()) || "In Use".equalsIgnoreCase(b.getStatus());
                                if (active && b.getBookingDate() != null && b.getBookingDate().compareTo(todayStr) >= 0) {
                                    activeCount++;
                                    nextBooking = b;
                                }
                            }
                            if (lblBookingSummary != null) {
                                lblBookingSummary.setText(activeCount + " Reservasi Aktif");
                            }
                            if (lblBookingSub != null) {
                                if (nextBooking != null) {
                                    lblBookingSub.setText("Berikutnya: " + nextBooking.getBookingDate()
                                            + " • " + nextBooking.getStartTime() + "-" + nextBooking.getEndTime());
                                } else {
                                    lblBookingSub.setText("Maks. 2 reservasi aktif per anggota");
                                }
                            }
                            renderBookingsList(d.myBookings);
                        }
                    } catch (Exception ignored) {
                    }
                }
            }.execute();
        }

        private static class HomeLiveData {
            int totalBooks;
            com.kelompok1.service.RoomBookingService.RoomStatusSnapshot roomStatus;
            List<com.kelompok1.model.RoomBooking> myBookings;
        }

        private static class ScrollablePanel extends JPanel implements Scrollable {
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

            setLayout(new BorderLayout(0, 16));
            setBackground(UIManager.getColor("Panel.background"));
            setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));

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
