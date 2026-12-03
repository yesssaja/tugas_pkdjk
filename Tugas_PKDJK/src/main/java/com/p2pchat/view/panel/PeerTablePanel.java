package com.p2pchat.view.panel;

import com.p2pchat.model.Peer;
import com.p2pchat.util.TimeFormatter;
import com.p2pchat.view.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Panel tabel daftar peer P2P terhubung (JTable) dengan tema gelap konsisten.
 */
public class PeerTablePanel extends JPanel {

    private final DefaultTableModel tableModel;
    private final JTable peerTable;
    private List<Peer> currentPeers = new ArrayList<>();

    public PeerTablePanel(Runnable onBackToChatList, Runnable onOpenConnectDialog, Consumer<Peer> onDisconnectPeer) {
        setLayout(new BorderLayout(0, 10));
        setBackground(UiTheme.DARK_BG);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        String[] cols = {"ID", "Nama Peer", "Alamat IP", "Port", "Enkripsi", "Terhubung"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        peerTable = new JTable(tableModel);
        peerTable.setFont(UiTheme.FONT_SMALL);
        peerTable.setRowHeight(26);
        peerTable.setBackground(UiTheme.DARK_CARD);
        peerTable.setForeground(UiTheme.DARK_TEXT);
        peerTable.setGridColor(UiTheme.DARK_CARD_BORDER);
        peerTable.setSelectionBackground(UiTheme.ORANGE_DARK);
        peerTable.setSelectionForeground(UiTheme.WHITE);
        peerTable.getTableHeader().setFont(UiTheme.FONT_SMALL_BOLD);
        peerTable.getTableHeader().setBackground(UiTheme.DARK_FIELD);
        peerTable.getTableHeader().setForeground(UiTheme.ACCENT_CYAN);
        peerTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        UiTheme.BackIconButton backBtn = new UiTheme.BackIconButton();
        backBtn.addActionListener(e -> onBackToChatList.run());
        JLabel title = new JLabel("Tabel Peer Terhubung");
        title.setFont(UiTheme.FONT_BODY_BOLD);
        title.setForeground(UiTheme.DARK_TEXT);
        left.add(backBtn);
        left.add(title);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);

        UiTheme.RoundedButton addBtn = new UiTheme.RoundedButton("+ Hubungkan Peer", 14);
        addBtn.addActionListener(e -> onOpenConnectDialog.run());

        UiTheme.OutlineButton dcBtn = new UiTheme.OutlineButton(
                "Putus Koneksi", new Color(0xFC, 0xA5, 0xA5), new Color(0x45, 0x1A, 0x1A), new Color(0x63, 0x20, 0x20), new Color(0x99, 0x1B, 0x1B), 14
        );
        dcBtn.addActionListener(e -> {
            int row = peerTable.getSelectedRow();
            if (row >= 0 && row < currentPeers.size()) {
                onDisconnectPeer.accept(currentPeers.get(row));
            } else {
                JOptionPane.showMessageDialog(this, "Pilih peer pada tabel terlebih dahulu.", "Info", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        actions.add(addBtn);
        actions.add(dcBtn);

        topBar.add(left, BorderLayout.WEST);
        topBar.add(actions, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(peerTable);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.DARK_CARD_BORDER));
        scroll.getViewport().setBackground(UiTheme.DARK_CARD);
        add(scroll, BorderLayout.CENTER);
    }

    public void updatePeers(List<Peer> peers) {
        this.currentPeers = new ArrayList<>(peers);
        tableModel.setRowCount(0);
        for (Peer p : peers) {
            tableModel.addRow(new Object[]{
                    p.getId(),
                    p.getName(),
                    p.getIp(),
                    p.getListenPort(),
                    p.isHandshakeDone() ? "E2EE DH+SHA256" : "Pending",
                    TimeFormatter.formatFull(p.getConnectedAt())
            });
        }
    }
}
