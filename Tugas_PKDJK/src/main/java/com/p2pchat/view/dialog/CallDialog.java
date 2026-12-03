package com.p2pchat.view.dialog;

import com.p2pchat.service.CameraService;
import com.p2pchat.view.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * Dialog Panggilan Telfon (Voice Call) & Video Call (VC) E2EE untuk ZYNC.
 */
public class CallDialog extends JDialog {

    public interface CallDialogActions {
        void onToggleMute(boolean muted);
        void onSendVideoFrame(String base64Jpeg);
        void onEndCall();
    }

    private final CallDialogActions actions;
    private final boolean isVideoCall;

    private final JLabel statusLabel;
    private final JLabel remoteVideoLabel;
    private final JLabel localPreviewLabel;
    private final UiTheme.OutlineButton muteBtn;
    private final UiTheme.OutlineButton camToggleBtn;
    private final JCheckBox webcamCheck;

    private boolean muted = false;
    private boolean camEnabled = true;
    private volatile boolean callConnected = false;
    private volatile boolean running = true;
    private int elapsedSeconds = 0;
    private javax.swing.Timer durationTimer;
    private Thread videoThread;

    public CallDialog(Window owner, String peerTitle, boolean isVideoCall, boolean alreadyConnected, CallDialogActions actions) {
        super(owner, (isVideoCall ? "Video Call (VC) — " : "Telfon — ") + peerTitle, ModalityType.MODELESS);
        this.isVideoCall = isVideoCall;
        this.actions = actions;

        setSize(isVideoCall ? 540 : 340, isVideoCall ? 430 : 280);
        setLocationRelativeTo(owner);
        setResizable(false);
        setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                endAndClose(true);
            }
        });

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(UiTheme.DARK_BG);
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        // Header info panggilan
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel titleLbl = new JLabel((isVideoCall ? "VC: " : "Telfon: ") + peerTitle);
        titleLbl.setFont(UiTheme.FONT_TITLE);
        titleLbl.setForeground(UiTheme.DARK_TEXT);

        statusLabel = new JLabel(alreadyConnected ? "Terhubung • 00:00" : "Memanggil...", SwingConstants.RIGHT);
        statusLabel.setFont(UiTheme.FONT_SMALL_BOLD);
        statusLabel.setForeground(UiTheme.ACCENT_CYAN);
        top.add(titleLbl, BorderLayout.WEST);
        top.add(statusLabel, BorderLayout.EAST);
        root.add(top, BorderLayout.NORTH);

        // Area tengah (Video / Avatar Voice)
        UiTheme.RoundedPanel mediaBox = new UiTheme.RoundedPanel(16, UiTheme.DARK_CARD, UiTheme.DARK_CARD_BORDER);
        mediaBox.setLayout(new BorderLayout());

        if (isVideoCall) {
            remoteVideoLabel = new JLabel("Menunggu video dari lawan bicara...", SwingConstants.CENTER);
            remoteVideoLabel.setForeground(UiTheme.DARK_MUTED);
            remoteVideoLabel.setFont(UiTheme.FONT_BODY);
            mediaBox.add(remoteVideoLabel, BorderLayout.CENTER);

            JPanel pipBar = new JPanel(new BorderLayout(8, 0));
            pipBar.setOpaque(false);
            pipBar.setBorder(new EmptyBorder(6, 10, 6, 10));

            webcamCheck = new JCheckBox("Pakai Webcam (fallback Layar)", false);
            webcamCheck.setOpaque(false);
            webcamCheck.setForeground(UiTheme.DARK_MUTED);
            webcamCheck.setFont(UiTheme.FONT_SMALL);

            localPreviewLabel = new JLabel("Preview Anda", SwingConstants.CENTER);
            localPreviewLabel.setPreferredSize(new Dimension(110, 68));
            localPreviewLabel.setOpaque(true);
            localPreviewLabel.setBackground(UiTheme.DARK_FIELD);
            localPreviewLabel.setForeground(UiTheme.DARK_MUTED);
            localPreviewLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            localPreviewLabel.setBorder(BorderFactory.createLineBorder(UiTheme.DARK_CARD_BORDER));

            pipBar.add(webcamCheck, BorderLayout.WEST);
            pipBar.add(localPreviewLabel, BorderLayout.EAST);
            mediaBox.add(pipBar, BorderLayout.SOUTH);
        } else {
            remoteVideoLabel = null;
            localPreviewLabel = null;
            webcamCheck = null;

            JPanel voiceCenter = new JPanel();
            voiceCenter.setOpaque(false);
            voiceCenter.setLayout(new BoxLayout(voiceCenter, BoxLayout.Y_AXIS));
            voiceCenter.setBorder(new EmptyBorder(24, 10, 20, 10));

            UiTheme.AvatarBadge avatar = new UiTheme.AvatarBadge("Z", 64);
            avatar.setAlignmentX(Component.CENTER_ALIGNMENT);
            JLabel wave = new JLabel("Panggilan Suara Terenkripsi (E2EE)");
            wave.setFont(UiTheme.FONT_SMALL);
            wave.setForeground(UiTheme.DARK_MUTED);
            wave.setBorder(new EmptyBorder(12, 0, 0, 0));
            wave.setAlignmentX(Component.CENTER_ALIGNMENT);

            voiceCenter.add(avatar);
            voiceCenter.add(wave);
            mediaBox.add(voiceCenter, BorderLayout.CENTER);
        }
        root.add(mediaBox, BorderLayout.CENTER);

        // Kontrol bawah: Mute, Kamera (VC), Akhiri
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
        controls.setOpaque(false);

        muteBtn = new UiTheme.OutlineButton(
                "Mute Mic", UiTheme.DARK_TEXT, UiTheme.DARK_CARD, UiTheme.DARK_CARD_HOVER, UiTheme.DARK_CARD_BORDER, 16
        );
        muteBtn.addActionListener(e -> {
            muted = !muted;
            muteBtn.setText(muted ? "Unmute Mic" : "Mute Mic");
            actions.onToggleMute(muted);
        });
        controls.add(muteBtn);

        if (isVideoCall) {
            camToggleBtn = new UiTheme.OutlineButton(
                    "Matikan Kamera", UiTheme.DARK_TEXT, UiTheme.DARK_CARD, UiTheme.DARK_CARD_HOVER, UiTheme.DARK_CARD_BORDER, 16
            );
            camToggleBtn.addActionListener(e -> {
                camEnabled = !camEnabled;
                camToggleBtn.setText(camEnabled ? "Matikan Kamera" : "Nyalakan Kamera");
            });
            controls.add(camToggleBtn);
        } else {
            camToggleBtn = null;
        }

        UiTheme.RoundedButton endBtn = new UiTheme.RoundedButton("Akhiri Panggilan", 16);
        endBtn.setGradient(new Color(0xE1, 0x1D, 0x48), new Color(0x9F, 0x12, 0x39));
        endBtn.addActionListener(e -> endAndClose(true));
        controls.add(endBtn);

        root.add(controls, BorderLayout.SOUTH);
        setContentPane(root);

        if (alreadyConnected) {
            markConnected();
        }
    }

    public void markConnected() {
        if (callConnected) return;
        callConnected = true;
        elapsedSeconds = 0;
        statusLabel.setText("Terhubung • 00:00");
        statusLabel.setForeground(UiTheme.ONLINE_GREEN);

        durationTimer = new javax.swing.Timer(1000, e -> {
            elapsedSeconds++;
            int m = elapsedSeconds / 60;
            int s = elapsedSeconds % 60;
            statusLabel.setText(String.format("Terhubung • %02d:%02d", m, s));
        });
        durationTimer.start();

        if (isVideoCall) {
            startVideoLoop();
        }
    }

    private void startVideoLoop() {
        videoThread = new Thread(() -> {
            while (running && callConnected) {
                try {
                    if (camEnabled) {
                        boolean useCam = webcamCheck != null && webcamCheck.isSelected();
                        BufferedImage frame = CameraService.captureBestFrame(useCam);
                        if (frame != null) {
                            String b64 = CameraService.toJpegBase64(frame, 300);
                            if (!b64.isEmpty()) {
                                actions.onSendVideoFrame(b64);
                            }
                            Image thumb = frame.getScaledInstance(108, 66, Image.SCALE_FAST);
                            SwingUtilities.invokeLater(() -> {
                                if (localPreviewLabel != null) {
                                    localPreviewLabel.setText("");
                                    localPreviewLabel.setIcon(new ImageIcon(thumb));
                                }
                            });
                        }
                    }
                    Thread.sleep(320);
                } catch (InterruptedException e) {
                    break;
                } catch (Exception ignored) {}
            }
        }, "ZYNC-VideoCallLoop");
        videoThread.setDaemon(true);
        videoThread.start();
    }

    public void updateRemoteVideo(byte[] jpegBytes) {
        if (!isVideoCall || remoteVideoLabel == null || jpegBytes == null) return;
        SwingUtilities.invokeLater(() -> {
            try {
                ImageIcon icon = new ImageIcon(jpegBytes);
                int w = Math.max(240, remoteVideoLabel.getWidth());
                int h = Math.max(160, remoteVideoLabel.getHeight());
                Image scaled = icon.getImage().getScaledInstance(w - 16, h - 12, Image.SCALE_FAST);
                remoteVideoLabel.setText("");
                remoteVideoLabel.setIcon(new ImageIcon(scaled));
            } catch (Exception ignored) {}
        });
    }

    public void endAndClose(boolean notifyRemote) {
        running = false;
        callConnected = false;
        if (durationTimer != null) durationTimer.stop();
        if (videoThread != null) videoThread.interrupt();
        if (notifyRemote && actions != null) {
            actions.onEndCall();
        }
        dispose();
    }
}
