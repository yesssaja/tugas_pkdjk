package com.p2pchat.view.dialog;

import com.p2pchat.config.AppConfig;
import com.p2pchat.view.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.function.BiConsumer;

/**
 * Dialog modal untuk menghubungkan node lokal ke peer baru (tema gelap konsisten ZYNC).
 */
public class ConnectPeerDialog extends JDialog {

    public ConnectPeerDialog(JFrame owner, BiConsumer<String, String> onSubmit) {
        super(owner, "Hubungkan ke Peer Baru", true);
        setSize(370, 265);
        setLocationRelativeTo(owner);
        setResizable(false);

        AppConfig cfg = AppConfig.getInstance();

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(UiTheme.DARK_CARD);
        root.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel title = new JLabel("Tambah Koneksi P2P");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.DARK_TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel hostLbl = new JLabel("Alamat IP / Host Peer:");
        hostLbl.setFont(UiTheme.FONT_SMALL_BOLD);
        hostLbl.setForeground(UiTheme.ACCENT_CYAN);
        hostLbl.setBorder(new EmptyBorder(10, 0, 4, 0));
        hostLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiTheme.DarkTextField hostField = new UiTheme.DarkTextField(cfg.getDefaultPeerHost());
        hostField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        hostField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel portLbl = new JLabel("Port Peer:");
        portLbl.setFont(UiTheme.FONT_SMALL_BOLD);
        portLbl.setForeground(UiTheme.ACCENT_CYAN);
        portLbl.setBorder(new EmptyBorder(8, 0, 4, 0));
        portLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiTheme.DarkTextField portField = new UiTheme.DarkTextField(String.valueOf(cfg.getDefaultPeerPort()));
        portField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        portField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.setBorder(new EmptyBorder(12, 0, 0, 0));
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiTheme.OutlineButton cancelBtn = new UiTheme.OutlineButton(
                "Batal", UiTheme.DARK_MUTED, UiTheme.DARK_FIELD, new Color(0x38, 0x28, 0x21), UiTheme.DARK_CARD_BORDER, 14
        );
        cancelBtn.addActionListener(e -> dispose());

        UiTheme.RoundedButton connectBtn = new UiTheme.RoundedButton("Hubungkan", 14);
        Runnable submit = () -> {
            onSubmit.accept(hostField.getText(), portField.getText());
            dispose();
        };
        connectBtn.addActionListener(e -> submit.run());
        portField.addActionListener(e -> submit.run());

        btnRow.add(cancelBtn);
        btnRow.add(connectBtn);

        root.add(title);
        root.add(hostLbl);
        root.add(hostField);
        root.add(portLbl);
        root.add(portField);
        root.add(btnRow);

        setContentPane(root);
    }
}
