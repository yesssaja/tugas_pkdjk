package com.p2pchat.view.dialog;

import com.p2pchat.view.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Dialog modal kustom untuk membuat grup baru ZYNC (tema Warm Dark Espresso & Sunset Orange).
 */
public class CreateGroupDialog extends JDialog {

    public CreateGroupDialog(Window owner, Consumer<String> onCreate) {
        super(owner, "Buat Grup ZYNC", ModalityType.APPLICATION_MODAL);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.DARK_BG);
        root.setBorder(new EmptyBorder(12, 12, 12, 12));

        UiTheme.RoundedPanel card = new UiTheme.RoundedPanel(16, UiTheme.DARK_CARD, UiTheme.DARK_CARD_BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));
        card.setPreferredSize(new Dimension(370, 235));

        JLabel title = new JLabel("Buat Grup Chat Baru");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.DARK_TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel desc = new JLabel("<html>Kode join 6 karakter akan dibuat otomatis dan hanya tampil untuk Anda sebagai <b>Admin</b>.</html>");
        desc.setFont(UiTheme.FONT_SMALL);
        desc.setForeground(UiTheme.DARK_MUTED);
        desc.setBorder(new EmptyBorder(4, 0, 12, 0));
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel fieldLbl = new JLabel("Nama Grup:");
        fieldLbl.setFont(UiTheme.FONT_SMALL_BOLD);
        fieldLbl.setForeground(UiTheme.ACCENT_CYAN);
        fieldLbl.setBorder(new EmptyBorder(0, 0, 4, 0));
        fieldLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiTheme.DarkTextField nameField = new UiTheme.DarkTextField("");
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        nameField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.setBorder(new EmptyBorder(14, 0, 0, 0));
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiTheme.OutlineButton cancelBtn = new UiTheme.OutlineButton(
                "Batal", UiTheme.DARK_MUTED, UiTheme.DARK_FIELD, UiTheme.DARK_CARD_HOVER, UiTheme.DARK_CARD_BORDER, 14
        );
        cancelBtn.addActionListener(e -> dispose());

        UiTheme.RoundedButton createBtn = new UiTheme.RoundedButton("Buat Grup", 14);
        Runnable submit = () -> {
            String name = nameField.getText().trim();
            if (name.isEmpty()) {
                nameField.requestFocusInWindow();
                return;
            }
            dispose();
            onCreate.accept(name);
        };
        createBtn.addActionListener(e -> submit.run());
        nameField.addActionListener(e -> submit.run());

        btnRow.add(cancelBtn);
        btnRow.add(createBtn);

        card.add(title);
        card.add(desc);
        card.add(fieldLbl);
        card.add(nameField);
        card.add(btnRow);

        root.add(card, BorderLayout.CENTER);
        setContentPane(root);
        pack();
        setLocationRelativeTo(owner);
    }
}
