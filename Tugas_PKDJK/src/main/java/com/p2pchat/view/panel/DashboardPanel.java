package com.p2pchat.view.panel;

import com.p2pchat.view.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Tampilan 1 (Dashboard Awal ZYNC):
 * Dirancang ringkas dan proporsional untuk jendela 750x480 piksel.
 */
public class DashboardPanel extends JPanel {

    public DashboardPanel(Runnable onChooseHost, Runnable onChooseJoin,
                          Runnable onOpenSettings, Runnable onToggleTheme) {
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel centerWrap = new JPanel(new GridBagLayout());
        centerWrap.setOpaque(false);

        JPanel hero = new JPanel();
        hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));
        hero.setOpaque(false);

        UiTheme.ChatLogoIcon logo = new UiTheme.ChatLogoIcon();
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("ZYNC");
        title.setFont(new Font("Segoe UI", Font.BOLD, 30));
        title.setForeground(UiTheme.DARK_TEXT);
        title.setBorder(new EmptyBorder(4, 0, 2, 0));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Zero-Server Yielding Network Communication • P2P RTC");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(UiTheme.ACCENT_CYAN);
        subtitle.setBorder(new EmptyBorder(0, 0, 18, 0));
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel cardsRow = new JPanel(new GridLayout(1, 2, 18, 0));
        cardsRow.setOpaque(false);
        cardsRow.setMaximumSize(new Dimension(500, 150));
        cardsRow.setPreferredSize(new Dimension(500, 150));
        cardsRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        cardsRow.add(buildActionCard(
                "HOST",
                "HOST NODE",
                "Buat node & ruang chat baru",
                "Mulai Node",
                UiTheme.ACCENT_GREEN,
                UiTheme.ACCENT_GREEN_DARK,
                onChooseHost
        ));

        cardsRow.add(buildActionCard(
                "PEER",
                "GABUNG PEER",
                "Terhubung langsung ke teman",
                "Gabung Sekarang",
                UiTheme.ACCENT_INDIGO,
                UiTheme.ACCENT_INDIGO_DARK,
                onChooseJoin
        ));

        hero.add(logo);
        hero.add(title);
        hero.add(subtitle);
        hero.add(cardsRow);

        centerWrap.add(hero);
        add(centerWrap, BorderLayout.CENTER);

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        bottomBar.setOpaque(false);

        UiTheme.ThemeToggleButton themeBtn = new UiTheme.ThemeToggleButton(false);
        themeBtn.addActionListener(e -> {
            if (onToggleTheme != null) onToggleTheme.run();
        });

        UiTheme.OutlineButton settingsBtn = new UiTheme.OutlineButton(
                "Pengaturan",
                UiTheme.ACCENT_CYAN,
                UiTheme.DARK_CARD,
                UiTheme.DARK_CARD_HOVER,
                UiTheme.DARK_CARD_BORDER,
                16
        );
        settingsBtn.setBorder(new EmptyBorder(6, 16, 6, 16));
        settingsBtn.addActionListener(e -> onOpenSettings.run());
        bottomBar.add(themeBtn);
        bottomBar.add(settingsBtn);

        add(bottomBar, BorderLayout.SOUTH);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        GradientPaint bg = new GradientPaint(0, 0, UiTheme.DARK_BG_TOP, 0, getHeight(), UiTheme.DARK_BG);
        g2.setPaint(bg);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }

    private JPanel buildActionCard(String tagText, String heading, String desc, String btnText,
                                   Color btnStart, Color btnEnd, Runnable action) {
        UiTheme.RoundedPanel card = new UiTheme.RoundedPanel(16, UiTheme.DARK_CARD, UiTheme.DARK_CARD_BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(14, 16, 16, 16));

        JLabel tag = new JLabel(tagText);
        tag.setOpaque(true);
        tag.setBackground(new Color(btnStart.getRed(), btnStart.getGreen(), btnStart.getBlue(), 45));
        tag.setForeground(UiTheme.ACCENT_CYAN);
        tag.setFont(new Font("Segoe UI", Font.BOLD, 10));
        tag.setBorder(new EmptyBorder(2, 9, 2, 9));
        tag.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel hLbl = new JLabel(heading);
        hLbl.setFont(new Font("Segoe UI", Font.BOLD, 15));
        hLbl.setForeground(UiTheme.DARK_TEXT);
        hLbl.setBorder(new EmptyBorder(8, 0, 2, 0));
        hLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel dLbl = new JLabel(desc);
        dLbl.setFont(UiTheme.FONT_SMALL);
        dLbl.setForeground(UiTheme.DARK_MUTED);
        dLbl.setBorder(new EmptyBorder(0, 0, 12, 0));
        dLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        UiTheme.RoundedButton btn = new UiTheme.RoundedButton(btnText, 18);
        btn.setGradient(btnStart, btnEnd);
        btn.setFont(UiTheme.FONT_BODY_BOLD);
        btn.setMaximumSize(new Dimension(190, 36));
        btn.setPreferredSize(new Dimension(190, 36));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.addActionListener(e -> action.run());

        card.add(tag);
        card.add(hLbl);
        card.add(dLbl);
        card.add(btn);
        return card;
    }
}
