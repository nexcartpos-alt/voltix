package com.voltix.ui;

import com.voltix.model.ComponentType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

/**
 * Left-hand component library: searchable, scrollable, grouped by category.
 * Drag a part onto the canvas to place it; a plain click arms it for click-to-place.
 */
final class ComponentPalette extends JPanel {
    private record Item(JToggleButton button, ComponentType type) {}

    private final Map<JLabel, List<Item>> sections = new LinkedHashMap<>();

    /** Rounded hover/selected background, flat otherwise. */
    private static final class PaletteButton extends JToggleButton {
        boolean hover;
        PaletteButton() {
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false);
            setHorizontalAlignment(SwingConstants.LEFT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (isSelected() || hover) {
                g2.setColor(isSelected() ? Theme.ACCENT_SOFT : Theme.HOVER);
                g2.fillRoundRect(6, 1, getWidth() - 12, getHeight() - 2, 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    ComponentPalette(CircuitCanvas canvas) {
        setLayout(new BorderLayout());
        setBackground(Theme.PANEL);
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER));
        setPreferredSize(new Dimension(240, 100));

        JTextField search = new JTextField();
        search.setToolTipText("Search components (name or category)");
        search.setFont(Theme.UI);
        search.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1, true), new EmptyBorder(6, 8, 6, 8)));
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(14, 12, 6, 12));
        JLabel title = new JLabel("COMPONENTS");
        title.setFont(Theme.HEADER);
        title.setForeground(Theme.LABEL);
        JLabel hint = new JLabel("Drag a part onto the canvas");
        hint.setFont(Theme.UI.deriveFont(11f));
        hint.setForeground(Theme.LABEL);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(title); titles.add(hint);
        top.add(titles, BorderLayout.NORTH);
        top.add(search, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setOpaque(false);

        ButtonGroup group = new ButtonGroup();
        JToggleButton none = new JToggleButton();
        group.add(none);

        Map<String, List<ComponentType>> byCat = new LinkedHashMap<>();
        for (ComponentType t : ComponentType.values()) byCat.computeIfAbsent(t.category(), k -> new ArrayList<>()).add(t);

        for (var e : byCat.entrySet()) {
            JLabel h = new JLabel(e.getKey().toUpperCase());
            h.setFont(Theme.HEADER);
            h.setForeground(Theme.LABEL);
            h.setBorder(new EmptyBorder(14, 16, 4, 0));
            h.setAlignmentX(LEFT_ALIGNMENT);
            list.add(h);
            List<Item> items = new ArrayList<>();
            for (ComponentType t : e.getValue()) {
                JToggleButton b = new PaletteButton();
                String extra = t.simulated() ? "" : " <font size='2' color='#9AA5B8'>· no model</font>";
                b.setText("<html>" + t.displayName() + extra + "</html>");
                b.setIcon(icon(t));
                b.setIconTextGap(10);
                b.setFont(Theme.UI);
                b.setForeground(Theme.INK);
                b.setBorder(new EmptyBorder(3, 16, 3, 8));
                b.setAlignmentX(LEFT_ALIGNMENT);
                b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
                b.setToolTipText(t.simulated() ? t.displayName() + " (simulated)" : t.displayName() + ": schematic only, no simulation model yet");
                b.addActionListener(ev -> canvas.setTool(CircuitCanvas.Tool.PLACE, t));
                MouseAdapter dnd = new MouseAdapter() {
                    Point press; boolean dragging;
                    @Override public void mousePressed(MouseEvent ev) { press = ev.getPoint(); dragging = false; }
                    @Override public void mouseDragged(MouseEvent ev) {
                        if (press == null) return;
                        if (!dragging && press.distance(ev.getPoint()) > 6) dragging = true;
                        if (dragging) canvas.paletteDragMove(t, SwingUtilities.convertPoint(b, ev.getPoint(), canvas));
                    }
                    @Override public void mouseReleased(MouseEvent ev) {
                        if (dragging) {
                            canvas.paletteDragEnd(t, SwingUtilities.convertPoint(b, ev.getPoint(), canvas));
                            group.setSelected(none.getModel(), true);
                        }
                        dragging = false; press = null;
                    }
                };
                b.addMouseListener(dnd);
                b.addMouseMotionListener(dnd);
                group.add(b);
                list.add(b);
                items.add(new Item(b, t));
            }
            sections.put(h, items);
        }

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(list, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(holder, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.PANEL);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);

        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filter(search.getText()); }
            public void removeUpdate(DocumentEvent e) { filter(search.getText()); }
            public void changedUpdate(DocumentEvent e) { filter(search.getText()); }
        });
        canvas.addToolListener(() -> { if (canvas.tool() != CircuitCanvas.Tool.PLACE) group.setSelected(none.getModel(), true); });
    }

    private void filter(String q) {
        String s = q.trim().toLowerCase(Locale.ROOT);
        for (var e : sections.entrySet()) {
            boolean any = false;
            for (Item it : e.getValue()) {
                boolean match = s.isEmpty() || it.type().displayName().toLowerCase(Locale.ROOT).contains(s)
                        || it.type().category().toLowerCase(Locale.ROOT).contains(s);
                it.button().setVisible(match);
                any |= match;
            }
            e.getKey().setVisible(any);
        }
        revalidate();
        repaint();
    }

    private static Icon icon(ComponentType t) {
        BufferedImage img = new BufferedImage(44, 26, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        double[] b = t.bounds();
        double s = Math.min(40 / (b[2] - b[0]), 22 / (b[3] - b[1]));
        g.translate(22 - (b[0] + b[2]) / 2 * s, 13 - (b[1] + b[3]) / 2 * s);
        g.scale(s, s);
        g.setStroke(new BasicStroke((float) (1.5 / s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        SymbolPainter.paint(g, t, Theme.INK, 0, -s); // negative = icon mode
        g.dispose();
        return new ImageIcon(img);
    }
}
