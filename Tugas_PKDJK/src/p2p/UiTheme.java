package p2p;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Palet warna & komponen Swing kustom bertema oranye hangat untuk Java P2P Chat.
 */
public class UiTheme {

    public static final Color ORANGE_DEEP = new Color(0x9A, 0x34, 0x12);
    public static final Color ORANGE_DARK = new Color(0xC2, 0x41, 0x0C);
    public static final Color ORANGE = new Color(0xEA, 0x58, 0x0C);
    public static final Color ORANGE_BRIGHT = new Color(0xF9, 0x73, 0x16);
    public static final Color ORANGE_SOFT = new Color(0xFB, 0x92, 0x3C);
    public static final Color BUBBLE_START = new Color(0xFF, 0xED, 0xD5);
    public static final Color BUBBLE_END = new Color(0xFE, 0xD7, 0xAA);
    public static final Color BG_CHAT = new Color(0xF5, 0xEF, 0xE6);
    public static final Color BG_SURFACE = new Color(0xFF, 0xFA, 0xF5);
    public static final Color BG_ITEM = new Color(0xFF, 0xF7, 0xED);
    public static final Color BORDER_WARM = new Color(0xFE, 0xD7, 0xAA);
    public static final Color WHITE = Color.WHITE;
    public static final Color TEXT_MAIN = new Color(0x1C, 0x19, 0x17);
    public static final Color TEXT_MUTED = new Color(0x78, 0x71, 0x6C);
    public static final Color ONLINE_GREEN = new Color(0x22, 0xC5, 0x5E);
    public static final Color WARN_AMBER = new Color(0xFB, 0xBF, 0x24);
    public static final Color ERROR_BG = new Color(0xFE, 0xE2, 0xE2);
    public static final Color ERROR_FG = new Color(0xB9, 0x1C, 0x1C);

    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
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

        public void setBgColor(Color bgColor) { this.bgColor = bgColor; repaint(); }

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
            GradientPaint gp = new GradientPaint(0, 0, BG_ITEM, size, size, BUBBLE_START);
            g2.setPaint(gp);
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
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c1 = isEnabled() ? (hovered ? startColor.brighter() : startColor) : new Color(0xD6, 0xD3, 0xD1);
            Color c2 = isEnabled() ? (hovered ? endColor.brighter() : endColor) : new Color(0xA8, 0xA2, 0x9E);
            GradientPaint gp = new GradientPaint(0, 0, c1, getWidth(), getHeight(), c2);
            g2.setPaint(gp);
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

        public ChatBubblePanel(String sender, String ip, String text, String time, boolean isSelf, boolean encrypted) {
            this.isSelf = isSelf;
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(8, 12, 7, 12));

            JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            header.setOpaque(false);
            JLabel senderLbl = new JLabel(sender);
            senderLbl.setFont(FONT_SMALL_BOLD);
            senderLbl.setForeground(isSelf ? ORANGE_DARK : ORANGE);
            JLabel ipLbl = new JLabel("(" + ip + ")");
            ipLbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            ipLbl.setForeground(TEXT_MUTED);
            header.add(senderLbl);
            header.add(ipLbl);
            header.setAlignmentX(Component.LEFT_ALIGNMENT);

            JTextArea body = new JTextArea(text);
            body.setFont(FONT_BODY);
            body.setForeground(TEXT_MAIN);
            body.setOpaque(false);
            body.setEditable(false);
            body.setLineWrap(true);
            body.setWrapStyleWord(true);
            body.setBorder(new EmptyBorder(3, 0, 4, 0));
            body.setAlignmentX(Component.LEFT_ALIGNMENT);

            int maxWidth = 290;
            FontMetrics fm = body.getFontMetrics(FONT_BODY);
            int longest = 0;
            for (String line : text.split("\n")) {
                longest = Math.max(longest, fm.stringWidth(line));
            }
            int prefW = Math.min(maxWidth, Math.max(120, longest + 14));
            body.setSize(new Dimension(prefW, Short.MAX_VALUE));
            body.setPreferredSize(new Dimension(prefW, body.getPreferredSize().height));

            JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
            footer.setOpaque(false);
            String meta = (encrypted ? "E2EE • " : "") + time + (isSelf ? "  ✓✓" : "");
            JLabel metaLbl = new JLabel(meta);
            metaLbl.setFont(new Font("Segoe UI", isSelf ? Font.BOLD : Font.PLAIN, 10));
            metaLbl.setForeground(isSelf ? ORANGE : TEXT_MUTED);
            footer.add(metaLbl);
            footer.setAlignmentX(Component.LEFT_ALIGNMENT);

            add(header);
            add(body);
            add(footer);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (isSelf) {
                g2.setPaint(new GradientPaint(0, 0, BUBBLE_START, w, h, BUBBLE_END));
            } else {
                g2.setColor(WHITE);
            }
            g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
            g2.setColor(isSelf ? new Color(0xFB, 0x92, 0x3C, 110) : new Color(0xFE, 0xD7, 0xAA, 150));
            g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
