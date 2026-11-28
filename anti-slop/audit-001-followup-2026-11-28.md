# Anti-Slop Follow-up Report (`audit-001`)

- **Date:** 2026-11-28
- **Approved Findings:** 1, 2, 3, 4, 5, 6, 7, 8 (All)

## Fixes Applied

1. **[HIGH | R-02]** Replaced em dashes (`—`) with `-` in user-facing strings in `AdminDashboard.java`, `MemberDashboard.java`, `QrCodeHelper.java`, and `MemberAutocompleteHelper.java`.
2. **[HIGH | R-32]** Bound `KeyEvent.VK_ESCAPE` to `dispose()` on the modal `JDialog` root panes in `QrCodeHelper.java` and `ReportsPanel.java`.
3. **[HIGH | R-37]** Created `DESIGN.md` at the repository root with explicit brand identity, color palette, typography rationale, radius scale, and dials (`ENERGY 1 / RHYTHM 1 / MOTION 1`).
4. **[MEDIUM | R-04]** Removed literal emoji/Unicode symbol prefixes (`✉`, `📞`, `🏠`, `✔`, `⚠`, `❌`, `✓`, `✕`) from `TransactionsPanel.java`, `LoginView.java`, `DiscussionRoomPanel.java`, and `VisitsPanel.java`, updating `TransactionsPanel` validation checks to match `"AKTIF"` and `"TERSEDIA"`.
5. **[MEDIUM | R-01]** Replaced `GradientPaint` overlays in `LoginView.java` with flat semi-transparent scrims (`new Color(0, 0, 0, 120)` and `new Color(18, 4, 6, 175)`).
6. **[LOW | R-34 / R-21]** Removed unused dark-mode scaffolding (`isDarkMode`, `toggleTheme`, `applyTheme(Window)`, `getToggleLabel`) and unused `FlatDarkLaf`/`FlatLightLaf` imports from `DesignSystem.java`.
7. **[LOW | R-11]** Normalized ad-hoc `arc: 9` / `arc: 10` styles in `LoginView.java` to `arc: 8` (`DesignSystem.RADIUS_DEFAULT`).
8. **[LOW | R-31 / R-06]** Documented the geometric/humanist sans typeface rationale (`Plus Jakarta Sans` and `Inter`) in `DESIGN.md`.
