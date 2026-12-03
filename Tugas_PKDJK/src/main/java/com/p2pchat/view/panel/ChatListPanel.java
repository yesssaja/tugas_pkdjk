package com.p2pchat.view.panel;

import com.p2pchat.model.GroupRoom;
import com.p2pchat.model.NotificationItem;
import com.p2pchat.model.Peer;
import com.p2pchat.util.Session;
import com.p2pchat.util.Validator;
import com.p2pchat.view.dialog.CreateGroupDialog;
import com.p2pchat.view.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.List;

/**
 * Tampilan 3 (Daftar Chat & Grup ZYNC):
 * Konsisten tema Warm Dark Espresso & Sunset Orange, tombol kembali hanya ikon,
 * layout 2 kolom (Chat Pribadi | Grup Chat) agar proporsional di 750x480.
 */
public class ChatListPanel extends JPanel {

    public interface ChatListActions {
        void onBackToDashboard();
        void onOpenConnectDialog();
        void onOpenPrivateChat(Peer peer);
        void onCreateGroup(String groupName);
        void onOpenJoinGroupDialog(GroupRoom group);
        void onEnterJoinedGroup(GroupRoom group);
        void onDeleteGroup(GroupRoom group);
        void onNotificationAction(NotificationItem notif);
        void onCopyCode(String code);
    }

    private final ChatListActions actions;
    private final JPanel notifListPanel;
    private final JLabel peerCountLabel;
    private final JPanel peersListPanel;
    private final UiTheme.DarkTextField newGroupField;
    private final JPanel groupsListPanel;

    public ChatListPanel(ChatListActions actions) {
        this.actions = actions;
        setLayout(new BorderLayout());
        setBackground(UiTheme.DARK_BG);

        // Bar navigasi atas (hanya ikon kembali + tombol hubungkan peer)
        JPanel navBar = new JPanel(new BorderLayout(8, 0));
        navBar.setBackground(UiTheme.DARK_CARD);
        navBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.DARK_CARD_BORDER),
                new EmptyBorder(6, 12, 6, 12)
        ));

        JPanel navLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        navLeft.setOpaque(false);
        UiTheme.BackIconButton backBtn = new UiTheme.BackIconButton();
        backBtn.setToolTipText("Kembali ke Dashboard");
        backBtn.addActionListener(e -> actions.onBackToDashboard());

        JLabel navTitle = new JLabel("Daftar Obrolan & Grup");
        navTitle.setFont(UiTheme.FONT_BODY_BOLD);
        navTitle.setForeground(UiTheme.DARK_TEXT);
        navLeft.add(backBtn);
        navLeft.add(navTitle);

        UiTheme.RoundedButton connectBtn = new UiTheme.RoundedButton("+ Hubungkan Peer", 16);
        connectBtn.addActionListener(e -> actions.onOpenConnectDialog());

        navBar.add(navLeft, BorderLayout.WEST);
        navBar.add(connectBtn, BorderLayout.EAST);

        // Stack atas: NavBar + Notifikasi Masuk
        JPanel topStack = new JPanel();
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));
        topStack.setBackground(UiTheme.DARK_BG);
        topStack.add(navBar);

        notifListPanel = new JPanel();
        notifListPanel.setLayout(new BoxLayout(notifListPanel, BoxLayout.Y_AXIS));
        notifListPanel.setBackground(UiTheme.DARK_BG);
        notifListPanel.setBorder(new EmptyBorder(8, 12, 0, 12));
        notifListPanel.setVisible(false);
        topStack.add(notifListPanel);
        add(topStack, BorderLayout.NORTH);

        // Layout 2 Kolom (Kiri: Chat Pribadi, Kanan: Grup Chat)
        JPanel grid = new JPanel(new GridLayout(1, 2, 12, 0));
        grid.setBackground(UiTheme.DARK_BG);
        grid.setBorder(new EmptyBorder(12, 12, 12, 12));

        // ===== KOLOM KIRI: CHAT PRIBADI =====
        UiTheme.RoundedPanel peerCard = new UiTheme.RoundedPanel(14, UiTheme.DARK_CARD, UiTheme.DARK_CARD_BORDER);
        peerCard.setLayout(new BorderLayout(0, 8));
        peerCard.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel peerHdr = new JPanel(new BorderLayout());
        peerHdr.setOpaque(false);
        JLabel pTitle = new JLabel("Chat Pribadi");
        pTitle.setFont(UiTheme.FONT_BODY_BOLD);
        pTitle.setForeground(UiTheme.ACCENT_CYAN);
        peerCountLabel = new JLabel("0 peer");
        peerCountLabel.setFont(UiTheme.FONT_SMALL);
        peerCountLabel.setForeground(UiTheme.DARK_MUTED);
        peerHdr.add(pTitle, BorderLayout.WEST);
        peerHdr.add(peerCountLabel, BorderLayout.EAST);

        peersListPanel = new JPanel();
        peersListPanel.setLayout(new BoxLayout(peersListPanel, BoxLayout.Y_AXIS));
        peersListPanel.setBackground(UiTheme.DARK_CARD);
        peersListPanel.add(makeEmptyLabel("Belum ada peer online."));

        JScrollPane peerScroll = new JScrollPane(peersListPanel);
        peerScroll.setBorder(null);
        peerScroll.getViewport().setBackground(UiTheme.DARK_CARD);
        peerScroll.getVerticalScrollBar().setUnitIncrement(14);

        peerCard.add(peerHdr, BorderLayout.NORTH);
        peerCard.add(peerScroll, BorderLayout.CENTER);

        // ===== KOLOM KANAN: GRUP CHAT =====
        UiTheme.RoundedPanel groupCard = new UiTheme.RoundedPanel(14, UiTheme.DARK_CARD, UiTheme.DARK_CARD_BORDER);
        groupCard.setLayout(new BorderLayout(0, 8));
        groupCard.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel grpTop = new JPanel();
        grpTop.setLayout(new BoxLayout(grpTop, BoxLayout.Y_AXIS));
        grpTop.setOpaque(false);

        JLabel gTitle = new JLabel("Grup Chat (Kode Admin)");
        gTitle.setFont(UiTheme.FONT_BODY_BOLD);
        gTitle.setForeground(UiTheme.ACCENT_CYAN);
        gTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel createRow = new JPanel(new BorderLayout(6, 0));
        createRow.setOpaque(false);
        createRow.setBorder(new EmptyBorder(6, 0, 0, 0));
        createRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        newGroupField = new UiTheme.DarkTextField("");
        newGroupField.setToolTipText("Ketik nama grup baru");
        UiTheme.RoundedButton createGrpBtn = new UiTheme.RoundedButton("+ Buat", 14);
        createGrpBtn.setPreferredSize(new Dimension(78, 32));
        Runnable doCreate = () -> {
            String name = newGroupField.getText().trim();
            if (name.isEmpty()) {
                Window owner = SwingUtilities.getWindowAncestor(ChatListPanel.this);
                CreateGroupDialog dlg = new CreateGroupDialog(owner, actions::onCreateGroup);
                dlg.setVisible(true);
                return;
            }
            actions.onCreateGroup(name);
            newGroupField.setText("");
        };
        newGroupField.addActionListener(e -> doCreate.run());
        createGrpBtn.addActionListener(e -> doCreate.run());

        createRow.add(newGroupField, BorderLayout.CENTER);
        createRow.add(createGrpBtn, BorderLayout.EAST);

        grpTop.add(gTitle);
        grpTop.add(createRow);

        groupsListPanel = new JPanel();
        groupsListPanel.setLayout(new BoxLayout(groupsListPanel, BoxLayout.Y_AXIS));
        groupsListPanel.setBackground(UiTheme.DARK_CARD);
        groupsListPanel.add(makeEmptyLabel("Belum ada grup aktif."));

        JScrollPane grpScroll = new JScrollPane(groupsListPanel);
        grpScroll.setBorder(null);
        grpScroll.getViewport().setBackground(UiTheme.DARK_CARD);
        grpScroll.getVerticalScrollBar().setUnitIncrement(14);

        groupCard.add(grpTop, BorderLayout.NORTH);
        groupCard.add(grpScroll, BorderLayout.CENTER);

        grid.add(peerCard);
        grid.add(groupCard);
        add(grid, BorderLayout.CENTER);
    }

    public void updateNotifications(List<NotificationItem> notifs) {
        notifListPanel.removeAll();
        boolean has = notifs != null && !notifs.isEmpty();
        notifListPanel.setVisible(has);
        if (has) {
            NotificationItem latest = notifs.get(notifs.size() - 1);
            UiTheme.RoundedPanel banner = new UiTheme.RoundedPanel(12, UiTheme.NOTIF_BAR_BG, UiTheme.ORANGE_SOFT);
            banner.setLayout(new BorderLayout(8, 0));
            banner.setBorder(new EmptyBorder(7, 10, 7, 10));

            String extra = notifs.size() > 1 ? " (+" + (notifs.size() - 1) + " lainnya)" : "";
            JLabel text = new JLabel("<html><b>Notif:</b> " + Validator.escapeHtml(latest.getText()) + extra + "</html>");
            text.setFont(UiTheme.FONT_SMALL);
            text.setForeground(UiTheme.DARK_TEXT);

            String btnLabel = NotificationItem.KIND_GROUP_MSG.equals(latest.getKind()) ? "Buka Grup" : "Buka Chat";
            UiTheme.RoundedButton actBtn = new UiTheme.RoundedButton(btnLabel, 14);
            actBtn.addActionListener(e -> actions.onNotificationAction(latest));

            banner.add(text, BorderLayout.CENTER);
            banner.add(actBtn, BorderLayout.EAST);
            notifListPanel.add(banner);
        }
        notifListPanel.revalidate();
        notifListPanel.repaint();
    }

    public void updatePeers(List<Peer> peers) {
        peersListPanel.removeAll();
        int count = peers == null ? 0 : peers.size();
        peerCountLabel.setText(count + " online");

        if (count == 0) {
            peersListPanel.add(makeEmptyLabel("Belum ada peer online."));
        } else {
            for (Peer p : peers) {
                UiTheme.RoundedPanel row = new UiTheme.RoundedPanel(10, UiTheme.DARK_FIELD, UiTheme.DARK_CARD_BORDER);
                row.setLayout(new BorderLayout(6, 0));
                row.setBorder(new EmptyBorder(8, 10, 8, 10));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
                row.setAlignmentX(Component.LEFT_ALIGNMENT);

                JPanel meta = new JPanel();
                meta.setOpaque(false);
                meta.setLayout(new BoxLayout(meta, BoxLayout.Y_AXIS));

                JLabel nameLbl = new JLabel("● " + p.getName());
                nameLbl.setFont(UiTheme.FONT_SMALL_BOLD);
                nameLbl.setForeground(UiTheme.DARK_TEXT);

                JLabel subLbl = new JLabel("  " + p.getIp() + ":" + p.getListenPort());
                subLbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                subLbl.setForeground(UiTheme.DARK_MUTED);

                meta.add(nameLbl);
                meta.add(subLbl);

                UiTheme.RoundedButton chatBtn = new UiTheme.RoundedButton("Chat", 14);
                chatBtn.addActionListener(e -> actions.onOpenPrivateChat(p));

                row.add(meta, BorderLayout.CENTER);
                row.add(chatBtn, BorderLayout.EAST);
                peersListPanel.add(row);
                peersListPanel.add(Box.createVerticalStrut(6));
            }
        }
        peersListPanel.revalidate();
        peersListPanel.repaint();
    }

    public void updateGroups(List<GroupRoom> groups) {
        groupsListPanel.removeAll();
        if (groups == null || groups.isEmpty()) {
            groupsListPanel.add(makeEmptyLabel("Belum ada grup aktif."));
        } else {
            String myId = Session.getNodeId();
            for (GroupRoom g : groups) {
                boolean isAdmin = g.isAdmin(myId);
                boolean alreadyJoined = isAdmin || g.isJoined();

                UiTheme.RoundedPanel row = new UiTheme.RoundedPanel(10, UiTheme.DARK_FIELD, UiTheme.DARK_CARD_BORDER);
                row.setLayout(new BorderLayout(6, 0));
                row.setBorder(new EmptyBorder(8, 10, 8, 10));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
                row.setAlignmentX(Component.LEFT_ALIGNMENT);

                JPanel meta = new JPanel();
                meta.setOpaque(false);
                meta.setLayout(new BoxLayout(meta, BoxLayout.Y_AXIS));

                JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
                titleRow.setOpaque(false);
                JLabel nameLbl = new JLabel(g.getName());
                nameLbl.setFont(UiTheme.FONT_SMALL_BOLD);
                nameLbl.setForeground(UiTheme.DARK_TEXT);
                titleRow.add(nameLbl);

                if (isAdmin) {
                    titleRow.add(makeTag("Admin", UiTheme.ORANGE));
                } else if (alreadyJoined) {
                    titleRow.add(makeTag("Anggota", UiTheme.ONLINE_GREEN));
                }
                titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);

                String subText = isAdmin
                        ? "Kode: " + g.getJoinCode() + " • " + g.getMemberIds().size() + " org"
                        : "Admin: " + g.getAdminName() + " • " + g.getMemberIds().size() + " org";
                JLabel subLbl = new JLabel(subText);
                subLbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                subLbl.setForeground(UiTheme.DARK_MUTED);
                subLbl.setBorder(new EmptyBorder(2, 4, 0, 0));
                subLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

                meta.add(titleRow);
                meta.add(subLbl);

                JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
                btnRow.setOpaque(false);

                if (isAdmin) {
                    UiTheme.OutlineButton copyBtn = new UiTheme.OutlineButton(
                            "Kode", UiTheme.ACCENT_CYAN, UiTheme.DARK_CARD, new Color(0x38, 0x28, 0x21), UiTheme.DARK_CARD_BORDER, 12
                    );
                    copyBtn.addActionListener(e -> {
                        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(g.getJoinCode()), null);
                        actions.onCopyCode(g.getJoinCode());
                    });

                    UiTheme.RoundedButton enterBtn = new UiTheme.RoundedButton("Masuk", 12);
                    enterBtn.addActionListener(e -> actions.onEnterJoinedGroup(g));

                    UiTheme.OutlineButton delBtn = new UiTheme.OutlineButton(
                            "Hapus", new Color(0xFC, 0xA5, 0xA5), new Color(0x45, 0x1A, 0x1A), new Color(0x63, 0x20, 0x20), new Color(0x99, 0x1B, 0x1B), 12
                    );
                    delBtn.addActionListener(e -> actions.onDeleteGroup(g));

                    btnRow.add(copyBtn);
                    btnRow.add(enterBtn);
                    btnRow.add(delBtn);
                } else if (alreadyJoined) {
                    UiTheme.RoundedButton enterBtn = new UiTheme.RoundedButton("Masuk", 12);
                    enterBtn.addActionListener(e -> actions.onEnterJoinedGroup(g));
                    btnRow.add(enterBtn);
                } else {
                    UiTheme.RoundedButton joinBtn = new UiTheme.RoundedButton("Gabung", 12);
                    joinBtn.addActionListener(e -> actions.onOpenJoinGroupDialog(g));
                    btnRow.add(joinBtn);
                }

                row.add(meta, BorderLayout.CENTER);
                row.add(btnRow, BorderLayout.EAST);
                groupsListPanel.add(row);
                groupsListPanel.add(Box.createVerticalStrut(6));
            }
        }
        groupsListPanel.revalidate();
        groupsListPanel.repaint();
        revalidate();
        repaint();
    }

    private static JLabel makeTag(String text, Color bg) {
        JLabel tag = new JLabel(text);
        tag.setOpaque(true);
        tag.setBackground(bg);
        tag.setForeground(UiTheme.WHITE);
        tag.setFont(new Font("Segoe UI", Font.BOLD, 9));
        tag.setBorder(new EmptyBorder(1, 5, 1, 5));
        return tag;
    }

    private static JLabel makeEmptyLabel(String text) {
        JLabel lbl = new JLabel(text, SwingConstants.CENTER);
        lbl.setFont(UiTheme.FONT_SMALL);
        lbl.setForeground(UiTheme.DARK_MUTED);
        lbl.setBorder(new EmptyBorder(20, 0, 20, 0));
        lbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        return lbl;
    }
}
