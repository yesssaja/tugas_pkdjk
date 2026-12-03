package com.p2pchat.view;

import com.p2pchat.config.AppConfig;
import com.p2pchat.model.GroupRoom;
import com.p2pchat.model.Message;
import com.p2pchat.model.NotificationItem;
import com.p2pchat.model.Peer;
import com.p2pchat.network.P2PListener;
import com.p2pchat.service.ChatService;
import com.p2pchat.util.Session;
import com.p2pchat.view.dialog.CallDialog;
import com.p2pchat.view.dialog.ConnectPeerDialog;
import com.p2pchat.view.dialog.JoinGroupDialog;
import com.p2pchat.view.dialog.NotificationDialog;
import com.p2pchat.view.panel.ChatListPanel;
import com.p2pchat.view.panel.ChatRoomPanel;
import com.p2pchat.view.panel.DashboardPanel;
import com.p2pchat.view.panel.HeaderPanel;
import com.p2pchat.view.panel.PeerTablePanel;
import com.p2pchat.view.panel.PortSettingPanel;
import com.p2pchat.view.theme.UiTheme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Frame utama aplikasi ZYNC (Zero-Server Yielding Network Communication).
 * Ukuran 750x480 piksel dengan dukungan Soft Pink Dark Mode & Light Mode.
 */
public class MainFrame extends JFrame implements P2PListener {

    private static final String CARD_DASHBOARD = "DASHBOARD";
    private static final String CARD_PORT_SETTING = "PORT_SETTING";
    private static final String CARD_CHAT_LIST = "CHAT_LIST";
    private static final String CARD_CHAT_ROOM = "CHAT_ROOM";
    private static final String CARD_PEER_TABLE = "PEER_TABLE";

    private final ChatService chatService;
    private HeaderPanel headerPanel;
    private DashboardPanel dashboardPanel;
    private PortSettingPanel portSettingPanel;
    private ChatListPanel chatListPanel;
    private ChatRoomPanel chatRoomPanel;
    private PeerTablePanel peerTablePanel;

    private final CardLayout cardLayout = new CardLayout();
    private JPanel contentCards;

    private String currentCard = CARD_DASHBOARD;
    private boolean portHostMode = true;
    private String headerSubtitle = "Zero-Server Yielding Network Communication";

    // Snapshot room aktif agar bisa dirender ulang saat ganti Dark/Light Mode
    private String activeRoomTitle = "";
    private String activeRoomSubtitle = "";
    private boolean activeRoomIsGroup = false;
    private boolean activeRoomIsAdmin = false;
    private String activeRoomJoinCode = "";
    private String activeRoomGroupId = "";
    private List<Message> activeRoomHistory = new ArrayList<>();
    private CallDialog activeCallDialog = null;
    private String activeCallRoomId = null;

    public MainFrame() {
        super(AppConfig.getInstance().getAppTitle());
        this.chatService = new ChatService(this);

        setSize(750, 480);
        setMinimumSize(new Dimension(680, 450));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                chatService.stopNode();
            }
        });

        setJMenuBar(buildMenuBar());
        buildUI();
        showCard(CARD_DASHBOARD);
        refreshHeaderStatus();
    }

    private void buildUI() {
        headerPanel = new HeaderPanel(this::openNotificationDialog, this::toggleTheme);
        headerPanel.setSubtitle(headerSubtitle);

        portSettingPanel = new PortSettingPanel(
                () -> showCard(CARD_DASHBOARD),
                new PortSettingPanel.SetupSubmitListener() {
                    @Override
                    public void onStartHost(String deviceName, String hostIp, String localPort) {
                        if (startNode(deviceName, hostIp, localPort, true)) {
                            showCard(CARD_CHAT_LIST);
                        }
                    }

                    @Override
                    public void onJoinPeer(String deviceName, String localPort, String peerHost, String peerPort) {
                        if (startNode(deviceName, null, localPort, false)) {
                            chatService.connectPeer(peerHost, peerPort, true);
                            showCard(CARD_CHAT_LIST);
                        }
                    }
                }
        );
        portSettingPanel.setHostMode(portHostMode);

        dashboardPanel = new DashboardPanel(
                () -> {
                    portHostMode = true;
                    portSettingPanel.setHostMode(true);
                    showCard(CARD_PORT_SETTING);
                },
                () -> {
                    portHostMode = false;
                    portSettingPanel.setHostMode(false);
                    showCard(CARD_PORT_SETTING);
                },
                () -> JOptionPane.showMessageDialog(
                        this,
                        "ZYNC — Zero-Server Yielding Network Communication\n"
                                + "- Port Default: " + AppConfig.getInstance().getDefaultLocalPort() + "\n"
                                + "- Tema Aktif: " + (UiTheme.isDarkMode ? "Soft Pink Dark Mode" : "Soft Pink Light Mode") + "\n"
                                + "- Enkripsi: Diffie-Hellman 2048-bit + SHA-256 + MAC\n"
                                + "- Fitur: Chat Teks, Emot, Gambar & File Download (E2EE), Grup Kode Admin",
                        "Pengaturan ZYNC",
                        JOptionPane.INFORMATION_MESSAGE
                ),
                this::toggleTheme
        );

        chatListPanel = new ChatListPanel(new ChatListPanel.ChatListActions() {
            @Override
            public void onBackToDashboard() {
                String msg = chatService.isHostMode()
                        ? "Hentikan Host Node? Semua peer yang terhubung akan ikut keluar."
                        : "Keluar dari sesi dan kembali ke Dashboard?";
                int ok = JOptionPane.showConfirmDialog(MainFrame.this, msg, "Kembali ke Dashboard", JOptionPane.YES_NO_OPTION);
                if (ok == JOptionPane.YES_OPTION) {
                    chatService.stopNode();
                    showCard(CARD_DASHBOARD);
                }
            }

            @Override
            public void onOpenConnectDialog() {
                openConnectDialog();
            }

            @Override
            public void onOpenPrivateChat(Peer peer) {
                chatService.openPrivateChat(peer.getNodeId(), "");
            }

            @Override
            public void onCreateGroup(String groupName) {
                chatService.createGroup(groupName);
            }

            @Override
            public void onOpenJoinGroupDialog(GroupRoom group) {
                JoinGroupDialog dlg = new JoinGroupDialog(
                        MainFrame.this,
                        group,
                        code -> chatService.enterOrJoinGroup(group.getId(), code),
                        () -> chatService.requestGroupCodeFromAdmin(group.getId())
                );
                dlg.setVisible(true);
            }

            @Override
            public void onEnterJoinedGroup(GroupRoom group) {
                chatService.enterOrJoinGroup(group.getId(), "");
            }

            @Override
            public void onDeleteGroup(GroupRoom group) {
                confirmDeleteGroup(group.getId(), group.getName());
            }

            @Override
            public void onNotificationAction(NotificationItem notif) {
                handleNotificationAction(notif);
            }

            @Override
            public void onCopyCode(String code) {}
        });

        chatRoomPanel = new ChatRoomPanel(new ChatRoomPanel.RoomActions() {
            @Override
            public void onLeaveRoom() {
                chatService.leaveCurrentRoom();
                activeRoomHistory.clear();
                chatRoomPanel.setVoiceActive(false);
                chatRoomPanel.clearMessages();
                showCard(CARD_CHAT_LIST);
            }

            @Override
            public void onSendMessage(String text) {
                chatService.sendMessageInCurrentRoom(text);
            }

            @Override
            public void onSendImage(File imageFile) {
                chatService.sendImageInCurrentRoom(imageFile);
            }

            @Override
            public void onSendCapturedPhoto(java.awt.image.BufferedImage photo) {
                chatService.sendCapturedPhotoInCurrentRoom(photo, "foto_" + System.currentTimeMillis() + ".png");
            }

            @Override
            public void onSendFile(File file) {
                chatService.sendFileInCurrentRoom(file);
            }

            @Override
            public boolean onToggleVoice() {
                return chatService.toggleVoiceChat();
            }

            @Override
            public void onStartVoiceCall() {
                initiateOutgoingCall(false);
            }

            @Override
            public void onStartVideoCall() {
                initiateOutgoingCall(true);
            }

            @Override
            public void onDeleteCurrentGroup(String groupId) {
                GroupRoom g = findGroupById(groupId);
                String name = g != null ? g.getName() : "grup ini";
                confirmDeleteGroup(groupId, name);
            }

            @Override
            public void onCopyCode(String code) {}

            @Override
            public void onOpenNotification(NotificationItem notif) {
                handleNotificationAction(notif);
            }
        });

        peerTablePanel = new PeerTablePanel(
                () -> showCard(CARD_CHAT_LIST),
                this::openConnectDialog,
                this::confirmDisconnectPeer
        );

        contentCards = new JPanel(cardLayout);
        contentCards.add(dashboardPanel, CARD_DASHBOARD);
        contentCards.add(portSettingPanel, CARD_PORT_SETTING);
        contentCards.add(chatListPanel, CARD_CHAT_LIST);
        contentCards.add(chatRoomPanel, CARD_CHAT_ROOM);
        contentCards.add(peerTablePanel, CARD_PEER_TABLE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.DARK_BG);
        root.add(headerPanel, BorderLayout.NORTH);
        root.add(contentCards, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void toggleTheme() {
        UiTheme.setDarkMode(!UiTheme.isDarkMode);
        buildUI();

        // Pulihkan seluruh data live ke komponen baru
        List<Peer> peers = chatService.getConnectedPeers();
        List<GroupRoom> groups = chatService.getGroups();
        List<NotificationItem> notifs = chatService.getNotifications();

        chatListPanel.updatePeers(peers);
        chatListPanel.updateGroups(groups);
        chatListPanel.updateNotifications(notifs);
        peerTablePanel.updatePeers(peers);

        if (CARD_CHAT_ROOM.equals(currentCard) && chatService.getCurrentRoomId() != null) {
            chatRoomPanel.loadRoom(activeRoomTitle, activeRoomSubtitle, activeRoomIsGroup,
                    activeRoomIsAdmin, activeRoomJoinCode, activeRoomGroupId, activeRoomHistory, "");
            chatRoomPanel.setVoiceActive(chatService.isVoiceActive());
            chatRoomPanel.updateNotifBanner(notifs);
        }

        showCard(currentCard);
        refreshHeaderStatus();
        revalidate();
        repaint();
    }

    private JMenuBar buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu menuMain = new JMenu("Menu");
        JMenuItem itemDash = new JMenuItem("Dashboard Awal");
        itemDash.addActionListener(e -> {
            chatService.leaveCurrentRoom();
            showCard(CARD_DASHBOARD);
        });
        JMenuItem itemChatList = new JMenuItem("Daftar Chat & Grup");
        itemChatList.addActionListener(e -> {
            if (!chatService.isRunning()) return;
            chatService.leaveCurrentRoom();
            showCard(CARD_CHAT_LIST);
        });
        JMenuItem itemPeers = new JMenuItem("Tabel Peer Terhubung");
        itemPeers.addActionListener(e -> {
            if (!chatService.isRunning()) return;
            chatService.leaveCurrentRoom();
            showCard(CARD_PEER_TABLE);
        });
        JMenuItem itemConnect = new JMenuItem("Hubungkan ke Peer Baru...");
        itemConnect.addActionListener(e -> openConnectDialog());
        JMenuItem itemNotif = new JMenuItem("Lihat Notifikasi");
        itemNotif.addActionListener(e -> openNotificationDialog());
        JMenuItem itemTheme = new JMenuItem("Ganti Tema (Dark / Light Mode)");
        itemTheme.addActionListener(e -> toggleTheme());

        menuMain.add(itemDash);
        menuMain.add(itemChatList);
        menuMain.add(itemPeers);
        menuMain.addSeparator();
        menuMain.add(itemConnect);
        menuMain.add(itemNotif);
        menuMain.add(itemTheme);

        JMenu menuHelp = new JMenu("Bantuan");
        JMenuItem itemAbout = new JMenuItem("Tentang ZYNC");
        itemAbout.addActionListener(e -> JOptionPane.showMessageDialog(
                this,
                "ZYNC — Zero-Server Yielding Network Communication\n"
                        + "Aplikasi Real-Time Peer-to-Peer Chat tanpa server pusat.\n"
                        + "Fitur: Dark/Light Soft Pink, Emot, Gambar & File Download E2EE, Grup Kode Admin.",
                "Tentang ZYNC",
                JOptionPane.INFORMATION_MESSAGE
        ));
        menuHelp.add(itemAbout);

        JMenu menuExit = new JMenu("Keluar");
        JMenuItem itemQuit = new JMenuItem("Tutup Aplikasi");
        itemQuit.addActionListener(e -> {
            chatService.stopNode();
            dispose();
        });
        menuExit.add(itemQuit);

        menuBar.add(menuMain);
        menuBar.add(menuHelp);
        menuBar.add(menuExit);
        return menuBar;
    }

    private void showCard(String card) {
        currentCard = card;
        boolean showHeader = !CARD_DASHBOARD.equals(card) && !CARD_PORT_SETTING.equals(card);
        headerPanel.setVisible(showHeader);
        cardLayout.show(contentCards, card);
    }

    private boolean startNode(String deviceName, String hostIp, String localPort, boolean asHost) {
        if (chatService.isRunning()) {
            chatService.stopNode();
        }
        try {
            String assigned = chatService.startNode(deviceName, hostIp, localPort, asHost);
            if (asHost) {
                headerSubtitle = assigned + " (HOST • " + Session.getHostIp() + ":" + Session.getLocalPort()
                        + ") • Zero-Server Yielding Network Communication";
            } else {
                headerSubtitle = assigned + " (PEER) • Zero-Server Yielding Network Communication";
            }
            headerPanel.setSubtitle(headerSubtitle);
            return true;
        } catch (IllegalArgumentException ex) {
            portSettingPanel.setStatus(ex.getMessage(), true);
            return false;
        } catch (IOException ex) {
            portSettingPanel.setStatus("Port " + localPort + " sudah dipakai! Gunakan port lain (misal: 5001).", true);
            return false;
        }
    }

    private void openConnectDialog() {
        if (!chatService.isRunning()) {
            JOptionPane.showMessageDialog(this, "Mulai Node terlebih dahulu sebelum menghubungkan peer.",
                    "Node Belum Aktif", JOptionPane.WARNING_MESSAGE);
            return;
        }
        ConnectPeerDialog dialog = new ConnectPeerDialog(this, (h, p) -> chatService.connectPeer(h, p, false));
        dialog.setVisible(true);
    }

    private void openNotificationDialog() {
        NotificationDialog dlg = new NotificationDialog(
                this,
                chatService.getNotifications(),
                this::handleNotificationAction
        );
        dlg.setVisible(true);
    }

    private void confirmDisconnectPeer(Peer peer) {
        int ok = JOptionPane.showConfirmDialog(
                this,
                "Putuskan koneksi P2P dengan " + peer.getName() + " (" + peer.getIp() + ")?",
                "Putus Peer",
                JOptionPane.YES_NO_OPTION
        );
        if (ok == JOptionPane.YES_OPTION) {
            chatService.disconnectPeer(peer.getId());
        }
    }

    private void confirmDeleteGroup(String groupId, String groupName) {
        int ok = JOptionPane.showConfirmDialog(
                this,
                "Hapus grup \"" + groupName + "\"?\nSemua anggota akan dikeluarkan dari grup ini.",
                "Hapus Grup (Admin)",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (ok == JOptionPane.YES_OPTION) {
            chatService.deleteGroup(groupId);
        }
    }

    private void handleNotificationAction(NotificationItem notif) {
        chatService.dismissNotification(notif.getKey());
        if (NotificationItem.KIND_GROUP_MSG.equals(notif.getKind())) {
            chatService.enterOrJoinGroup(notif.getGroupId(), "");
        } else {
            chatService.openPrivateChat(notif.getFromId(), "");
        }
    }

    private GroupRoom findGroupById(String groupId) {
        for (GroupRoom g : chatService.getGroups()) {
            if (g.getId().equals(groupId)) return g;
        }
        return null;
    }

    private void refreshHeaderStatus() {
        int peerCount = chatService.getConnectedPeers().size();
        int notifCount = chatService.getNotifications().size();

        if (chatService.isRunning() && peerCount > 0) {
            headerPanel.setConnected(peerCount);
        } else if (chatService.isRunning()) {
            headerPanel.setListening(chatService.getListenPort());
        } else {
            headerPanel.setOffline();
        }
        headerPanel.setNotificationCount(notifCount);
    }

    // ==================== CALLBACK P2PListener ====================

    @Override
    public void onNodeStarted(int port) {
        SwingUtilities.invokeLater(this::refreshHeaderStatus);
    }

    @Override
    public void onNodeStopped() {
        SwingUtilities.invokeLater(() -> {
            chatListPanel.updatePeers(List.of());
            chatListPanel.updateGroups(List.of());
            chatListPanel.updateNotifications(List.of());
            peerTablePanel.updatePeers(List.of());
            refreshHeaderStatus();
        });
    }

    @Override
    public void onHostDisconnected(String hostName) {
        SwingUtilities.invokeLater(() -> {
            showCard(CARD_DASHBOARD);
            JOptionPane.showMessageDialog(
                    this,
                    "Host (" + hostName + ") telah menutup sesi.\nAnda otomatis keluar dan dikembalikan ke Dashboard.",
                    "Host Keluar",
                    JOptionPane.WARNING_MESSAGE
            );
        });
    }

    @Override
    public void onStatusLog(String text, boolean isError) {
        SwingUtilities.invokeLater(() -> portSettingPanel.setStatus(text, isError));
    }

    @Override
    public void onPeersUpdated(List<Peer> peers) {
        SwingUtilities.invokeLater(() -> {
            chatListPanel.updatePeers(peers);
            peerTablePanel.updatePeers(peers);
            refreshHeaderStatus();
        });
    }

    @Override
    public void onGroupsUpdated(List<GroupRoom> groups) {
        SwingUtilities.invokeLater(() -> {
            chatListPanel.updateGroups(groups);
            refreshHeaderStatus();
        });
    }

    @Override
    public void onNotificationsUpdated(List<NotificationItem> notifications, NotificationItem latest) {
        SwingUtilities.invokeLater(() -> {
            chatListPanel.updateNotifications(notifications);
            chatRoomPanel.updateNotifBanner(notifications);
            refreshHeaderStatus();
            if (latest != null) {
                UiTheme.playBeep();
            }
        });
    }

    @Override
    public void onRoomOpened(String roomId, String title, String subtitle, boolean isGroup,
                             boolean isAdmin, String joinCode, String groupId,
                             List<Message> history, String draftText) {
        SwingUtilities.invokeLater(() -> {
            activeRoomTitle = title;
            activeRoomSubtitle = subtitle;
            activeRoomIsGroup = isGroup;
            activeRoomIsAdmin = isAdmin;
            activeRoomJoinCode = joinCode;
            activeRoomGroupId = groupId;
            activeRoomHistory = new ArrayList<>(history);

            chatRoomPanel.loadRoom(title, subtitle, isGroup, isAdmin, joinCode, groupId, history, draftText);
            chatRoomPanel.setVoiceActive(chatService.isVoiceActive());
            chatRoomPanel.updateNotifBanner(chatService.getNotifications());
            showCard(CARD_CHAT_ROOM);
        });
    }

    @Override
    public void onRoomMessage(String roomId, Message message) {
        SwingUtilities.invokeLater(() -> {
            if (!message.isSystem() && !message.isSelf()) {
                UiTheme.playBeep();
            }
            if (roomId.equals(chatService.getCurrentRoomId())) {
                activeRoomHistory.add(message);
                chatRoomPanel.appendMessage(message);
            }
        });
    }

    @Override
    public void onGroupDeleted(String groupId, String groupName) {
        SwingUtilities.invokeLater(() -> {
            if (chatService.getCurrentRoomId() == null) {
                showCard(CARD_CHAT_LIST);
            }
        });
    }

    // ==================== PANGGILAN TELFON & VIDEO CALL (VC) ====================

    private void initiateOutgoingCall(boolean isVideo) {
        String roomId = chatService.getCurrentRoomId();
        if (roomId == null) return;
        if (activeCallDialog != null && activeCallDialog.isDisplayable()) {
            activeCallDialog.toFront();
            return;
        }
        chatService.startCallInvite(isVideo);
        openCallDialog(roomId, activeRoomTitle, isVideo, false);
    }

    private void openCallDialog(String roomId, String title, boolean isVideo, boolean alreadyConnected) {
        if (activeCallDialog != null && activeCallDialog.isDisplayable()) {
            activeCallDialog.endAndClose(false);
        }
        activeCallRoomId = roomId;
        activeCallDialog = new CallDialog(this, title, isVideo, alreadyConnected, new CallDialog.CallDialogActions() {
            @Override
            public void onToggleMute(boolean muted) {
                chatService.setCallMicMuted(muted, roomId);
            }

            @Override
            public void onSendVideoFrame(String base64Jpeg) {
                chatService.sendVideoFrameInRoom(roomId, base64Jpeg);
            }

            @Override
            public void onEndCall() {
                chatService.endActiveCall(roomId);
                activeCallDialog = null;
                activeCallRoomId = null;
            }
        });
        activeCallDialog.setVisible(true);
    }

    @Override
    public void onIncomingCall(String roomId, String callerId, String callerName, boolean isVideo) {
        SwingUtilities.invokeLater(() -> {
            UiTheme.playBeep();
            String jenis = isVideo ? "Video Call (VC)" : "Telfon (Voice Call)";
            int choice = JOptionPane.showConfirmDialog(
                    this,
                    callerName + " memanggil Anda via " + jenis + ".\nTerima panggilan sekarang?",
                    "Panggilan Masuk — ZYNC",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE
            );
            if (choice == JOptionPane.YES_OPTION) {
                chatService.acceptIncomingCall(roomId, callerId, isVideo);
                openCallDialog(roomId, callerName, isVideo, true);
            } else {
                chatService.rejectIncomingCall(roomId, callerId);
            }
        });
    }

    @Override
    public void onCallAccepted(String roomId, String peerName, boolean isVideo) {
        SwingUtilities.invokeLater(() -> {
            if (activeCallDialog != null && activeCallDialog.isDisplayable()) {
                activeCallDialog.markConnected();
            } else {
                openCallDialog(roomId, peerName, isVideo, true);
            }
        });
    }

    @Override
    public void onCallRejected(String roomId, String peerName) {
        SwingUtilities.invokeLater(() -> {
            if (activeCallDialog != null && activeCallDialog.isDisplayable()) {
                activeCallDialog.endAndClose(false);
                activeCallDialog = null;
                activeCallRoomId = null;
            }
            JOptionPane.showMessageDialog(this, peerName + " menolak panggilan Anda.", "Panggilan Ditolak", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    @Override
    public void onCallEnded(String roomId, String peerName) {
        SwingUtilities.invokeLater(() -> {
            if (activeCallDialog != null && activeCallDialog.isDisplayable()) {
                activeCallDialog.endAndClose(false);
                activeCallDialog = null;
                activeCallRoomId = null;
            }
        });
    }

    @Override
    public void onRemoteVideoFrame(String roomId, String senderName, byte[] jpegBytes) {
        if (activeCallDialog != null && activeCallDialog.isDisplayable()
                && (activeCallRoomId == null || activeCallRoomId.equals(roomId))) {
            activeCallDialog.updateRemoteVideo(jpegBytes);
        }
    }
}
