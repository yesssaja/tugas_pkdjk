package com.p2pchat.view.panel;

import com.p2pchat.model.Message;
import com.p2pchat.model.NotificationItem;
import com.p2pchat.util.Validator;
import com.p2pchat.view.dialog.CameraCaptureDialog;
import com.p2pchat.view.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

/**
 * Tampilan 4 (Room Chat ZYNC):
 * - Tema konsisten Warm Dark Espresso & Sunset Orange
 * - Tombol kembali hanya ikon (BackIconButton)
 * - Tombol ikon kirim gambar (ImageIconButton) terenkripsi E2EE
 * - Pertanda sistem saat user masuk / keluar room chat atau terputus
 */
public class ChatRoomPanel extends JPanel {

    public interface RoomActions {
        void onLeaveRoom();
        void onSendMessage(String text);
        void onSendImage(File imageFile);
        void onSendCapturedPhoto(BufferedImage photo);
        void onSendFile(File file);
        boolean onToggleVoice();
        void onStartVoiceCall();
        void onStartVideoCall();
        void onDeleteCurrentGroup(String groupId);
        void onCopyCode(String code);
        void onOpenNotification(NotificationItem notif);
    }

    private final RoomActions actions;
    private final JLabel titleLabel;
    private final JLabel subtitleLabel;
    private final UiTheme.VoiceIconButton voiceBtn;
    private final UiTheme.OutlineButton codeBtn;
    private final UiTheme.OutlineButton deleteGroupBtn;
    private final JPanel notifBar;
    private final JPanel chatMessagesPanel;
    private final JScrollPane chatScrollPane;
    private final UiTheme.DarkTextField msgInputField;

    private String currentGroupId = "";
    private String currentJoinCode = "";

    public ChatRoomPanel(RoomActions actions) {
        this.actions = actions;
        setLayout(new BorderLayout());
        setBackground(UiTheme.DARK_BG);

        JPanel topStack = new JPanel();
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));
        topStack.setOpaque(false);

        JPanel roomBar = new JPanel(new BorderLayout(8, 0));
        roomBar.setBackground(UiTheme.DARK_CARD);
        roomBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.DARK_CARD_BORDER),
                new EmptyBorder(6, 12, 6, 12)
        ));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);

        UiTheme.BackIconButton backBtn = new UiTheme.BackIconButton();
        backBtn.setToolTipText("Kembali ke Daftar Chat");
        backBtn.addActionListener(e -> actions.onLeaveRoom());
        left.add(backBtn);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        titleLabel = new JLabel("Room Chat");
        titleLabel.setFont(UiTheme.FONT_BODY_BOLD);
        titleLabel.setForeground(UiTheme.DARK_TEXT);
        subtitleLabel = new JLabel("E2EE Aktif");
        subtitleLabel.setFont(UiTheme.FONT_SMALL);
        subtitleLabel.setForeground(UiTheme.DARK_MUTED);
        info.add(titleLabel);
        info.add(subtitleLabel);
        left.add(info);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);

        voiceBtn = new UiTheme.VoiceIconButton();
        voiceBtn.addActionListener(e -> {
            boolean active = actions.onToggleVoice();
            voiceBtn.setActive(active);
        });

        UiTheme.CallIconButton callBtn = new UiTheme.CallIconButton();
        callBtn.addActionListener(e -> actions.onStartVoiceCall());

        UiTheme.VideoCallIconButton vcBtn = new UiTheme.VideoCallIconButton();
        vcBtn.addActionListener(e -> actions.onStartVideoCall());

        codeBtn = new UiTheme.OutlineButton(
                "Kode: -", UiTheme.ACCENT_CYAN, UiTheme.DARK_FIELD, UiTheme.DARK_CARD_HOVER, UiTheme.DARK_CARD_BORDER, 14
        );
        codeBtn.setToolTipText("Klik untuk salin kode join");
        codeBtn.setVisible(false);
        codeBtn.addActionListener(e -> {
            if (!currentJoinCode.isEmpty()) {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(currentJoinCode), null);
                actions.onCopyCode(currentJoinCode);
            }
        });

        deleteGroupBtn = new UiTheme.OutlineButton(
                "Hapus Grup", new Color(0xFC, 0xA5, 0xA5), new Color(0x45, 0x1A, 0x1A), new Color(0x63, 0x20, 0x20), new Color(0x99, 0x1B, 0x1B), 14
        );
        deleteGroupBtn.setVisible(false);
        deleteGroupBtn.addActionListener(e -> {
            if (!currentGroupId.isEmpty()) actions.onDeleteCurrentGroup(currentGroupId);
        });

        right.add(callBtn);
        right.add(vcBtn);
        right.add(voiceBtn);
        right.add(codeBtn);
        right.add(deleteGroupBtn);

        roomBar.add(left, BorderLayout.WEST);
        roomBar.add(right, BorderLayout.EAST);
        topStack.add(roomBar);

        notifBar = new JPanel(new BorderLayout(8, 0));
        notifBar.setBackground(UiTheme.NOTIF_BAR_BG);
        notifBar.setBorder(new EmptyBorder(6, 12, 6, 12));
        notifBar.setVisible(false);
        topStack.add(notifBar);

        add(topStack, BorderLayout.NORTH);

        // Area Pesan
        chatMessagesPanel = new JPanel();
        chatMessagesPanel.setLayout(new BoxLayout(chatMessagesPanel, BoxLayout.Y_AXIS));
        chatMessagesPanel.setBackground(UiTheme.DARK_BG);
        chatMessagesPanel.setBorder(new EmptyBorder(10, 12, 10, 12));

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(UiTheme.DARK_BG);
        wrap.add(chatMessagesPanel, BorderLayout.NORTH);

        chatScrollPane = new JScrollPane(wrap);
        chatScrollPane.setBorder(null);
        chatScrollPane.getViewport().setBackground(UiTheme.DARK_BG);
        chatScrollPane.getVerticalScrollBar().setUnitIncrement(18);
        add(chatScrollPane, BorderLayout.CENTER);

        // Input Bar Bawah (Ikon Gambar + File + Emot + Input Pesan + Tombol Kirim)
        JPanel inputBar = new JPanel(new BorderLayout(8, 0));
        inputBar.setBackground(UiTheme.DARK_CARD);
        inputBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.DARK_CARD_BORDER),
                new EmptyBorder(8, 10, 8, 10)
        ));

        JPanel leftIcons = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        leftIcons.setOpaque(false);

        UiTheme.CameraIconButton camBtn = new UiTheme.CameraIconButton();
        camBtn.addActionListener(e -> openCameraCapture());

        UiTheme.ImageIconButton imgBtn = new UiTheme.ImageIconButton();
        imgBtn.addActionListener(e -> chooseAndSendImage());

        UiTheme.FileIconButton fileBtn = new UiTheme.FileIconButton();
        fileBtn.addActionListener(e -> chooseAndSendFile());

        UiTheme.EmojiIconButton emojiBtn = new UiTheme.EmojiIconButton();
        emojiBtn.addActionListener(e -> showEmojiPopup(emojiBtn));

        leftIcons.add(camBtn);
        leftIcons.add(imgBtn);
        leftIcons.add(fileBtn);
        leftIcons.add(emojiBtn);

        msgInputField = new UiTheme.DarkTextField("");
        msgInputField.setToolTipText("Ketik pesan terenkripsi...");

        UiTheme.RoundedButton sendBtn = new UiTheme.RoundedButton("Kirim", 18);
        sendBtn.setFont(UiTheme.FONT_BODY_BOLD);
        sendBtn.setPreferredSize(new Dimension(80, 36));

        Runnable doSend = () -> {
            String text = msgInputField.getText();
            if (!Validator.isBlank(text)) {
                actions.onSendMessage(text);
                msgInputField.setText("");
            }
        };
        msgInputField.addActionListener(e -> doSend.run());
        sendBtn.addActionListener(e -> doSend.run());

        inputBar.add(leftIcons, BorderLayout.WEST);
        inputBar.add(msgInputField, BorderLayout.CENTER);
        inputBar.add(sendBtn, BorderLayout.EAST);
        add(inputBar, BorderLayout.SOUTH);
    }

    private void openCameraCapture() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        CameraCaptureDialog dlg = new CameraCaptureDialog(owner, photo -> {
            if (photo != null) actions.onSendCapturedPhoto(photo);
        });
        dlg.setVisible(true);
    }

    private void chooseAndSendImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Pilih Gambar untuk Dikirim (E2EE)");
        chooser.setFileFilter(new FileNameExtensionFilter("File Gambar (PNG, JPG, GIF, BMP)", "png", "jpg", "jpeg", "gif", "bmp"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            if (file != null) actions.onSendImage(file);
        }
    }

    private void chooseAndSendFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Pilih File untuk Dikirim (maks 5 MB, E2EE)");
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            if (file != null) actions.onSendFile(file);
        }
    }

    private void showEmojiPopup(Component invoker) {
        String[] emojis = {
                "😀", "😂", "🥰", "😍", "😎", "😭",
                "😊", "🥺", "😡", "🤔", "😴", "🥳",
                "👍", "👎", "🙏", "👏", "🤝", "💯",
                "❤️", "💖", "🔥", "✨", "🎉", "🌸"
        };
        JPopupMenu popup = new JPopupMenu();
        popup.setBackground(UiTheme.DARK_CARD);
        popup.setBorder(BorderFactory.createLineBorder(UiTheme.DARK_CARD_BORDER));

        JPanel grid = new JPanel(new GridLayout(4, 6, 4, 4));
        grid.setBackground(UiTheme.DARK_CARD);
        grid.setBorder(new EmptyBorder(6, 6, 6, 6));

        Font emojiFont = new Font("Segoe UI Emoji", Font.PLAIN, 18);
        for (String em : emojis) {
            JLabel cell = new JLabel(em, SwingConstants.CENTER);
            cell.setFont(emojiFont);
            cell.setOpaque(true);
            cell.setBackground(UiTheme.DARK_FIELD);
            cell.setForeground(UiTheme.DARK_TEXT);
            cell.setBorder(BorderFactory.createLineBorder(UiTheme.DARK_CARD_BORDER));
            cell.setPreferredSize(new Dimension(38, 34));
            cell.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            cell.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { cell.setBackground(UiTheme.DARK_CARD_HOVER); }
                @Override public void mouseExited(java.awt.event.MouseEvent e) { cell.setBackground(UiTheme.DARK_FIELD); }
                @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                    msgInputField.setText(msgInputField.getText() + em);
                    msgInputField.requestFocusInWindow();
                    popup.setVisible(false);
                }
            });
            grid.add(cell);
        }
        popup.add(grid);
        popup.show(invoker, 0, -168);
    }

    public void setVoiceActive(boolean active) {
        voiceBtn.setActive(active);
    }

    public void loadRoom(String title, String subtitle, boolean isGroup, boolean isAdmin,
                         String joinCode, String groupId, List<Message> history, String draftText) {
        this.currentGroupId = groupId == null ? "" : groupId;
        this.currentJoinCode = joinCode == null ? "" : joinCode;

        titleLabel.setText(title);
        subtitleLabel.setText(subtitle);

        boolean showAdminTools = isGroup && isAdmin;
        codeBtn.setVisible(showAdminTools && !currentJoinCode.isEmpty());
        codeBtn.setText("Kode: " + currentJoinCode);
        deleteGroupBtn.setVisible(showAdminTools);

        chatMessagesPanel.removeAll();
        if (history != null) {
            for (Message m : history) {
                appendMessageInternal(m);
            }
        }
        msgInputField.setText(draftText == null ? "" : draftText);
        scrollToBottom();
        msgInputField.requestFocusInWindow();
    }

    public void appendMessage(Message msg) {
        appendMessageInternal(msg);
        scrollToBottom();
    }

    public void clearMessages() {
        chatMessagesPanel.removeAll();
        chatMessagesPanel.revalidate();
        chatMessagesPanel.repaint();
    }

    public void updateNotifBanner(List<NotificationItem> notifs) {
        notifBar.removeAll();
        if (notifs == null || notifs.isEmpty()) {
            notifBar.setVisible(false);
        } else {
            NotificationItem latest = notifs.get(notifs.size() - 1);
            JLabel lbl = new JLabel("<html><b>Notif:</b> " + Validator.escapeHtml(latest.getText()) + "</html>");
            lbl.setFont(UiTheme.FONT_SMALL);
            lbl.setForeground(UiTheme.DARK_TEXT);

            UiTheme.RoundedButton openBtn = new UiTheme.RoundedButton("Buka", 14);
            openBtn.addActionListener(e -> actions.onOpenNotification(latest));

            notifBar.add(lbl, BorderLayout.CENTER);
            notifBar.add(openBtn, BorderLayout.EAST);
            notifBar.setVisible(true);
        }
        notifBar.revalidate();
        notifBar.repaint();
    }

    private void appendMessageInternal(Message msg) {
        if (msg.isSystem()) {
            JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 3));
            row.setOpaque(false);
            UiTheme.RoundedPanel pill = new UiTheme.RoundedPanel(
                    14,
                    msg.isError() ? new Color(0x45, 0x1A, 0x1A) : UiTheme.DARK_CARD,
                    msg.isError() ? new Color(0x99, 0x1B, 0x1B) : UiTheme.DARK_CARD_BORDER
            );
            pill.setBorder(new EmptyBorder(4, 12, 4, 12));
            JLabel lbl = new JLabel("<html><center>" + Validator.escapeHtml(msg.getText()) + "</center></html>");
            lbl.setFont(UiTheme.FONT_SMALL);
            lbl.setForeground(msg.isError() ? new Color(0xFC, 0xA5, 0xA5) : UiTheme.ACCENT_CYAN);
            pill.add(lbl);
            row.add(pill);

            chatMessagesPanel.add(row);
            chatMessagesPanel.add(Box.createVerticalStrut(4));
        } else {
            JPanel row = new JPanel(new FlowLayout(msg.isSelf() ? FlowLayout.RIGHT : FlowLayout.LEFT, 4, 2));
            row.setOpaque(false);
            row.add(new UiTheme.ChatBubblePanel(
                    msg.getSender(), msg.getIp(), msg.getText(),
                    msg.getImageBytes(), msg.getImageName(),
                    msg.getFileBytes(), msg.getFileName(),
                    msg.getTime(), msg.isSelf(), msg.isEncrypted()
            ));
            chatMessagesPanel.add(row);
            chatMessagesPanel.add(Box.createVerticalStrut(6));
        }
    }

    private void scrollToBottom() {
        chatMessagesPanel.revalidate();
        chatMessagesPanel.repaint();
        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = chatScrollPane.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }
}
