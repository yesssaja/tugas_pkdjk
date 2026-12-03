package com.p2pchat.view.theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.nio.file.Files;

/**
 * Palet warna & komponen Swing kustom bertema Soft Pink (Dark Mode & Light Mode) untuk ZYNC.
 */
public class UiTheme {

    public static boolean isDarkMode = true;

    // Warna Utama Soft Pink (dinamis sesuai Dark / Light Mode)
    public static Color ORANGE_DEEP = new Color(0x9D, 0x3D, 0x67);
    public static Color ORANGE_DARK = new Color(0xC4, 0x5B, 0x8A);
    public static Color ORANGE = new Color(0xE8, 0x79, 0xA9);
    public static Color ORANGE_BRIGHT = new Color(0xF2, 0x99, 0xBF);
    public static Color ORANGE_SOFT = new Color(0xF7, 0xBE, 0xD6);
    public static Color BUBBLE_START = new Color(0xFC, 0xE7, 0xF3);
    public static Color BUBBLE_END = new Color(0xFB, 0xCF, 0xE8);
    public static Color BG_CHAT = new Color(0x1F, 0x18, 0x1D);
    public static Color BG_SURFACE = new Color(0x1F, 0x18, 0x1D);
    public static Color BG_ITEM = new Color(0x2B, 0x22, 0x28);
    public static Color BORDER_WARM = new Color(0x4A, 0x38, 0x44);
    public static final Color WHITE = Color.WHITE;
    public static Color TEXT_MAIN = new Color(0xFA, 0xF0, 0xF5);
    public static Color TEXT_MUTED = new Color(0xC9, 0xAE, 0xBD);
    public static final Color ONLINE_GREEN = new Color(0x22, 0xC5, 0x5E);
    public static final Color WARN_AMBER = new Color(0xFB, 0xBF, 0x24);
    public static Color ERROR_BG = new Color(0x4C, 0x1D, 0x2B);
    public static Color ERROR_FG = new Color(0xFB, 0x85, 0x9B);

    // Palet Permukaan & Aksen (dinamis Dark / Light)
    public static Color DARK_BG = new Color(0x1F, 0x18, 0x1D);
    public static Color DARK_BG_TOP = new Color(0x2B, 0x20, 0x28);
    public static Color DARK_CARD = new Color(0x2B, 0x22, 0x28);
    public static Color DARK_CARD_HOVER = new Color(0x3B, 0x2E, 0x37);
    public static Color DARK_CARD_BORDER = new Color(0x4A, 0x38, 0x44);
    public static Color DARK_FIELD = new Color(0x23, 0x1B, 0x21);
    public static Color DARK_TEXT = new Color(0xFA, 0xF0, 0xF5);
    public static Color DARK_MUTED = new Color(0xC9, 0xAE, 0xBD);
    public static Color NOTIF_BAR_BG = new Color(0x44, 0x24, 0x36);
    public static Color ACCENT_GREEN = new Color(0xE8, 0x79, 0xA9);      // Soft Pink (Host)
    public static Color ACCENT_GREEN_DARK = new Color(0xC4, 0x5B, 0x8A);
    public static Color ACCENT_INDIGO = new Color(0xEE, 0x85, 0x9A);     // Soft Coral-Rose (Join)
    public static Color ACCENT_INDIGO_DARK = new Color(0xBA, 0x53, 0x6B);
    public static Color ACCENT_CYAN = new Color(0xF5, 0xB8, 0xD1);       // Soft Blush Accent

    static {
        setDarkMode(true);
    }

    public static void setDarkMode(boolean dark) {
        isDarkMode = dark;
        if (dark) {
            ORANGE_DEEP = new Color(0x9D, 0x3D, 0x67);
            ORANGE_DARK = new Color(0xC4, 0x5B, 0x8A);
            ORANGE = new Color(0xE8, 0x79, 0xA9);
            ORANGE_BRIGHT = new Color(0xF2, 0x99, 0xBF);
            ORANGE_SOFT = new Color(0xF7, 0xBE, 0xD6);

            DARK_BG = new Color(0x1F, 0x18, 0x1D);
            DARK_BG_TOP = new Color(0x2B, 0x20, 0x28);
            DARK_CARD = new Color(0x2B, 0x22, 0x28);
            DARK_CARD_HOVER = new Color(0x3B, 0x2E, 0x37);
            DARK_CARD_BORDER = new Color(0x4A, 0x38, 0x44);
            DARK_FIELD = new Color(0x23, 0x1B, 0x21);
            DARK_TEXT = new Color(0xFA, 0xF0, 0xF5);
            DARK_MUTED = new Color(0xC9, 0xAE, 0xBD);
            NOTIF_BAR_BG = new Color(0x44, 0x24, 0x36);

            ACCENT_GREEN = new Color(0xE8, 0x79, 0xA9);
            ACCENT_GREEN_DARK = new Color(0xC4, 0x5B, 0x8A);
            ACCENT_INDIGO = new Color(0xEE, 0x85, 0x9A);
            ACCENT_INDIGO_DARK = new Color(0xBA, 0x53, 0x6B);
            ACCENT_CYAN = new Color(0xF5, 0xB8, 0xD1);

            ERROR_BG = new Color(0x4C, 0x1D, 0x2B);
            ERROR_FG = new Color(0xFB, 0x85, 0x9B);
        } else {
            ORANGE_DEEP = new Color(0xC9, 0x5D, 0x89);
            ORANGE_DARK = new Color(0xDC, 0x73, 0x9E);
            ORANGE = new Color(0xF0, 0x8C, 0xB3);
            ORANGE_BRIGHT = new Color(0xF6, 0xA8, 0xC6);
            ORANGE_SOFT = new Color(0xF9, 0xC6, 0xDA);

            DARK_BG = new Color(0xFF, 0xF7, 0xFA);
            DARK_BG_TOP = new Color(0xFF, 0xEB, 0xF2);
            DARK_CARD = Color.WHITE;
            DARK_CARD_HOVER = new Color(0xFC, 0xE8, 0xF0);
            DARK_CARD_BORDER = new Color(0xF2, 0xCE, 0xDD);
            DARK_FIELD = new Color(0xFF, 0xFA, 0xFC);
            DARK_TEXT = new Color(0x3D, 0x23, 0x31);
            DARK_MUTED = new Color(0x8F, 0x6A, 0x7D);
            NOTIF_BAR_BG = new Color(0xFC, 0xE7, 0xF0);

            ACCENT_GREEN = new Color(0xEC, 0x7F, 0xA9);
            ACCENT_GREEN_DARK = new Color(0xD4, 0x61, 0x8E);
            ACCENT_INDIGO = new Color(0xF0, 0x8A, 0x9D);
            ACCENT_INDIGO_DARK = new Color(0xC9, 0x5F, 0x76);
            ACCENT_CYAN = new Color(0xB8, 0x4B, 0x78);

            ERROR_BG = new Color(0xFE, 0xE2, 0xE8);
            ERROR_FG = new Color(0xBE, 0x12, 0x3C);
        }
        BG_CHAT = DARK_BG;
        BG_SURFACE = DARK_BG;
        BG_ITEM = DARK_CARD;
        BORDER_WARM = DARK_CARD_BORDER;
        TEXT_MAIN = DARK_TEXT;
        TEXT_MUTED = DARK_MUTED;
    }

    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_EMOJI_BODY = new Font("Segoe UI Emoji", Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_SMALL_BOLD = new Font("Segoe UI", Font.BOLD, 11);

    public static void playBeep() {
        try { Toolkit.getDefaultToolkit().beep(); } catch (Exception ignored) {}
    }

    public static class GradientHeaderPanel extends JPanel {
        public GradientHeaderPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
            setBorder(new EmptyBorder(12, 14, 12, 14));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            GradientPaint gp = new GradientPaint(0, 0, ORANGE_DEEP, getWidth(), getHeight(), ORANGE);
            g2.setPaint(gp);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class RoundedPanel extends JPanel {
        private final int radius;
        private Color bgColor;
        private Color borderColor;

        public RoundedPanel(int radius, Color bgColor, Color borderColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        public void setBgColor(Color bgColor) {
            this.bgColor = bgColor;
            repaint();
        }

        public void setColors(Color bgColor, Color borderColor) {
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape round = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (bgColor != null) {
                g2.setColor(bgColor);
                g2.fill(round);
            }
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.draw(round);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class AvatarBadge extends JComponent {
        private final String label;
        private final int size;

        public AvatarBadge(String label, int size) {
            this.label = label;
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, BG_ITEM, size, size, BUBBLE_START));
            g2.fillOval(1, 1, size - 2, size - 2);
            g2.setColor(new Color(255, 255, 255, 160));
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval(1, 1, size - 3, size - 3);

            g2.setColor(ORANGE_DARK);
            g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(14, size / 2)));
            FontMetrics fm = g2.getFontMetrics();
            int tx = (size - fm.stringWidth(label)) / 2;
            int ty = (size - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(label, tx, ty);
            g2.dispose();
        }
    }

    public static class RoundedButton extends JButton {
        private final int radius;
        private Color startColor = ORANGE_BRIGHT;
        private Color endColor = ORANGE_DARK;
        private boolean customGradient = false;
        private boolean hovered = false;

        public RoundedButton(String text, int radius) {
            super(text);
            this.radius = radius;
            setFont(FONT_SMALL_BOLD);
            setForeground(WHITE);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(8, 14, 8, 14));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        public void setGradient(Color start, Color end) {
            this.startColor = start;
            this.endColor = end;
            this.customGradient = true;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c1 = isEnabled() ? (hovered ? ORANGE_BRIGHT : ORANGE) : new Color(0xD6, 0xD3, 0xD1);
            Color c2 = isEnabled() ? (hovered ? ORANGE : ORANGE_DARK) : new Color(0xA8, 0xA2, 0x9E);
            if (customGradient) {
                c1 = isEnabled() ? (hovered ? startColor.brighter() : startColor) : new Color(0xD6, 0xD3, 0xD1);
                c2 = isEnabled() ? (hovered ? endColor.brighter() : endColor) : new Color(0xA8, 0xA2, 0x9E);
            }
            g2.setPaint(new GradientPaint(0, 0, c1, getWidth(), getHeight(), c2));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class OutlineButton extends JButton {
        private final int radius;
        private final Color bgNormal;
        private final Color bgHover;
        private final Color borderColor;
        private boolean hovered = false;

        public OutlineButton(String text, Color fg, Color bgNormal, Color bgHover, Color borderColor, int radius) {
            super(text);
            this.bgNormal = bgNormal;
            this.bgHover = bgHover;
            this.borderColor = borderColor;
            this.radius = radius;
            setFont(FONT_SMALL_BOLD);
            setForeground(fg);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(5, 10, 5, 10));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(hovered ? bgHover : bgNormal);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class RoundedTextField extends JTextField {
        private final String placeholder;
        private final int radius;

        public RoundedTextField(String placeholder, int radius) {
            this.placeholder = placeholder;
            this.radius = radius;
            setOpaque(false);
            setFont(FONT_BODY);
            setForeground(TEXT_MAIN);
            setCaretColor(ORANGE_DARK);
            setBorder(new EmptyBorder(7, 12, 7, 12));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isEnabled() ? WHITE : new Color(0xF5, 0xF5, 0xF4));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.setColor(isFocusOwner() ? ORANGE_BRIGHT : BORDER_WARM);
            g2.setStroke(new BasicStroke(isFocusOwner() ? 1.5f : 1f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);

            if (getText().isEmpty() && placeholder != null && !placeholder.isEmpty()) {
                Graphics2D g3 = (Graphics2D) g.create();
                g3.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g3.setColor(TEXT_MUTED);
                g3.setFont(getFont());
                Insets ins = getInsets();
                FontMetrics fm = g3.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g3.drawString(placeholder, ins.left, y);
                g3.dispose();
            }
        }
    }

    public static class ChatBubblePanel extends JPanel {
        private final boolean isSelf;

        public ChatBubblePanel(String sender, String ip, String text,
                               byte[] imageBytes, String imageName,
                               byte[] fileBytes, String fileName,
                               String time, boolean isSelf, boolean encrypted) {
            this.isSelf = isSelf;
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(8, 12, 7, 12));

            JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            header.setOpaque(false);
            JLabel senderLbl = new JLabel(sender);
            senderLbl.setFont(FONT_SMALL_BOLD);
            senderLbl.setForeground(isSelf ? WHITE : ACCENT_CYAN);
            JLabel ipLbl = new JLabel("(" + ip + ")");
            ipLbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            ipLbl.setForeground(isSelf ? BUBBLE_START : DARK_MUTED);
            header.add(senderLbl);
            header.add(ipLbl);
            header.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(header);

            if (imageBytes != null && imageBytes.length > 0) {
                try {
                    ImageIcon rawIcon = new ImageIcon(imageBytes);
                    int iw = rawIcon.getIconWidth();
                    int ih = rawIcon.getIconHeight();
                    int maxThumbW = 220;
                    int tw = Math.min(iw, maxThumbW);
                    int th = iw > 0 ? (int) Math.round((double) ih * tw / iw) : 120;
                    Image scaled = rawIcon.getImage().getScaledInstance(tw, Math.max(40, th), Image.SCALE_SMOOTH);
                    JLabel imgLbl = new JLabel(new ImageIcon(scaled));
                    imgLbl.setBorder(new EmptyBorder(6, 0, 4, 0));
                    imgLbl.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    imgLbl.setToolTipText("Klik untuk memperbesar: " + (imageName != null ? imageName : "Gambar"));
                    imgLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
                    imgLbl.addMouseListener(new MouseAdapter() {
                        @Override
                        public void mouseClicked(MouseEvent e) {
                            JOptionPane.showMessageDialog(
                                    ChatBubblePanel.this,
                                    new JLabel(rawIcon),
                                    imageName != null && !imageName.isEmpty() ? imageName : "Pratinjau Gambar",
                                    JOptionPane.PLAIN_MESSAGE
                            );
                        }
                    });
                    add(imgLbl);
                } catch (Exception ignored) {}
            }

            if (fileBytes != null && fileBytes.length > 0) {
                String safeName = (fileName == null || fileName.isEmpty()) ? "lampiran.bin" : fileName;
                RoundedPanel fileBox = new RoundedPanel(10,
                        isSelf ? new Color(0x83, 0x18, 0x43, 180) : DARK_FIELD,
                        isSelf ? ORANGE_SOFT : DARK_CARD_BORDER);
                fileBox.setLayout(new BorderLayout(10, 0));
                fileBox.setBorder(new EmptyBorder(7, 10, 7, 10));
                fileBox.setAlignmentX(Component.LEFT_ALIGNMENT);

                JPanel fMeta = new JPanel();
                fMeta.setOpaque(false);
                fMeta.setLayout(new BoxLayout(fMeta, BoxLayout.Y_AXIS));
                JLabel fNameLbl = new JLabel(safeName);
                fNameLbl.setFont(FONT_SMALL_BOLD);
                fNameLbl.setForeground(DARK_TEXT);
                JLabel fSizeLbl = new JLabel(formatFileSize(fileBytes.length) + " • E2EE File");
                fSizeLbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                fSizeLbl.setForeground(isSelf ? BUBBLE_END : DARK_MUTED);
                fMeta.add(fNameLbl);
                fMeta.add(fSizeLbl);

                OutlineButton dlBtn = new OutlineButton(
                        "Download", WHITE, ORANGE_DARK, ORANGE, ORANGE_SOFT, 12
                );
                dlBtn.addActionListener(e -> saveFileDialog(ChatBubblePanel.this, safeName, fileBytes));

                fileBox.add(fMeta, BorderLayout.CENTER);
                fileBox.add(dlBtn, BorderLayout.EAST);
                add(Box.createVerticalStrut(4));
                add(fileBox);
                add(Box.createVerticalStrut(4));
            }

            if (text != null && !text.isEmpty()) {
                JTextArea body = new JTextArea(text);
                body.setFont(FONT_EMOJI_BODY);
                body.setForeground(isSelf ? WHITE : DARK_TEXT);
                body.setOpaque(false);
                body.setEditable(false);
                body.setLineWrap(true);
                body.setWrapStyleWord(true);
                body.setBorder(new EmptyBorder(3, 0, 4, 0));
                body.setAlignmentX(Component.LEFT_ALIGNMENT);

                int maxWidth = 300;
                FontMetrics fm = body.getFontMetrics(FONT_EMOJI_BODY);
                int longest = 0;
                for (String line : text.split("\n")) {
                    longest = Math.max(longest, fm.stringWidth(line));
                }
                int prefW = Math.min(maxWidth, Math.max(115, longest + 16));
                body.setSize(new Dimension(prefW, Short.MAX_VALUE));
                body.setPreferredSize(new Dimension(prefW, body.getPreferredSize().height));
                add(body);
            }

            JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
            footer.setOpaque(false);
            String meta = (encrypted ? "E2EE • " : "") + time + (isSelf ? "  ✓✓" : "");
            JLabel metaLbl = new JLabel(meta);
            metaLbl.setFont(new Font("Segoe UI", isSelf ? Font.BOLD : Font.PLAIN, 10));
            metaLbl.setForeground(isSelf ? BUBBLE_START : DARK_MUTED);
            footer.add(metaLbl);
            footer.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(footer);
        }

        private static String formatFileSize(long bytes) {
            if (bytes < 1024) return bytes + " B";
            if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
            return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
        }

        private static void saveFileDialog(Component parent, String defaultName, byte[] data) {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Simpan File");
            chooser.setSelectedFile(new File(defaultName));
            if (chooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
                File dest = chooser.getSelectedFile();
                try {
                    Files.write(dest.toPath(), data);
                    JOptionPane.showMessageDialog(parent, "File berhasil disimpan ke:\n" + dest.getAbsolutePath(),
                            "Download Berhasil", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(parent, "Gagal menyimpan file: " + ex.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (isSelf) {
                g2.setPaint(new GradientPaint(0, 0, ORANGE_DARK, w, h, ORANGE));
            } else {
                g2.setColor(DARK_CARD);
            }
            g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
            g2.setColor(isSelf ? new Color(0xF9, 0xA8, 0xD4, 140) : DARK_CARD_BORDER);
            g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Tombol kembali hanya ikon panah (tanpa teks). */
    public static class BackIconButton extends JButton {
        private boolean hovered = false;

        public BackIconButton() {
            setPreferredSize(new Dimension(34, 34));
            setMinimumSize(new Dimension(34, 34));
            setMaximumSize(new Dimension(34, 34));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Kembali");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(hovered ? DARK_CARD_HOVER : DARK_CARD);
            g2.fillOval(1, 1, 32, 32);
            g2.setColor(DARK_CARD_BORDER);
            g2.drawOval(1, 1, 31, 31);

            g2.setColor(ACCENT_CYAN);
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(22, 17, 12, 17);
            g2.drawLine(17, 12, 12, 17);
            g2.drawLine(17, 22, 12, 17);
            g2.dispose();
        }
    }

    /** Tombol ikon kirim gambar (frame foto vektor). */
    public static class ImageIconButton extends JButton {
        private boolean hovered = false;

        public ImageIconButton() {
            setPreferredSize(new Dimension(36, 36));
            setMinimumSize(new Dimension(36, 36));
            setMaximumSize(new Dimension(36, 36));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Kirim Gambar (E2EE)");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(hovered ? DARK_CARD_HOVER : DARK_CARD);
            g2.fillOval(1, 1, 34, 34);
            g2.setColor(DARK_CARD_BORDER);
            g2.drawOval(1, 1, 33, 33);

            g2.setColor(ACCENT_CYAN);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawRoundRect(9, 11, 18, 14, 3, 3);
            g2.fillOval(12, 14, 3, 3);
            g2.drawLine(10, 23, 15, 18);
            g2.drawLine(15, 18, 19, 21);
            g2.drawLine(19, 21, 22, 17);
            g2.drawLine(22, 17, 26, 23);
            g2.dispose();
        }
    }

    /** Tombol ikon lampirkan file (dokumen vektor). */
    public static class FileIconButton extends JButton {
        private boolean hovered = false;

        public FileIconButton() {
            setPreferredSize(new Dimension(36, 36));
            setMinimumSize(new Dimension(36, 36));
            setMaximumSize(new Dimension(36, 36));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Kirim File (maks 5 MB, E2EE)");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(hovered ? DARK_CARD_HOVER : DARK_CARD);
            g2.fillOval(1, 1, 34, 34);
            g2.setColor(DARK_CARD_BORDER);
            g2.drawOval(1, 1, 33, 33);

            g2.setColor(ACCENT_CYAN);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            // Ikon dokumen + lipatan sudut
            g2.drawLine(12, 10, 20, 10);
            g2.drawLine(20, 10, 24, 14);
            g2.drawLine(24, 14, 24, 26);
            g2.drawLine(24, 26, 12, 26);
            g2.drawLine(12, 26, 12, 10);
            g2.drawLine(20, 10, 20, 14);
            g2.drawLine(20, 14, 24, 14);
            // Garis isi dokumen
            g2.drawLine(15, 18, 21, 18);
            g2.drawLine(15, 22, 21, 22);
            g2.dispose();
        }
    }

    /** Tombol ikon emot / emoji (smiley vektor). */
    public static class EmojiIconButton extends JButton {
        private boolean hovered = false;

        public EmojiIconButton() {
            setPreferredSize(new Dimension(36, 36));
            setMinimumSize(new Dimension(36, 36));
            setMaximumSize(new Dimension(36, 36));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Sisipkan Emot / Emoji");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(hovered ? DARK_CARD_HOVER : DARK_CARD);
            g2.fillOval(1, 1, 34, 34);
            g2.setColor(DARK_CARD_BORDER);
            g2.drawOval(1, 1, 33, 33);

            g2.setColor(ACCENT_CYAN);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawOval(10, 10, 16, 16);
            g2.fillOval(14, 15, 2, 2);
            g2.fillOval(20, 15, 2, 2);
            g2.drawArc(13, 16, 10, 7, 200, 140);
            g2.dispose();
        }
    }

    /** Tombol logo lonceng notifikasi (vektor Graphics2D) dengan badge angka merah. */
    public static class NotificationBellButton extends JButton {
        private int count = 0;
        private boolean hovered = false;

        public NotificationBellButton() {
            setPreferredSize(new Dimension(40, 40));
            setMinimumSize(new Dimension(40, 40));
            setMaximumSize(new Dimension(40, 40));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Notifikasi");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        public void setNotifCount(int count) {
            this.count = Math.max(0, count);
            setToolTipText(this.count > 0 ? "Notifikasi (" + this.count + " belum dibaca)" : "Tidak ada notifikasi baru");
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Lingkaran latar tombol
            g2.setColor(hovered ? new Color(255, 255, 255, 70) : new Color(255, 255, 255, 42));
            g2.fillOval(2, 4, 34, 34);
            g2.setColor(new Color(255, 255, 255, 95));
            g2.drawOval(2, 4, 34, 34);

            // Gambar ikon lonceng putih
            g2.setColor(WHITE);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            // Kubah lonceng
            g2.fillArc(12, 11, 14, 14, 0, 180);
            g2.fillRect(12, 18, 14, 6);
            // Bibir bawah lonceng
            g2.fillRoundRect(10, 23, 18, 3, 3, 3);
            // Bandul bawah lonceng
            g2.fillOval(17, 27, 4, 3);
            // Ujung atas lonceng
            g2.fillOval(18, 9, 2, 3);

            // Badge angka merah di pojok kanan atas jika count > 0
            if (count > 0) {
                String badgeText = count > 9 ? "9+" : String.valueOf(count);
                g2.setColor(new Color(0xEF, 0x44, 0x44));
                g2.fillOval(21, 1, 18, 18);
                g2.setColor(ORANGE_DARK);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawOval(21, 1, 18, 18);

                g2.setColor(WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                FontMetrics fm = g2.getFontMetrics();
                int tx = 21 + (18 - fm.stringWidth(badgeText)) / 2;
                int ty = 1 + (18 - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(badgeText, tx, ty);
            }

            g2.dispose();
        }
    }

    /** Logo vektor gelembung chat oranye-amber hangat untuk layar Dashboard awal. */
    public static class ChatLogoIcon extends JComponent {
        public ChatLogoIcon() {
            setPreferredSize(new Dimension(112, 84));
            setMinimumSize(new Dimension(112, 84));
            setMaximumSize(new Dimension(112, 84));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Glow pink lembut di belakang logo
            g2.setColor(new Color(0xEC, 0x48, 0x99, 42));
            g2.fillOval(8, 4, 96, 72);

            // Bubble kiri (rose tua ke vibrant pink)
            g2.setPaint(new GradientPaint(10, 10, ORANGE_DARK, 65, 65, ORANGE));
            g2.fillOval(12, 11, 56, 48);
            int[] lx = {20, 12, 32};
            int[] ly = {49, 67, 55};
            g2.fillPolygon(lx, ly, 3);

            // Bubble kanan (soft pink ke rose cerah)
            g2.setPaint(new GradientPaint(42, 8, ORANGE_SOFT, 96, 65, ACCENT_INDIGO));
            g2.fillOval(44, 11, 56, 48);
            int[] rx = {90, 100, 78};
            int[] ry = {49, 67, 55};
            g2.fillPolygon(rx, ry, 3);

            // Bubble tengah (pink cerah)
            g2.setPaint(new GradientPaint(30, 14, ORANGE_BRIGHT, 78, 56, ORANGE));
            g2.fillOval(29, 14, 54, 42);

            // Siluet 3 orang di dalam bubble
            g2.setColor(DARK_BG);
            g2.fillOval(51, 23, 10, 10);
            g2.fillArc(46, 33, 20, 16, 0, 180);
            g2.fillOval(40, 26, 8, 8);
            g2.fillArc(36, 35, 15, 13, 0, 180);
            g2.fillOval(64, 26, 8, 8);
            g2.fillArc(61, 35, 15, 13, 0, 180);

            g2.dispose();
        }
    }

    /** TextField adaptif (Dark/Light) untuk konfigurasi & chat ZYNC (mendukung emoji). */
    public static class DarkTextField extends JTextField {
        public DarkTextField(String text) {
            super(text);
            setOpaque(true);
            setFont(FONT_EMOJI_BODY);
            applyTheme();
        }

        public void applyTheme() {
            setBackground(DARK_FIELD);
            setForeground(DARK_TEXT);
            setCaretColor(ACCENT_CYAN);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(DARK_CARD_BORDER),
                    new EmptyBorder(7, 10, 7, 10)
            ));
        }
    }

    /** Tombol ikon ganti tema Dark / Light (Matahari / Bulan vektor). */
    public static class ThemeToggleButton extends JButton {
        private final boolean onHeader;
        private boolean hovered = false;

        public ThemeToggleButton(boolean onHeader) {
            this.onHeader = onHeader;
            setPreferredSize(new Dimension(36, 36));
            setMinimumSize(new Dimension(36, 36));
            setMaximumSize(new Dimension(36, 36));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Ganti Dark / Light Mode");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (onHeader) {
                g2.setColor(hovered ? new Color(255, 255, 255, 70) : new Color(255, 255, 255, 42));
                g2.fillOval(1, 1, 34, 34);
                g2.setColor(new Color(255, 255, 255, 95));
                g2.drawOval(1, 1, 33, 33);
                g2.setColor(WHITE);
            } else {
                g2.setColor(hovered ? DARK_CARD_HOVER : DARK_CARD);
                g2.fillOval(1, 1, 34, 34);
                g2.setColor(DARK_CARD_BORDER);
                g2.drawOval(1, 1, 33, 33);
                g2.setColor(ACCENT_CYAN);
            }

            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (isDarkMode) {
                // Saat Dark Mode: tampilkan ikon Matahari (klik untuk Light Mode)
                g2.fillOval(13, 13, 10, 10);
                g2.drawLine(18, 7, 18, 10);
                g2.drawLine(18, 26, 18, 29);
                g2.drawLine(7, 18, 10, 18);
                g2.drawLine(26, 18, 29, 18);
                g2.drawLine(10, 10, 12, 12);
                g2.drawLine(24, 24, 26, 26);
                g2.drawLine(26, 10, 24, 12);
                g2.drawLine(12, 24, 10, 26);
            } else {
                // Saat Light Mode: tampilkan ikon Bulan Sabit (klik untuk Dark Mode)
                g2.fillOval(11, 10, 14, 16);
                g2.setColor(onHeader ? ORANGE_DARK : (hovered ? DARK_CARD_HOVER : DARK_CARD));
                g2.fillOval(16, 9, 12, 14);
            }
            g2.dispose();
        }
    }

    /** Tombol ikon Mikrofon untuk Voice Chat (VChat) real-time. */
    public static class VoiceIconButton extends JButton {
        private boolean active = false;
        private boolean hovered = false;

        public VoiceIconButton() {
            setPreferredSize(new Dimension(34, 34));
            setMinimumSize(new Dimension(34, 34));
            setMaximumSize(new Dimension(34, 34));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Aktifkan Voice Chat (VChat)");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        public void setActive(boolean active) {
            this.active = active;
            setToolTipText(active ? "Matikan Voice Chat (VChat Aktif)" : "Aktifkan Voice Chat (VChat)");
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (active) {
                g2.setColor(hovered ? ONLINE_GREEN.brighter() : ONLINE_GREEN);
                g2.fillOval(1, 1, 32, 32);
                g2.setColor(WHITE);
            } else {
                g2.setColor(hovered ? DARK_CARD_HOVER : DARK_FIELD);
                g2.fillOval(1, 1, 32, 32);
                g2.setColor(DARK_CARD_BORDER);
                g2.drawOval(1, 1, 31, 31);
                g2.setColor(ACCENT_CYAN);
            }

            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            // Kapsul mikrofon
            g2.fillRoundRect(14, 8, 6, 11, 5, 5);
            // Lengkungan holder
            g2.drawArc(11, 12, 12, 10, 180, 180);
            // Tiang & kaki
            g2.drawLine(17, 22, 17, 26);
            g2.drawLine(13, 26, 21, 26);
            g2.dispose();
        }
    }

    /** Tombol ikon Kamera Foto (untuk Ambil Foto). */
    public static class CameraIconButton extends JButton {
        private boolean hovered = false;

        public CameraIconButton() {
            setPreferredSize(new Dimension(36, 36));
            setMinimumSize(new Dimension(36, 36));
            setMaximumSize(new Dimension(36, 36));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Ambil Foto (Kamera / Layar)");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(hovered ? DARK_CARD_HOVER : DARK_CARD);
            g2.fillOval(1, 1, 34, 34);
            g2.setColor(DARK_CARD_BORDER);
            g2.drawOval(1, 1, 33, 33);

            g2.setColor(ACCENT_CYAN);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawRoundRect(9, 13, 18, 12, 3, 3);
            g2.drawLine(14, 13, 15, 10);
            g2.drawLine(15, 10, 21, 10);
            g2.drawLine(21, 10, 22, 13);
            g2.drawOval(15, 16, 6, 6);
            g2.dispose();
        }
    }

    /** Tombol ikon Telfon (Voice Call). */
    public static class CallIconButton extends JButton {
        private boolean hovered = false;

        public CallIconButton() {
            setPreferredSize(new Dimension(34, 34));
            setMinimumSize(new Dimension(34, 34));
            setMaximumSize(new Dimension(34, 34));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Telfon (Voice Call E2EE)");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(hovered ? DARK_CARD_HOVER : DARK_FIELD);
            g2.fillOval(1, 1, 32, 32);
            g2.setColor(DARK_CARD_BORDER);
            g2.drawOval(1, 1, 31, 31);

            g2.setColor(ACCENT_CYAN);
            g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawArc(10, 10, 14, 14, 155, 110);
            g2.fillOval(9, 10, 5, 5);
            g2.fillOval(20, 19, 5, 5);
            g2.dispose();
        }
    }

    /** Tombol ikon Video Call (VC). */
    public static class VideoCallIconButton extends JButton {
        private boolean hovered = false;

        public VideoCallIconButton() {
            setPreferredSize(new Dimension(34, 34));
            setMinimumSize(new Dimension(34, 34));
            setMaximumSize(new Dimension(34, 34));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Video Call (VC E2EE)");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(hovered ? DARK_CARD_HOVER : DARK_FIELD);
            g2.fillOval(1, 1, 32, 32);
            g2.setColor(DARK_CARD_BORDER);
            g2.drawOval(1, 1, 31, 31);

            g2.setColor(ACCENT_CYAN);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawRoundRect(8, 12, 13, 10, 3, 3);
            int[] x = {21, 26, 26};
            int[] y = {17, 13, 21};
            g2.drawPolygon(x, y, 3);
            g2.dispose();
        }
    }
}
