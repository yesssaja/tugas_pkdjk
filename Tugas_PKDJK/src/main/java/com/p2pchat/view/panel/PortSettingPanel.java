package com.p2pchat.view.panel;

import com.p2pchat.config.AppConfig;
import com.p2pchat.util.Session;
import com.p2pchat.view.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.function.Consumer;

/**
 * Tampilan 2 (Konfigurasi Node / Setting Port ZYNC) dengan tombol kembali hanya ikon.
 */
public class PortSettingPanel extends JPanel {

    public interface SetupSubmitListener {
        void onStartHost(String deviceName, String localPort);
        void onJoinPeer(String deviceName, String localPort, String peerHost, String peerPort);
    }

    private final JLabel headingLabel;
    private final JLabel subheadingLabel;

    private final JPanel ipHostRow;
    private final JLabel ipHostKeyLabel;
    private final UiTheme.DarkTextField ipHostField;
    private final UiTheme.OutlineButton copyIpBtn;

    private final JPanel peerPortRow;
    private final UiTheme.DarkTextField peerPortField;

    private final JLabel localPortKeyLabel;
    private final UiTheme.DarkTextField localPortField;

    private final UiTheme.DarkTextField nameField;
    private final UiTheme.RoundedButton submitBtn;
    private final JLabel statusLabel;

    private boolean hostMode = true;

    public PortSettingPanel(Runnable onBack, SetupSubmitListener submitListener, Consumer<String> onIpCopied) {
        setLayout(new BorderLayout());
        setOpaque(false);

        AppConfig cfg = AppConfig.getInstance();

        // Tombol kembali hanya ikon di pojok kiri atas
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 10));
        topBar.setOpaque(false);
        UiTheme.BackIconButton backBtn = new UiTheme.BackIconButton();
        backBtn.addActionListener(e -> onBack.run());
        topBar.add(backBtn);
        add(topBar, BorderLayout.NORTH);

        // Kartu form terpusat
        JPanel centerWrap = new JPanel(new GridBagLayout());
        centerWrap.setOpaque(false);

        UiTheme.RoundedPanel card = new UiTheme.RoundedPanel(18, UiTheme.DARK_CARD, UiTheme.DARK_CARD_BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(22, 32, 22, 32));
        card.setPreferredSize(new Dimension(490, 320));

        headingLabel = new JLabel("Host Node ZYNC");
        headingLabel.setFont(new Font("Segoe UI", Font.BOLD, 21));
        headingLabel.setForeground(UiTheme.DARK_TEXT);
        headingLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        subheadingLabel = new JLabel("Konfigurasi jaringan untuk sesi P2P baru");
        subheadingLabel.setFont(UiTheme.FONT_SMALL);
        subheadingLabel.setForeground(UiTheme.DARK_MUTED);
        subheadingLabel.setBorder(new EmptyBorder(4, 0, 16, 0));
        subheadingLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        ipHostKeyLabel = makeKeyBadge("Alamat IP:");
        ipHostField = new UiTheme.DarkTextField(Session.getPrimaryIp());
        peerPortField = new UiTheme.DarkTextField(String.valueOf(cfg.getDefaultLocalPort()));
        localPortKeyLabel = makeKeyBadge("Port Node:");
        localPortField = new UiTheme.DarkTextField(String.valueOf(cfg.getDefaultLocalPort()));
        nameField = new UiTheme.DarkTextField("");

        copyIpBtn = new UiTheme.OutlineButton(
                "Salin", UiTheme.ACCENT_CYAN, UiTheme.DARK_FIELD, new Color(0x38, 0x28, 0x21), UiTheme.DARK_CARD_BORDER, 8
        );
        copyIpBtn.addActionListener(e -> {
            String ip = Session.getPrimaryIp();
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(ip), null);
            onIpCopied.accept(ip + ":" + localPortField.getText().trim());
        });

        JPanel ipRight = new JPanel(new BorderLayout(6, 0));
        ipRight.setOpaque(false);
        ipRight.add(ipHostField, BorderLayout.CENTER);
        ipRight.add(copyIpBtn, BorderLayout.EAST);
        ipHostRow = makeFormRow(ipHostKeyLabel, ipRight);

        peerPortRow = makeFormRow(makeKeyBadge("Port Peer:"), peerPortField);
        JPanel localPortRow = makeFormRow(localPortKeyLabel, localPortField);
        JPanel nameRow = makeFormRow(makeKeyBadge("Nama Anda:"), nameField);

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(UiTheme.FONT_SMALL);
        statusLabel.setForeground(new Color(0xFC, 0xA5, 0xA5));
        statusLabel.setBorder(new EmptyBorder(4, 0, 4, 0));
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        submitBtn = new UiTheme.RoundedButton("MULAI NODE", 20);
        submitBtn.setGradient(UiTheme.ACCENT_GREEN, UiTheme.ACCENT_GREEN_DARK);
        submitBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        submitBtn.setMaximumSize(new Dimension(220, 40));
        submitBtn.setPreferredSize(new Dimension(220, 40));
        submitBtn.setAlignmentX(Component.CENTER_ALIGNMENT);

        Runnable doSubmit = () -> {
            String name = nameField.getText().trim();
            if (name.isEmpty()) {
                setStatus("Nama Anda tidak boleh kosong.", true);
                nameField.requestFocusInWindow();
                return;
            }
            setStatus(" ", false);
            if (hostMode) {
                submitListener.onStartHost(name, localPortField.getText().trim());
            } else {
                submitListener.onJoinPeer(
                        name,
                        localPortField.getText().trim(),
                        ipHostField.getText().trim(),
                        peerPortField.getText().trim()
                );
            }
        };
        submitBtn.addActionListener(e -> doSubmit.run());
        nameField.addActionListener(e -> doSubmit.run());

        card.add(headingLabel);
        card.add(subheadingLabel);
        card.add(ipHostRow);
        card.add(Box.createVerticalStrut(8));
        card.add(peerPortRow);
        card.add(Box.createVerticalStrut(8));
        card.add(localPortRow);
        card.add(Box.createVerticalStrut(8));
        card.add(nameRow);
        card.add(statusLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(submitBtn);

        centerWrap.add(card);
        add(centerWrap, BorderLayout.CENTER);

        setHostMode(true);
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

    public void setHostMode(boolean isHost) {
        this.hostMode = isHost;
        AppConfig cfg = AppConfig.getInstance();
        setStatus(" ", false);

        if (isHost) {
            headingLabel.setText("Host Node ZYNC");
            subheadingLabel.setText("Konfigurasi jaringan untuk ruangan P2P baru");
            ipHostKeyLabel.setText("Alamat IP:");
            ipHostField.setText(Session.getPrimaryIp());
            ipHostField.setEditable(false);
            copyIpBtn.setVisible(true);

            peerPortRow.setVisible(false);
            localPortKeyLabel.setText("Port Node:");
            localPortField.setText(String.valueOf(cfg.getDefaultLocalPort()));

            submitBtn.setText("MULAI NODE");
            submitBtn.setGradient(UiTheme.ACCENT_GREEN, UiTheme.ACCENT_GREEN_DARK);
        } else {
            headingLabel.setText("Gabung ke Peer");
            subheadingLabel.setText("Masukkan alamat IP dan port Host teman Anda");
            ipHostKeyLabel.setText("IP Host:");
            ipHostField.setText(cfg.getDefaultPeerHost());
            ipHostField.setEditable(true);
            copyIpBtn.setVisible(false);

            peerPortRow.setVisible(true);
            peerPortField.setText(String.valueOf(cfg.getDefaultLocalPort()));
            localPortKeyLabel.setText("Port Lokal:");
            localPortField.setText(String.valueOf(cfg.getDefaultPeerPort()));

            submitBtn.setText("GABUNG SEKARANG");
            submitBtn.setGradient(UiTheme.ACCENT_INDIGO, UiTheme.ACCENT_INDIGO_DARK);
        }
        revalidate();
        repaint();
        nameField.requestFocusInWindow();
    }

    public void setStatus(String text, boolean isError) {
        statusLabel.setForeground(isError ? new Color(0xFC, 0xA5, 0xA5) : UiTheme.ACCENT_CYAN);
        statusLabel.setText(text == null || text.isEmpty() ? " " : text);
    }

    private JLabel makeKeyBadge(String text) {
        JLabel lbl = new JLabel(text, SwingConstants.CENTER);
        lbl.setOpaque(true);
        lbl.setBackground(UiTheme.DARK_FIELD);
        lbl.setForeground(UiTheme.ACCENT_CYAN);
        lbl.setFont(UiTheme.FONT_SMALL_BOLD);
        lbl.setPreferredSize(new Dimension(115, 32));
        lbl.setMinimumSize(new Dimension(115, 32));
        lbl.setBorder(new EmptyBorder(4, 8, 4, 8));
        return lbl;
    }

    private JPanel makeFormRow(JComponent left, JComponent right) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        row.add(left, BorderLayout.WEST);
        row.add(right, BorderLayout.CENTER);
        return row;
    }
}
