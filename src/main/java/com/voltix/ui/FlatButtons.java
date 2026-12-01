package com.voltix.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Flat, rounded, hover-aware buttons used across the toolbar and panels. */
final class FlatButtons {
    private FlatButtons() {}

    private static void paintBg(Graphics2D g, AbstractButton b, boolean hover, boolean primary) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color bg = null;
        if (primary) {
            bg = !b.isEnabled() ? new Color(0xB9C9EE) : b.getModel().isPressed() ? Theme.ACCENT_DARK : hover ? new Color(0x4A82F0) : Theme.ACCENT;
        } else if (b.isSelected()) bg = Theme.ACCENT_SOFT;
        else if (b.isEnabled() && b.getModel().isPressed()) bg = new Color(0xDDE2EA);
        else if (b.isEnabled() && hover) bg = Theme.HOVER;
        if (bg != null) { g.setColor(bg); g.fillRoundRect(0, 0, b.getWidth(), b.getHeight(), 10, 10); }
    }

    private static final class Btn extends JButton {
        boolean hover; final boolean primary;
        Btn(boolean primary) {
            this.primary = primary;
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false); setFocusable(false);
            setFont(primary ? Theme.UI_BOLD : Theme.UI);
            setBorder(new EmptyBorder(6, primary ? 12 : 8, 6, primary ? 14 : 8));
            setIconTextGap(6);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setForeground(primary ? Color.WHITE : Theme.INK);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); paintBg(g2, this, hover, primary); g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class Tgl extends JToggleButton {
        boolean hover;
        Tgl() {
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false); setFocusable(false);
            setFont(Theme.UI); setBorder(new EmptyBorder(6, 8, 6, 8)); setIconTextGap(6);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); paintBg(g2, this, hover, false); g2.dispose();
            super.paintComponent(g);
        }
    }

    static JButton icon(Icon icon, String tip, Runnable r) {
        JButton b = new Btn(false);
        b.setIcon(icon); b.setToolTipText(tip);
        b.addActionListener(e -> r.run());
        return b;
    }

    static JButton text(String text, Icon icon, String tip, Runnable r) {
        JButton b = new Btn(false);
        b.setText(text); b.setIcon(icon); b.setToolTipText(tip);
        b.addActionListener(e -> r.run());
        return b;
    }

    static JButton primary(String text, Icon icon, String tip, Runnable r) {
        JButton b = new Btn(true);
        b.setText(text); b.setIcon(icon); b.setToolTipText(tip);
        b.addActionListener(e -> r.run());
        return b;
    }

    static JToggleButton toggle(Icon icon, String text, String tip, Runnable r) {
        JToggleButton b = new Tgl();
        b.setIcon(icon); b.setText(text); b.setToolTipText(tip);
        b.addActionListener(e -> r.run());
        return b;
    }
}
