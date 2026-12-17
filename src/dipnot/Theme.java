package dipnot;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.text.JTextComponent;

/** Koyu zemin, tek turkuaz vurgu: web sürümüyle aynı renkler. */
final class Theme {
    private Theme() {}

    static final Color BG = new Color(0x04, 0x05, 0x07);
    static final Color PANEL = new Color(0x0b, 0x0d, 0x10);
    static final Color FG = new Color(0xbf, 0xbf, 0xbf);
    static final Color STRONG = new Color(0xec, 0xec, 0xec);
    static final Color ACCENT = new Color(0x19, 0xd9, 0xc8);
    static final Color LINE = new Color(0x3a, 0x3d, 0x40);
    static final Color DANGER = new Color(0xff, 0x7a, 0x6b);

    static Font font(float size, int style) {
        return new Font("Segoe UI", style, 1).deriveFont(style, size);
    }

    static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // varsayılan görünüm kalır
        }
        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.background", BG);
        UIManager.put("OptionPane.messageForeground", STRONG);
        UIManager.put("OptionPane.messageFont", font(14, Font.PLAIN));
        UIManager.put("OptionPane.buttonFont", font(13, Font.PLAIN));
        UIManager.put("Button.background", BG);
        UIManager.put("Button.foreground", ACCENT);
        UIManager.put("Button.select", PANEL);
        UIManager.put("Label.foreground", FG);
        UIManager.put("ScrollBar.background", BG);
        UIManager.put("ScrollBar.thumb", LINE);
        UIManager.put("ScrollBar.thumbShadow", LINE);
        UIManager.put("ScrollBar.thumbHighlight", LINE);
        UIManager.put("ScrollBar.track", BG);
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("List.background", PANEL);
        UIManager.put("List.foreground", FG);
        UIManager.put("List.selectionBackground", ACCENT);
        UIManager.put("List.selectionForeground", BG);
        UIManager.put("ComboBox.background", PANEL);
        UIManager.put("ComboBox.foreground", STRONG);
        UIManager.put("ComboBox.selectionBackground", ACCENT);
        UIManager.put("ComboBox.selectionForeground", BG);
        UIManager.put("Spinner.background", PANEL);
        UIManager.put("Spinner.foreground", STRONG);
        UIManager.put("FormattedTextField.background", PANEL);
        UIManager.put("FormattedTextField.foreground", STRONG);
        UIManager.put("TextField.background", PANEL);
        UIManager.put("TextField.foreground", STRONG);
        UIManager.put("PasswordField.background", PANEL);
        UIManager.put("PasswordField.foreground", STRONG);
        UIManager.put("TextArea.background", PANEL);
        UIManager.put("TextArea.foreground", STRONG);
        UIManager.put("ToolTip.background", PANEL);
        UIManager.put("ToolTip.foreground", STRONG);
    }

    static Border line() {
        return BorderFactory.createLineBorder(LINE);
    }

    static Border padded(int v, int h) {
        return BorderFactory.createEmptyBorder(v, h, v, h);
    }

    static void field(JTextComponent c) {
        c.setBackground(PANEL);
        c.setForeground(STRONG);
        c.setCaretColor(ACCENT);
        c.setSelectionColor(ACCENT);
        c.setSelectedTextColor(BG);
        c.setFont(font(14, Font.PLAIN));
        c.setBorder(BorderFactory.createCompoundBorder(line(), padded(6, 8)));
    }

    static JLabel label(String text, boolean accent) {
        JLabel l = new JLabel("[" + text.toUpperCase() + "]");
        l.setForeground(accent ? ACCENT : FG);
        l.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        return l;
    }

    static JScrollPane scroll(Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(line());
        sp.getViewport().setBackground(c.getBackground());
        sp.getVerticalScrollBar().setUnitIncrement(18);
        return sp;
    }

    private static boolean cssDone;

    /** HTML gösteren, salt okunur panel (özet ve sohbet için). */
    static JEditorPane html() {
        JEditorPane p = new JEditorPane();
        p.setContentType("text/html");
        p.setEditable(false);
        p.setBackground(BG);
        p.setForeground(FG);
        p.setBorder(padded(10, 14));
        if (!cssDone) {
            cssDone = true;
            javax.swing.text.html.StyleSheet css = ((javax.swing.text.html.HTMLEditorKit) p.getEditorKit()).getStyleSheet();
            css.addRule("body { font-family: 'Segoe UI'; font-size: 13pt; color: #bfbfbf; }");
            css.addRule("a { color: #19d9c8; }");
            css.addRule("h2 { color: #ececec; font-size: 17pt; margin-top: 14px; margin-bottom: 4px; }");
            css.addRule("h1 { color: #ececec; font-size: 26pt; }");
        }
        return p;
    }

    static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("\n", "<br>");
    }

    /** Düz, kenarlıklı düğme. solid: turkuaz dolgu. */
    static final class Btn extends JButton {
        private boolean solid;
        private boolean danger;

        Btn(String text, boolean solid) {
            super(text);
            this.solid = solid;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setFont(font(13, Font.BOLD));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMargin(new java.awt.Insets(0, 0, 0, 0));
        }

        void setSolid(boolean v) {
            this.solid = v;
            repaint();
        }

        Btn danger() {
            this.danger = true;
            return this;
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(getText()) + 36, 36);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Color edge = danger ? DANGER : ACCENT;
            boolean on = isEnabled();
            boolean hover = on && getModel().isRollover();
            if (solid) {
                g2.setColor(on ? (hover ? ACCENT.brighter() : ACCENT) : LINE);
                g2.fillRect(0, 0, getWidth(), getHeight());
            } else {
                g2.setColor(hover ? PANEL : BG);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(on ? edge : LINE);
                g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
            }
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(!on ? FG.darker() : solid ? BG : edge);
            g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
