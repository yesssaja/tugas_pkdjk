package p2p;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;

/**
 * Aplikasi Desktop GUI (Java Swing) True Peer-to-Peer (P2P) Chat.
 * Komunikasi langsung antar peer melalui TCP Socket + End-to-End Encryption (Diffie-Hellman + SHA-256).
 */
public class P2PChatApp extends JFrame implements P2PNode.P2PListener {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH.mm");

    private final P2PNode node;

    // Header status
    private JLabel statusDotLabel;
    private JLabel statusTextLabel;
    private UiTheme.RoundedPanel statusBadgePanel;

    // Node & Peer connect controls
    private UiTheme.RoundedTextField deviceNameField;
    private UiTheme.RoundedTextField localPortField;
    private UiTheme.RoundedButton toggleNodeBtn;
    private UiTheme.RoundedTextField peerHostField;
    private UiTheme.RoundedTextField peerPortField;
    private UiTheme.RoundedButton connectPeerBtn;

    // Peers bar & Chat
    private JPanel peerListPanel;
    private JPanel chatMessagesPanel;
    private JScrollPane chatScrollPane;
    private UiTheme.RoundedTextField msgInputField;
    private UiTheme.RoundedButton sendBtn;

    public P2PChatApp() {
        super("Java True P2P Chat (E2EE)");
        this.node = new P2PNode(this);

        setSize(500, 780);
        setMinimumSize(new Dimension(440, 620));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                node.stop();
            }
        });

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BG_CHAT);

        JPanel topStack = new JPanel();
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));
        topStack.setOpaque(false);
        topStack.add(buildHeader());
        topStack.add(buildControlPanel());
        topStack.add(buildPeersBar());

        root.add(topStack, BorderLayout.NORTH);
        root.add(buildChatArea(), BorderLayout.CENTER);
        root.add(buildInputBar(), BorderLayout.SOUTH);

        setContentPane(root);
        addSystemMsg("Masukkan nama & port lokal, lalu klik 'Start Node' untuk memulai jalur P2P.", false);
        updateStatus();
    }

    private JPanel buildHeader() {
        UiTheme.GradientHeaderPanel header = new UiTheme.GradientHeaderPanel(new BorderLayout(10, 0));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(new UiTheme.AvatarBadge("9", 40));

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("JAVA P2P CHAT");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.WHITE);
        JLabel sub = new JLabel("Encrypted Direct Peer-to-Peer");
        sub.setFont(UiTheme.FONT_SUBTITLE);
        sub.setForeground(UiTheme.BUBBLE_START);
        info.add(title);
        info.add(sub);
        left.add(info);

        statusBadgePanel = new UiTheme.RoundedPanel(20, new Color(255, 255, 255, 38), new Color(255, 255, 255, 70));
        statusBadgePanel.setLayout(new FlowLayout(FlowLayout.CENTER, 6, 4));
        statusDotLabel = new JLabel("●");
        statusDotLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        statusDotLabel.setForeground(new Color(0xFD, 0xBA, 0x74));
        statusTextLabel = new JLabel("Offline");
        statusTextLabel.setFont(UiTheme.FONT_SMALL_BOLD);
        statusTextLabel.setForeground(UiTheme.BUBBLE_START);
        statusBadgePanel.add(statusDotLabel);
        statusBadgePanel.add(statusTextLabel);

        JPanel rightWrap = new JPanel(new GridBagLayout());
        rightWrap.setOpaque(false);
        rightWrap.add(statusBadgePanel);

        header.add(left, BorderLayout.WEST);
        header.add(rightWrap, BorderLayout.EAST);
        return header;
    }

    private JPanel buildControlPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(UiTheme.BG_SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER_WARM),
                new EmptyBorder(10, 12, 10, 12)
        ));

        // Row 1: Node lokal (Nama + Port + Start/Stop)
        JPanel row1 = new JPanel(new BorderLayout(6, 0));
        row1.setOpaque(false);

        deviceNameField = new UiTheme.RoundedTextField("Nama perangkat (misal: Laptop-1)", 18);
        localPortField = new UiTheme.RoundedTextField("Port", 18);
        localPortField.setText("5000");
        localPortField.setPreferredSize(new Dimension(74, 36));
        localPortField.setToolTipText("Port lokal node ini");

        toggleNodeBtn = new UiTheme.RoundedButton("Start Node", 18);
        toggleNodeBtn.setPreferredSize(new Dimension(106, 36));
        toggleNodeBtn.addActionListener(e -> toggleNode());

        JPanel row1Right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        row1Right.setOpaque(false);
        row1Right.add(localPortField);
        row1Right.add(toggleNodeBtn);

        row1.add(deviceNameField, BorderLayout.CENTER);
        row1.add(row1Right, BorderLayout.EAST);

        // Row 2: Info IP lokal + Salin IP
        List<String> ips = P2PNode.getLocalIPv4Addresses();
        String primaryIp = ips.get(0);
        JPanel row2 = new JPanel(new BorderLayout(6, 0));
        row2.setOpaque(false);
        row2.setBorder(new EmptyBorder(6, 2, 6, 0));

        JLabel ipInfoLbl = new JLabel("IP Perangkat Ini: " + String.join(", ", ips));
        ipInfoLbl.setFont(UiTheme.FONT_SMALL);
        ipInfoLbl.setForeground(UiTheme.TEXT_MUTED);

        UiTheme.OutlineButton copyIpBtn = new UiTheme.OutlineButton(
                "Salin IP", UiTheme.ORANGE_DARK, UiTheme.WHITE, UiTheme.BUBBLE_START, UiTheme.ORANGE_SOFT, 14
        );
        copyIpBtn.addActionListener(e -> {
            String addr = primaryIp + ":" + localPortField.getText().trim();
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(primaryIp), null);
            addSystemMsg("IP lokal disalin: " + primaryIp + " (Alamat lengkap: " + addr + ")", false);
        });
        row2.add(ipInfoLbl, BorderLayout.CENTER);
        row2.add(copyIpBtn, BorderLayout.EAST);

        // Row 3: Hubungkan langsung ke Peer lain (IP + Port + Hubungkan)
        JPanel row3 = new JPanel(new BorderLayout(6, 0));
        row3.setOpaque(false);

        peerHostField = new UiTheme.RoundedTextField("IP Peer tujuan (misal: localhost / 100.x.x.x)", 18);
        peerHostField.setText("localhost");
        peerHostField.setEnabled(false);

        peerPortField = new UiTheme.RoundedTextField("Port", 18);
        peerPortField.setText("5001");
        peerPortField.setPreferredSize(new Dimension(74, 36));
        peerPortField.setEnabled(false);

        connectPeerBtn = new UiTheme.RoundedButton("Hubungkan", 18);
        connectPeerBtn.setPreferredSize(new Dimension(106, 36));
        connectPeerBtn.setEnabled(false);
        connectPeerBtn.addActionListener(e -> connectPeer());
        peerHostField.addActionListener(e -> connectPeer());
        peerPortField.addActionListener(e -> connectPeer());

        JPanel row3Right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        row3Right.setOpaque(false);
        row3Right.add(peerPortField);
        row3Right.add(connectPeerBtn);

        row3.add(peerHostField, BorderLayout.CENTER);
        row3.add(row3Right, BorderLayout.EAST);

        panel.add(row1);
        panel.add(row2);
        panel.add(row3);
        return panel;
    }

    private JPanel buildPeersBar() {
        peerListPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        peerListPanel.setBackground(UiTheme.WHITE);
        peerListPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BUBBLE_START));
        JLabel empty = new JLabel("Perangkat terhubung: -");
        empty.setFont(UiTheme.FONT_SMALL);
        empty.setForeground(UiTheme.TEXT_MUTED);
        peerListPanel.add(empty);
        return peerListPanel;
    }

    private JScrollPane buildChatArea() {
        chatMessagesPanel = new JPanel();
        chatMessagesPanel.setLayout(new BoxLayout(chatMessagesPanel, BoxLayout.Y_AXIS));
        chatMessagesPanel.setBackground(UiTheme.BG_CHAT);
        chatMessagesPanel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(UiTheme.BG_CHAT);
        wrap.add(chatMessagesPanel, BorderLayout.NORTH);

        chatScrollPane = new JScrollPane(wrap);
        chatScrollPane.setBorder(null);
        chatScrollPane.getVerticalScrollBar().setUnitIncrement(18);
        return chatScrollPane;
    }

    private JPanel buildInputBar() {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setBackground(UiTheme.BG_CHAT);
        bar.setBorder(new EmptyBorder(10, 12, 12, 12));

        msgInputField = new UiTheme.RoundedTextField("Menunggu jalur P2P...", 22);
        msgInputField.setEnabled(false);
        msgInputField.addActionListener(e -> sendMsg());

        sendBtn = new UiTheme.RoundedButton("Kirim", 22);
        sendBtn.setFont(UiTheme.FONT_BODY_BOLD);
        sendBtn.setPreferredSize(new Dimension(84, 42));
        sendBtn.setEnabled(false);
        sendBtn.addActionListener(e -> sendMsg());

        bar.add(msgInputField, BorderLayout.CENTER);
        bar.add(sendBtn, BorderLayout.EAST);
        return bar;
    }

    // ==================== AKSI PENGGUNA ====================

    private void toggleNode() {
        if (node.isRunning()) {
            node.stop();
            return;
        }
        String rawName = deviceNameField.getText().trim();
        if (rawName.isEmpty()) {
            rawName = "Peer-" + (new Random().nextInt(90) + 10);
            deviceNameField.setText(rawName);
        }
        int port = parsePort(localPortField.getText().trim(), -1);
        if (port < 1024 || port > 65535) {
            addSystemMsg("Port lokal harus berupa angka antara 1024 - 65535.", true);
            return;
        }
        try {
            node.start(rawName, port);
        } catch (IOException ex) {
            addSystemMsg("Port " + port + " sudah dipakai! Coba gunakan port lain (misal: " + (port + 1) + ").", true);
        }
    }

    private void connectPeer() {
        if (!node.isRunning()) return;
        String host = peerHostField.getText().trim();
        int port = parsePort(peerPortField.getText().trim(), -1);
        if (host.isEmpty() || port < 1 || port > 65535) {
            addSystemMsg("Masukkan IP dan Port peer yang valid.", true);
            return;
        }
        if (("localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host)) && port == node.getListenPort()) {
            addSystemMsg("Tidak dapat terhubung ke port milik sendiri (" + port + ").", true);
            return;
        }
        addSystemMsg("Menghubungkan jalur P2P langsung ke " + host + ":" + port + "...", false);
        node.connectToPeer(host, port);
    }

    private void sendMsg() {
        String text = msgInputField.getText().trim();
        if (text.isEmpty() || !node.isRunning()) return;
        int sent = node.sendChat(text);
        if (sent > 0) {
            addChatMsg(node.getNodeName() + " (Anda)", "P2P Direct", text, true, true);
            msgInputField.setText("");
        } else {
            addSystemMsg("Belum ada peer yang terhubung untuk menerima pesan.", true);
        }
    }

    // ==================== LISTENER P2P ====================

    @Override
    public void onNodeStarted(int port) {
        SwingUtilities.invokeLater(() -> {
            deviceNameField.setEnabled(false);
            localPortField.setEnabled(false);
            toggleNodeBtn.setText("Stop Node");
            toggleNodeBtn.setGradient(new Color(0xDC, 0x26, 0x26), new Color(0x99, 0x1B, 0x1B));

            peerHostField.setEnabled(true);
            peerPortField.setEnabled(true);
            connectPeerBtn.setEnabled(true);
            if (port == 5001) peerPortField.setText("5000");
            updateStatus();
        });
    }

    @Override
    public void onNodeStopped() {
        SwingUtilities.invokeLater(() -> {
            deviceNameField.setEnabled(true);
            localPortField.setEnabled(true);
            toggleNodeBtn.setText("Start Node");
            toggleNodeBtn.setGradient(UiTheme.ORANGE_BRIGHT, UiTheme.ORANGE_DARK);

            peerHostField.setEnabled(false);
            peerPortField.setEnabled(false);
            connectPeerBtn.setEnabled(false);
            updateStatus();
        });
    }

    @Override
    public void onSystemMessage(String text, boolean isError) {
        SwingUtilities.invokeLater(() -> addSystemMsg(text, isError));
    }

    @Override
    public void onPeersUpdated(List<P2PNode.PeerInfo> peers) {
        SwingUtilities.invokeLater(() -> {
            renderPeers(peers);
            updateStatus();
        });
    }

    @Override
    public void onChatReceived(P2PNode.PeerInfo peer, String senderName, String text, boolean encrypted) {
        SwingUtilities.invokeLater(() -> {
            UiTheme.playBeep();
            addChatMsg(senderName, peer.ip, text, false, encrypted);
        });
    }

    // ==================== RENDERING UI ====================

    private void updateStatus() {
        int active = node.getReadyPeerCount();
        if (node.isRunning() && active > 0) {
            statusTextLabel.setText("P2P Direct (" + active + ")");
            statusTextLabel.setForeground(UiTheme.WHITE);
            statusDotLabel.setForeground(UiTheme.ONLINE_GREEN);
            statusBadgePanel.setBgColor(new Color(255, 255, 255, 58));

            msgInputField.setEnabled(true);
            sendBtn.setEnabled(true);
        } else if (node.isRunning()) {
            statusTextLabel.setText("Listening :" + node.getListenPort());
            statusTextLabel.setForeground(new Color(0xFE, 0xF3, 0xC7));
            statusDotLabel.setForeground(UiTheme.WARN_AMBER);
            statusBadgePanel.setBgColor(new Color(254, 243, 199, 55));

            msgInputField.setEnabled(false);
            sendBtn.setEnabled(false);
        } else {
            statusTextLabel.setText("Offline");
            statusTextLabel.setForeground(UiTheme.BUBBLE_START);
            statusDotLabel.setForeground(new Color(0xFD, 0xBA, 0x74));
            statusBadgePanel.setBgColor(new Color(255, 255, 255, 38));

            msgInputField.setEnabled(false);
            sendBtn.setEnabled(false);
        }
    }

    private void renderPeers(List<P2PNode.PeerInfo> peers) {
        peerListPanel.removeAll();
        JLabel lbl = new JLabel("Online (" + peers.size() + "):");
        lbl.setFont(UiTheme.FONT_SMALL_BOLD);
        lbl.setForeground(UiTheme.TEXT_MUTED);
        peerListPanel.add(lbl);

        if (peers.isEmpty()) {
            JLabel empty = new JLabel("-");
            empty.setFont(UiTheme.FONT_SMALL);
            empty.setForeground(UiTheme.TEXT_MUTED);
            peerListPanel.add(empty);
        } else {
            for (P2PNode.PeerInfo p : peers) {
                UiTheme.RoundedPanel chip = new UiTheme.RoundedPanel(14, UiTheme.BG_ITEM, UiTheme.BORDER_WARM);
                chip.setLayout(new FlowLayout(FlowLayout.LEFT, 5, 2));
                chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                chip.setToolTipText("Klik untuk memutus koneksi dengan " + p.name);

                JLabel dot = new JLabel("●");
                dot.setFont(new Font("Segoe UI", Font.PLAIN, 9));
                dot.setForeground(UiTheme.ONLINE_GREEN);
                JLabel text = new JLabel(p.name + " (" + p.ip + ":" + p.listenPort + ")");
                text.setFont(UiTheme.FONT_SMALL_BOLD);
                text.setForeground(UiTheme.ORANGE_DEEP);

                chip.add(dot);
                chip.add(text);
                chip.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        int ok = JOptionPane.showConfirmDialog(
                                P2PChatApp.this,
                                "Putuskan koneksi P2P dengan " + p.name + "?",
                                "Putus Peer",
                                JOptionPane.YES_NO_OPTION
                        );
                        if (ok == JOptionPane.YES_OPTION) {
                            node.disconnectPeer(p.id);
                        }
                    }
                });
                peerListPanel.add(chip);
            }
        }
        peerListPanel.revalidate();
        peerListPanel.repaint();
    }

    private void addSystemMsg(String text, boolean isError) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 4));
        row.setOpaque(false);
        UiTheme.RoundedPanel pill = new UiTheme.RoundedPanel(
                16,
                isError ? UiTheme.ERROR_BG : new Color(255, 255, 255, 230),
                isError ? new Color(0xFC, 0xA5, 0xA5) : UiTheme.BORDER_WARM
        );
        pill.setBorder(new EmptyBorder(5, 14, 5, 14));
        JLabel lbl = new JLabel("<html><center>" + escapeHtml(text) + "</center></html>");
        lbl.setFont(UiTheme.FONT_SMALL);
        lbl.setForeground(isError ? UiTheme.ERROR_FG : UiTheme.TEXT_MUTED);
        pill.add(lbl);
        row.add(pill);

        chatMessagesPanel.add(row);
        chatMessagesPanel.add(Box.createVerticalStrut(4));
        scrollToBottom();
    }

    private void addChatMsg(String sender, String ip, String text, boolean isSelf, boolean isEncrypted) {
        JPanel row = new JPanel(new FlowLayout(isSelf ? FlowLayout.RIGHT : FlowLayout.LEFT, 4, 2));
        row.setOpaque(false);
        String time = LocalTime.now().format(TIME_FMT);
        row.add(new UiTheme.ChatBubblePanel(sender, ip, text, time, isSelf, isEncrypted));

        chatMessagesPanel.add(row);
        chatMessagesPanel.add(Box.createVerticalStrut(6));
        scrollToBottom();
    }

    private void scrollToBottom() {
        chatMessagesPanel.revalidate();
        chatMessagesPanel.repaint();
        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = chatScrollPane.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    private static int parsePort(String s, int def) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }

    private static String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            P2PChatApp app = new P2PChatApp();
            app.setVisible(true);
        });
    }
}
