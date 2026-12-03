package com.p2pchat.view.dialog;

import com.p2pchat.service.CameraService;
import com.p2pchat.view.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.Base64;

/**
 * Dialog Panggilan Telfon (Voice Call) & Video Call (VC) E2EE untuk ZYNC.
 * Secara default VC mengambil video langsung dari Webcam (bukan layar),
 * dengan opsi manual "Bagikan Layar" jika pengguna ingin menampilkan layar.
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
    private final JLabel sourceStatusLabel;
    private final UiTheme.OutlineButton muteBtn;
    private final UiTheme.OutlineButton camToggleBtn;
    private final JCheckBox screenShareCheck;

    private boolean muted = false;
    private volatile boolean camEnabled = true;
    private volatile boolean screenShareMode = false;
    private volatile boolean callConnected = false;
    private volatile boolean running = true;
    private volatile CameraService.WebcamStream activeWebcamStream;
    private int elapsedSeconds = 0;
    private javax.swing.Timer durationTimer;
    private Thread videoThread;

    public CallDialog(Window owner, String peerTitle, boolean isVideoCall, boolean alreadyConnected, CallDialogActions actions) {
        super(owner, (isVideoCall ? "Video Call (VC) — " : "Telfon — ") + peerTitle, ModalityType.MODELESS);
        this.isVideoCall = isVideoCall;
        this.actions = actions;

        setSize(isVideoCall ? 560 : 340, isVideoCall ? 445 : 280);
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

            JPanel sourceInfoCol = new JPanel();
            sourceInfoCol.setOpaque(false);
            sourceInfoCol.setLayout(new BoxLayout(sourceInfoCol, BoxLayout.Y_AXIS));

            sourceStatusLabel = new JLabel("Sumber: Menyiapkan Webcam...");
            sourceStatusLabel.setForeground(UiTheme.ACCENT_CYAN);
            sourceStatusLabel.setFont(UiTheme.FONT_SMALL_BOLD);
            sourceStatusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            screenShareCheck = new JCheckBox("Bagikan Layar", false);
            screenShareCheck.setOpaque(false);
            screenShareCheck.setForeground(UiTheme.DARK_MUTED);
            screenShareCheck.setFont(UiTheme.FONT_SMALL);
            screenShareCheck.setAlignmentX(Component.LEFT_ALIGNMENT);
            screenShareCheck.addActionListener(e -> {
                screenShareMode = screenShareCheck.isSelected();
                if (screenShareMode) {
                    closeActiveWebcamStream();
                    if (camEnabled) {
                        updateSourceStatus("Sumber: Bagikan Layar", UiTheme.ACCENT_CYAN);
                    }
                } else if (camEnabled) {
                    updateSourceStatus("Sumber: Menyiapkan Webcam...", UiTheme.ACCENT_CYAN);
                }
            });

            sourceInfoCol.add(Box.createVerticalGlue());
            sourceInfoCol.add(sourceStatusLabel);
            sourceInfoCol.add(Box.createVerticalStrut(4));
            sourceInfoCol.add(screenShareCheck);
            sourceInfoCol.add(Box.createVerticalGlue());

            localPreviewLabel = new JLabel("Kamera...", SwingConstants.CENTER);
            localPreviewLabel.setPreferredSize(new Dimension(112, 70));
            localPreviewLabel.setOpaque(true);
            localPreviewLabel.setBackground(UiTheme.DARK_FIELD);
            localPreviewLabel.setForeground(UiTheme.DARK_MUTED);
            localPreviewLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            localPreviewLabel.setBorder(BorderFactory.createLineBorder(UiTheme.DARK_CARD_BORDER));

            pipBar.add(sourceInfoCol, BorderLayout.CENTER);
            pipBar.add(localPreviewLabel, BorderLayout.EAST);
            mediaBox.add(pipBar, BorderLayout.SOUTH);
        } else {
            remoteVideoLabel = null;
            localPreviewLabel = null;
            sourceStatusLabel = null;
            screenShareCheck = null;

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
                if (!camEnabled) {
                    closeActiveWebcamStream();
                    resetLocalPreview("Kamera Off");
                    updateSourceStatus("Kamera dimatikan", UiTheme.DARK_MUTED);
                } else {
                    updateSourceStatus(
                            screenShareMode ? "Sumber: Bagikan Layar" : "Sumber: Menyiapkan Webcam...",
                            UiTheme.ACCENT_CYAN
                    );
                }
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
                    if (!camEnabled) {
                        closeActiveWebcamStream();
                        Thread.sleep(150);
                        continue;
                    }

                    if (screenShareMode) {
                        closeActiveWebcamStream();
                        BufferedImage frame = CameraService.captureScreenFrame();
                        if (frame != null) {
                            String b64 = CameraService.toJpegBase64(frame, 320);
                            if (!b64.isEmpty()) {
                                actions.onSendVideoFrame(b64);
                            }
                            updateLocalPreviewImage(frame);
                            updateSourceStatus("Sumber: Bagikan Layar", UiTheme.ACCENT_CYAN);
                        }
                        Thread.sleep(320);
                    } else {
                        CameraService.WebcamStream stream = activeWebcamStream;
                        if (stream == null || !stream.isAlive()) {
                            updateSourceStatus("Sumber: Membuka Webcam...", UiTheme.ACCENT_CYAN);
                            stream = CameraService.openWebcamStream(320, 8, 65);
                            activeWebcamStream = stream;
                        }

                        byte[] jpegBytes = stream.readNextJpegFrame();
                        if (jpegBytes != null && jpegBytes.length > 0) {
                            String b64 = Base64.getEncoder().encodeToString(jpegBytes);
                            actions.onSendVideoFrame(b64);
                            updateLocalPreviewBytes(jpegBytes);
                            String dev = stream.getDeviceName();
                            updateSourceStatus(
                                    dev != null && !dev.isEmpty() ? "Webcam: " + dev : "Sumber: Webcam aktif",
                                    UiTheme.ONLINE_GREEN
                            );
                        } else {
                            String err = stream.getLastError();
                            closeActiveWebcamStream();
                            if (camEnabled && !screenShareMode && running && callConnected) {
                                String statusMsg = (err != null && !err.isEmpty())
                                        ? shortenStatus("Webcam gagal: " + err)
                                        : "Webcam tidak tersedia — cek izin/kamera";
                                updateSourceStatus(statusMsg, new Color(0xFC, 0xA5, 0xA5));
                                resetLocalPreview("Kamera Off");
                                Thread.sleep(2000);
                            }
                        }
                    }
                } catch (InterruptedException e) {
                    break;
                } catch (Exception e) {
                    closeActiveWebcamStream();
                    if (camEnabled && !screenShareMode && running && callConnected) {
                        updateSourceStatus("Webcam tidak tersedia — cek izin/kamera", new Color(0xFC, 0xA5, 0xA5));
                        resetLocalPreview("Kamera Off");
                        try {
                            Thread.sleep(2000);
                        } catch (InterruptedException ie) {
                            break;
                        }
                    }
                }
            }
            closeActiveWebcamStream();
        }, "ZYNC-VideoCallLoop");
        videoThread.setDaemon(true);
        videoThread.start();
    }

    private void closeActiveWebcamStream() {
        CameraService.WebcamStream stream = activeWebcamStream;
        activeWebcamStream = null;
        if (stream != null) {
            stream.close();
        }
    }

    private void updateSourceStatus(String text, Color color) {
        if (sourceStatusLabel == null) return;
        SwingUtilities.invokeLater(() -> {
            sourceStatusLabel.setText(text);
            sourceStatusLabel.setForeground(color);
        });
    }

    private void resetLocalPreview(String placeholder) {
        if (localPreviewLabel == null) return;
        SwingUtilities.invokeLater(() -> {
            localPreviewLabel.setIcon(null);
            localPreviewLabel.setText(placeholder);
        });
    }

    private void updateLocalPreviewBytes(byte[] jpegBytes) {
        if (localPreviewLabel == null || jpegBytes == null) return;
        ImageIcon icon = new ImageIcon(jpegBytes);
        updateLocalPreviewImage(icon.getImage());
    }

    private void updateLocalPreviewImage(Image img) {
        if (localPreviewLabel == null || img == null) return;
        ImageIcon fitted = scaleFit(img, 108, 66);
        if (fitted == null) return;
        SwingUtilities.invokeLater(() -> {
            if (localPreviewLabel != null) {
                localPreviewLabel.setText("");
                localPreviewLabel.setIcon(fitted);
            }
        });
    }

    public void updateRemoteVideo(byte[] jpegBytes) {
        if (!isVideoCall || remoteVideoLabel == null || jpegBytes == null) return;
        SwingUtilities.invokeLater(() -> {
            try {
                ImageIcon icon = new ImageIcon(jpegBytes);
                int maxW = Math.max(240, remoteVideoLabel.getWidth() - 16);
                int maxH = Math.max(160, remoteVideoLabel.getHeight() - 12);
                ImageIcon fitted = scaleFit(icon.getImage(), maxW, maxH);
                if (fitted != null) {
                    remoteVideoLabel.setText("");
                    remoteVideoLabel.setIcon(fitted);
                }
            } catch (Exception ignored) {}
        });
    }

    private static ImageIcon scaleFit(Image img, int maxW, int maxH) {
        if (img == null || maxW <= 0 || maxH <= 0) return null;
        int iw = img.getWidth(null);
        int ih = img.getHeight(null);
        if (iw <= 0 || ih <= 0) {
            return new ImageIcon(img.getScaledInstance(maxW, maxH, Image.SCALE_FAST));
        }
        double scale = Math.min((double) maxW / iw, (double) maxH / ih);
        int dw = Math.max(1, (int) Math.round(iw * scale));
        int dh = Math.max(1, (int) Math.round(ih * scale));
        return new ImageIcon(img.getScaledInstance(dw, dh, Image.SCALE_FAST));
    }

    private static String shortenStatus(String msg) {
        if (msg == null) return "";
        return msg.length() > 52 ? msg.substring(0, 49) + "..." : msg;
    }

    public void endAndClose(boolean notifyRemote) {
        running = false;
        callConnected = false;
        if (durationTimer != null) durationTimer.stop();
        closeActiveWebcamStream();
        if (videoThread != null) videoThread.interrupt();
        if (notifyRemote && actions != null) {
            actions.onEndCall();
        }
        dispose();
    }
}
