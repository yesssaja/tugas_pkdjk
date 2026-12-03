package com.p2pchat.view.dialog;

import com.p2pchat.model.GroupRoom;
import com.p2pchat.view.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Dialog modal gabung grup dengan kode admin (tema gelap konsisten ZYNC).
 */
public class JoinGroupDialog extends JDialog {

    public JoinGroupDialog(JFrame owner, GroupRoom group,
                           Consumer<String> onSubmitCode,
                           Runnable onRequestCodeFromAdmin) {
        super(owner, "Gabung Grup", true);
        setSize(390, 285);
        setLocationRelativeTo(owner);
        setResizable(false);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(UiTheme.DARK_CARD);
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel title = new JLabel("Gabung: " + group.getName());
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.DARK_TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel desc = new JLabel("<html>Kode hanya diketahui admin (<b>" + group.getAdminName()
                + "</b>). Masukkan kode atau minta lewat chat pribadi.</html>");
        desc.setFont(UiTheme.FONT_SMALL);
        desc.setForeground(UiTheme.DARK_MUTED);
        desc.setBorder(new EmptyBorder(6, 0, 10, 0));
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiTheme.DarkTextField codeField = new UiTheme.DarkTextField("");
        codeField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        codeField.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiTheme.OutlineButton reqBtn = new UiTheme.OutlineButton(
                "Minta Kode ke Admin (Chat Pribadi)",
                UiTheme.ACCENT_CYAN, UiTheme.DARK_FIELD, new Color(0x38, 0x28, 0x21), UiTheme.DARK_CARD_BORDER, 14
        );
        reqBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        reqBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        reqBtn.addActionListener(e -> {
            dispose();
            onRequestCodeFromAdmin.run();
        });

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnRow.setBorder(new EmptyBorder(10, 0, 0, 0));

        UiTheme.OutlineButton cancelBtn = new UiTheme.OutlineButton(
                "Batal", UiTheme.DARK_MUTED, UiTheme.DARK_FIELD, new Color(0x38, 0x28, 0x21), UiTheme.DARK_CARD_BORDER, 14
        );
        cancelBtn.addActionListener(e -> dispose());

        UiTheme.RoundedButton submitBtn = new UiTheme.RoundedButton("Gabung", 14);
        Runnable submit = () -> {
            String code = codeField.getText().trim().toUpperCase();
            if (code.isEmpty()) return;
            dispose();
            onSubmitCode.accept(code);
        };
        submitBtn.addActionListener(e -> submit.run());
        codeField.addActionListener(e -> submit.run());

        btnRow.add(cancelBtn);
        btnRow.add(submitBtn);

        card.add(title);
        card.add(desc);
        card.add(codeField);
        card.add(Box.createVerticalStrut(10));
        card.add(reqBtn);
        card.add(btnRow);

        setContentPane(card);
    }
}
