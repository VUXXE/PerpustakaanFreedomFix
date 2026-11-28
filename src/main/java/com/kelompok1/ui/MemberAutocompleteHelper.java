package com.kelompok1.ui;

import com.kelompok1.model.User;
import com.kelompok1.service.UserService;
import com.kelompok1.service.VisitService;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Reusable debounced member lookup and autocomplete helper for visitor check-in inputs.
 * Supports barcode scanner Enter-to-submit, exact code/ID/username resolution,
 * and partial name/code dropdown suggestions.
 */
public final class MemberAutocompleteHelper {

    public static final class Controller {
        private final JTextField txtMemberInput;
        private final JLabel lblMemberPreview;
        private boolean suppressSuggest = false;

        private Controller(JTextField txtMemberInput, JLabel lblMemberPreview) {
            this.txtMemberInput = txtMemberInput;
            this.lblMemberPreview = lblMemberPreview;
        }

        public void clearInput(String previewText) {
            suppressSuggest = true;
            txtMemberInput.setText("");
            suppressSuggest = false;
            if (lblMemberPreview != null && previewText != null) {
                lblMemberPreview.setText(previewText);
            }
        }

        public void setTextSilently(String text) {
            suppressSuggest = true;
            txtMemberInput.setText(text);
            suppressSuggest = false;
        }
    }

    private MemberAutocompleteHelper() {}

    public static Controller attach(
            JTextField txtMemberInput,
            JComboBox<String> comboCategory,
            JLabel lblMemberPreview,
            VisitService visitService,
            UserService userService,
            Runnable onSubmit
    ) {
        Controller controller = new Controller(txtMemberInput, lblMemberPreview);
        Timer debounceTimer = new Timer(150, null);
        debounceTimer.setRepeats(false);

        JPopupMenu suggestPopup = new JPopupMenu();
        JList<User> memberList = new JList<>();
        memberList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        memberList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof User u) {
                    lbl.setText(u.getFullName() + " (" + u.getMemberCode() + ") - " + u.getVisitorCategory());
                }
                lbl.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                return lbl;
            }
        });

        JScrollPane scroll = new JScrollPane(memberList) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(Math.max(280, txtMemberInput.getWidth()), Math.min(180, memberList.getPreferredSize().height + 4));
            }
        };
        scroll.setBorder(null);
        suggestPopup.add(scroll);

        Runnable applySelection = () -> {
            User selected = memberList.getSelectedValue();
            if (selected != null) {
                controller.suppressSuggest = true;
                txtMemberInput.setText(selected.getMemberCode());
                controller.suppressSuggest = false;
                if (comboCategory != null && selected.getVisitorCategory() != null) {
                    comboCategory.setSelectedItem(selected.getVisitorCategory());
                }
                if (lblMemberPreview != null) {
                    lblMemberPreview.setText("Anggota terdeteksi: " + selected.getFullName() + " (" + selected.getMemberCode() + ") • Status: " + selected.getStatus());
                }
                suggestPopup.setVisible(false);
            }
        };

        memberList.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                applySelection.run();
            }
        });

        memberList.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    applySelection.run();
                    if (onSubmit != null) onSubmit.run();
                } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    suggestPopup.setVisible(false);
                    txtMemberInput.requestFocusInWindow();
                }
            }
        });

        txtMemberInput.addActionListener(e -> {
            suggestPopup.setVisible(false);
            if (onSubmit != null) onSubmit.run();
        });

        txtMemberInput.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DOWN && suggestPopup.isVisible()) {
                    memberList.requestFocusInWindow();
                    if (memberList.getSelectedIndex() == -1 && memberList.getModel().getSize() > 0) {
                        memberList.setSelectedIndex(0);
                    }
                }
            }
        });

        txtMemberInput.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { onTextChanged(); }
            @Override public void removeUpdate(DocumentEvent e) { onTextChanged(); }
            @Override public void changedUpdate(DocumentEvent e) { onTextChanged(); }

            private void onTextChanged() {
                if (controller.suppressSuggest) return;
                String text = txtMemberInput.getText().trim();
                debounceTimer.stop();
                for (var al : debounceTimer.getActionListeners()) {
                    debounceTimer.removeActionListener(al);
                }
                if (text.isEmpty()) {
                    suggestPopup.setVisible(false);
                    if (lblMemberPreview != null) {
                        lblMemberPreview.setText("Siap menerima scan kartu anggota.");
                    }
                    return;
                }
                debounceTimer.addActionListener(ev -> {
                    SwingWorker<List<User>, Void> w = new SwingWorker<>() {
                        User exact;
                        @Override
                        protected List<User> doInBackground() {
                            exact = visitService.resolveMember(text);
                            return userService.searchUsers(text, 1, 8);
                        }
                        @Override
                        protected void done() {
                            try {
                                if (exact != null) {
                                    if (comboCategory != null && exact.getVisitorCategory() != null) {
                                        comboCategory.setSelectedItem(exact.getVisitorCategory());
                                    }
                                    if (lblMemberPreview != null) {
                                        lblMemberPreview.setText("Anggota terdeteksi: " + exact.getFullName() + " (" + exact.getMemberCode() + ") • Kategori: " + exact.getVisitorCategory());
                                    }
                                } else if (lblMemberPreview != null) {
                                    lblMemberPreview.setText("Mencari anggota \"" + text + "\"...");
                                }
                                List<User> matches = get();
                                if (matches.isEmpty() || exact != null) {
                                    suggestPopup.setVisible(false);
                                } else {
                                    DefaultListModel<User> model = new DefaultListModel<>();
                                    matches.forEach(model::addElement);
                                    memberList.setModel(model);
                                    suggestPopup.show(txtMemberInput, 0, txtMemberInput.getHeight());
                                    txtMemberInput.requestFocusInWindow();
                                }
                            } catch (Exception ignored) {}
                        }
                    };
                    w.execute();
                });
                debounceTimer.start();
            }
        });

        return controller;
    }
}
