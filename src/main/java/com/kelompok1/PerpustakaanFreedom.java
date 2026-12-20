package com.kelompok1;

import com.formdev.flatlaf.FlatLightLaf;
import com.kelompok1.config.DatabaseHelper;
import com.kelompok1.ui.LoginView;
import com.kelompok1.util.DataPopulator;
import com.kelompok1.util.DesignSystem;

import javax.swing.*;

public class PerpustakaanFreedom {

    public static void main(String[] args) {
        // 1. Apply FlatLaf look-and-feel and design tokens first so dialogs are styled
        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
        } catch (Exception ex) {
            System.err.println("Failed to initialize FlatLaf: " + ex.getMessage());
        }
        DesignSystem.applyTheme();

        // 2. Connect & initialize database with graceful retry dialog if MySQL/XAMPP isn't started yet
        SwingUtilities.invokeLater(() -> {
            if (ensureDatabaseReady()) {
                new LoginView().setVisible(true);
            } else {
                System.exit(0);
            }
        });
    }

    private static boolean ensureDatabaseReady() {
        while (true) {
            try {
                DatabaseHelper.initializeDatabase();
                if (!DatabaseHelper.isSQLite()) {
                    try {
                        DataPopulator.ensureStartupSyntheticData();
                    } catch (Exception seedEx) {
                        System.err.println("Warning: synthetic startup seeding failed: " + seedEx.getMessage());
                    }
                }
                return true;
            } catch (Exception ex) {
                ex.printStackTrace();
                DatabaseHelper.resetDataSource();

                String message = DatabaseHelper.isSQLite()
                        ? "Gagal membuka database SQLite. Pastikan lokasi berikut dapat ditulis:\n"
                        + DatabaseHelper.getConnectionSummary() + "\n\nDetail: " + ex.getMessage()
                        : "Gagal terhubung ke database MySQL/MariaDB.\n\n"
                        + "Pastikan layanan MySQL aktif (misalnya melalui XAMPP Control Panel atau ./start-db.sh)\n"
                        + "dan database 'perpustakaan' sudah dibuat.\n\n"
                        + "Target: " + DatabaseHelper.getConnectionSummary() + "\n"
                        + "Detail: " + ex.getMessage();

                Object[] options = {"Coba Lagi", "Keluar"};
                int choice = JOptionPane.showOptionDialog(
                        null,
                        message,
                        "Koneksi Database Gagal — " + DesignSystem.APP_TITLE,
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.ERROR_MESSAGE,
                        null,
                        options,
                        options[0]
                );

                if (choice != JOptionPane.YES_OPTION) {
                    return false;
                }
            }
        }
    }
}
