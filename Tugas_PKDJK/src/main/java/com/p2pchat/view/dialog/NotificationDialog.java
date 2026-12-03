package com.p2pchat.view.dialog;

import com.p2pchat.model.NotificationItem;
import com.p2pchat.util.Validator;
import com.p2pchat.view.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * Dialog daftar notifikasi masuk (tema gelap konsisten ZYNC).
 */
public class NotificationDialog extends JDialog {

    public NotificationDialog(JFrame owner, List<NotificationItem> notifs,
                              Consumer<NotificationItem> onOpenNotif) {
        super(owner, "Notifikasi Masuk", true);
        setSize(380, 300);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(UiTheme.DARK_BG);
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        JLabel title = new JLabel("Notifikasi (" + (notifs == null ? 0 : notifs.size()) + ")");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.DARK_TEXT);
        root.add(title, BorderLayout.NORTH);

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(UiTheme.DARK_BG);

        if (notifs == null || notifs.isEmpty()) {
            JLabel empty = new JLabel("Belum ada notifikasi baru.", SwingConstants.CENTER);
            empty.setFont(UiTheme.FONT_BODY);
            empty.setForeground(UiTheme.DARK_MUTED);
            empty.setBorder(new EmptyBorder(40, 10, 40, 10));
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);
            listPanel.add(empty);
        } else {
            for (NotificationItem n : notifs) {
                UiTheme.RoundedPanel card = new UiTheme.RoundedPanel(12, UiTheme.DARK_CARD, UiTheme.DARK_CARD_BORDER);
                card.setLayout(new BorderLayout(8, 0));
                card.setBorder(new EmptyBorder(9, 12, 9, 12));
                card.setAlignmentX(Component.LEFT_ALIGNMENT);

                JLabel text = new JLabel("<html>" + Validator.escapeHtml(n.getText()) + "</html>");
                text.setFont(UiTheme.FONT_SMALL);
                text.setForeground(UiTheme.DARK_TEXT);

                String btnLabel = NotificationItem.KIND_GROUP_MSG.equals(n.getKind()) ? "Buka Grup" : "Buka Chat";
                UiTheme.RoundedButton openBtn = new UiTheme.RoundedButton(btnLabel, 14);
                openBtn.addActionListener(e -> {
                    dispose();
                    onOpenNotif.accept(n);
                });

                card.add(text, BorderLayout.CENTER);
                card.add(openBtn, BorderLayout.EAST);
                listPanel.add(card);
                listPanel.add(Box.createVerticalStrut(8));
            }
        }

        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UiTheme.DARK_BG);
        root.add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        UiTheme.OutlineButton closeBtn = new UiTheme.OutlineButton(
                "Tutup", UiTheme.ACCENT_CYAN, UiTheme.DARK_CARD, new Color(0x38, 0x28, 0x21), UiTheme.DARK_CARD_BORDER, 14
        );
        closeBtn.addActionListener(e -> dispose());
        footer.add(closeBtn);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }
}
