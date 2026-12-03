package com.p2pchat.view.dialog;

import com.p2pchat.service.CameraService;
import com.p2pchat.view.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * Dialog Ambil Foto langsung dari Webcam Windows (atau fallback Tangkap Layar)
 * untuk dikirim terenkripsi E2EE ke room chat ZYNC.
 */
public class CameraCaptureDialog extends JDialog {

    private final JLabel previewLabel;
    private final JLabel statusLabel;
    private final JCheckBox webcamCheck;
    private final UiTheme.RoundedButton sendBtn;
    private BufferedImage capturedImage;

    public CameraCaptureDialog(Window owner, Consumer<BufferedImage> onSendPhoto) {
        super(owner, "Ambil Foto — ZYNC", ModalityType.APPLICATION_MODAL);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(UiTheme.DARK_BG);
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        // Header
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel("Ambil Foto (E2EE)");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.DARK_TEXT);

        webcamCheck = new JCheckBox("Gunakan Webcam", true);
        webcamCheck.setOpaque(false);
        webcamCheck.setForeground(UiTheme.ACCENT_CYAN);
        webcamCheck.setFont(UiTheme.FONT_SMALL_BOLD);

        top.add(title, BorderLayout.WEST);
        top.add(webcamCheck, BorderLayout.EAST);
        root.add(top, BorderLayout.NORTH);

        // Area Preview
        UiTheme.RoundedPanel frameBox = new UiTheme.RoundedPanel(14, UiTheme.DARK_CARD, UiTheme.DARK_CARD_BORDER);
        frameBox.setLayout(new BorderLayout());
        frameBox.setPreferredSize(new Dimension(380, 240));

        previewLabel = new JLabel("Memuat kamera...", SwingConstants.CENTER);
        previewLabel.setForeground(UiTheme.DARK_MUTED);
        previewLabel.setFont(UiTheme.FONT_BODY);
        frameBox.add(previewLabel, BorderLayout.CENTER);
        root.add(frameBox, BorderLayout.CENTER);

        // Bawah: status + tombol aksi
        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);

        statusLabel = new JLabel("Klik 'Ambil Foto' untuk mengambil gambar baru.", SwingConstants.CENTER);
        statusLabel.setFont(UiTheme.FONT_SMALL);
        statusLabel.setForeground(UiTheme.DARK_MUTED);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);

        UiTheme.OutlineButton cancelBtn = new UiTheme.OutlineButton(
                "Batal", UiTheme.DARK_MUTED, UiTheme.DARK_FIELD, UiTheme.DARK_CARD_HOVER, UiTheme.DARK_CARD_BORDER, 14
        );
        cancelBtn.addActionListener(e -> dispose());

        UiTheme.OutlineButton captureBtn = new UiTheme.OutlineButton(
                "Ambil Foto", UiTheme.ACCENT_CYAN, UiTheme.DARK_CARD, UiTheme.DARK_CARD_HOVER, UiTheme.DARK_CARD_BORDER, 14
        );
        captureBtn.addActionListener(e -> triggerCapture());

        sendBtn = new UiTheme.RoundedButton("Kirim Foto", 14);
        sendBtn.setEnabled(false);
        sendBtn.addActionListener(e -> {
            if (capturedImage != null) {
                dispose();
                onSendPhoto.accept(capturedImage);
            }
        });

        btnRow.add(cancelBtn);
        btnRow.add(captureBtn);
        btnRow.add(sendBtn);

        bottom.add(statusLabel, BorderLayout.NORTH);
        bottom.add(btnRow, BorderLayout.SOUTH);
        root.add(bottom, BorderLayout.SOUTH);

        setContentPane(root);
        pack();
        setLocationRelativeTo(owner);

        // Ambil 1 frame awal otomatis saat dialog dibuka
        triggerCapture();
    }

    private void triggerCapture() {
        statusLabel.setText("Mengambil gambar...");
        sendBtn.setEnabled(false);
        boolean tryWebcam = webcamCheck.isSelected();

        new Thread(() -> {
            BufferedImage img = null;
            String sourceUsed;
            if (tryWebcam) {
                img = CameraService.captureWebcamFrame();
                if (img != null) {
                    String dev = CameraService.getLastDeviceName();
                    sourceUsed = (dev != null && !dev.isEmpty())
                            ? "Foto diambil dari Webcam (" + dev + ")."
                            : "Foto diambil dari Webcam.";
                } else {
                    String err = CameraService.getLastError();
                    img = CameraService.captureScreenFrame();
                    if (err != null && !err.isEmpty()) {
                        String shortErr = err.length() > 55 ? err.substring(0, 52) + "..." : err;
                        sourceUsed = "Webcam gagal (" + shortErr + ") — memakai Layar.";
                    } else {
                        sourceUsed = "Webcam tidak tersedia/dipakai — menggunakan Tangkap Layar.";
                    }
                }
            } else {
                img = CameraService.captureScreenFrame();
                sourceUsed = "Foto diambil dari Tangkap Layar.";
            }

            final BufferedImage finalImg = img;
            final String finalMsg = sourceUsed;
            SwingUtilities.invokeLater(() -> {
                capturedImage = finalImg;
                if (finalImg != null) {
                    double scale = Math.min(360.0 / finalImg.getWidth(), 225.0 / finalImg.getHeight());
                    int dw = Math.max(1, (int) Math.round(finalImg.getWidth() * scale));
                    int dh = Math.max(1, (int) Math.round(finalImg.getHeight() * scale));
                    Image scaled = finalImg.getScaledInstance(dw, dh, Image.SCALE_SMOOTH);
                    previewLabel.setText("");
                    previewLabel.setIcon(new ImageIcon(scaled));
                    sendBtn.setEnabled(true);
                }
                statusLabel.setText(finalMsg);
            });
        }, "ZYNC-PhotoGrab").start();
    }
}
