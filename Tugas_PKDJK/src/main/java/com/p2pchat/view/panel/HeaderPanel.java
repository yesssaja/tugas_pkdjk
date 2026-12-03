package com.p2pchat.view.panel;

import com.p2pchat.view.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Header aplikasi ZYNC (Zero-Server Yielding Network Communication)
 * dengan logo lonceng notifikasi dan indikator status koneksi P2P.
 */
public class HeaderPanel extends UiTheme.GradientHeaderPanel {

    private final JLabel subtitleLabel;
    private final UiTheme.NotificationBellButton bellBtn;
    private final UiTheme.RoundedPanel statusBadge;
    private final JLabel statusDot;
    private final JLabel statusText;

    public HeaderPanel(Runnable onBellClicked, Runnable onToggleTheme) {
        super(new BorderLayout(10, 0));
        setBorder(new EmptyBorder(9, 14, 9, 14));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(new UiTheme.AvatarBadge("Z", 36));

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("ZYNC");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(UiTheme.WHITE);
        subtitleLabel = new JLabel("Zero-Server Yielding Network Communication");
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        subtitleLabel.setForeground(UiTheme.BUBBLE_START);
        info.add(title);
        info.add(subtitleLabel);
        left.add(info);

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightPanel.setOpaque(false);

        UiTheme.ThemeToggleButton themeBtn = new UiTheme.ThemeToggleButton(true);
        themeBtn.addActionListener(e -> {
            if (onToggleTheme != null) onToggleTheme.run();
        });

        bellBtn = new UiTheme.NotificationBellButton();
        bellBtn.addActionListener(e -> {
            if (onBellClicked != null) onBellClicked.run();
        });

        statusBadge = new UiTheme.RoundedPanel(18, new Color(255, 255, 255, 38), new Color(255, 255, 255, 70));
        statusBadge.setLayout(new FlowLayout(FlowLayout.CENTER, 6, 4));
        statusDot = new JLabel("●");
        statusDot.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        statusText = new JLabel("Offline");
        statusText.setFont(UiTheme.FONT_SMALL_BOLD);
        statusBadge.add(statusDot);
        statusBadge.add(statusText);

        rightPanel.add(themeBtn);
        rightPanel.add(bellBtn);
        rightPanel.add(statusBadge);

        add(left, BorderLayout.WEST);
        add(rightPanel, BorderLayout.EAST);

        setOffline();
    }

    public void setSubtitle(String text) {
        subtitleLabel.setText(text);
    }

    public void setNotificationCount(int count) {
        bellBtn.setNotifCount(count);
    }

    public void setOffline() {
        statusText.setText("Offline");
        statusText.setForeground(UiTheme.BUBBLE_START);
        statusDot.setForeground(new Color(0xFD, 0xBA, 0x74));
        statusBadge.setBgColor(new Color(255, 255, 255, 38));
    }

    public void setListening(int port) {
        statusText.setText("Listening :" + port);
        statusText.setForeground(new Color(0xFE, 0xF3, 0xC7));
        statusDot.setForeground(UiTheme.WARN_AMBER);
        statusBadge.setBgColor(new Color(254, 243, 199, 55));
    }

    public void setConnected(int peerCount) {
        statusText.setText("P2P Direct (" + peerCount + ")");
        statusText.setForeground(UiTheme.WHITE);
        statusDot.setForeground(UiTheme.ONLINE_GREEN);
        statusBadge.setBgColor(new Color(255, 255, 255, 58));
    }
}
