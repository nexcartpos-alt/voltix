package com.voltix.ui;

import com.voltix.model.EngineeringValue;
import com.voltix.simulation.SimulationResult;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.List;

/** Plots the traces of a transient simulation. It only draws what the solver produced. */
final class WaveformPanel extends JPanel {
    private SimulationResult result;
    private final JPanel listPanel = new JPanel();
    private final Map<String, JCheckBox> boxes = new LinkedHashMap<>();
    private final Map<String, Color> colors = new HashMap<>();
    private final Plot plot = new Plot();

    WaveformPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.PANEL);

        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(Theme.PANEL);
        JScrollPane sp = new JScrollPane(listPanel, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(14);

        JLabel head = new JLabel("TRACES");
        head.setFont(Theme.HEADER);
        head.setForeground(Theme.LABEL);
        head.setBorder(new EmptyBorder(10, 12, 6, 0));
        JButton export = FlatButtons.text("Export CSV", Icons.export(), "Export the visible traces", this::exportCsv);

        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);
        left.setPreferredSize(new Dimension(200, 100));
        left.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER));
        left.add(head, BorderLayout.NORTH);
        left.add(sp, BorderLayout.CENTER);
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        foot.setOpaque(false);
        foot.add(export);
        left.add(foot, BorderLayout.SOUTH);

        add(left, BorderLayout.WEST);
        add(plot, BorderLayout.CENTER);
    }

    void clear() { setResult(null); }

    void setResult(SimulationResult r) {
        result = r;
        boxes.clear(); colors.clear(); listPanel.removeAll();
        if (r != null && r.status() == SimulationResult.Status.COMPLETED) {
            for (String name : r.traces().keySet()) {
                JCheckBox cb = new JCheckBox(name);
                cb.setFont(Theme.UI);
                cb.setOpaque(false);
                cb.setBorder(new EmptyBorder(2, 10, 2, 6));
                cb.setAlignmentX(LEFT_ALIGNMENT);
                cb.setIcon(swatch(null));
                cb.setSelectedIcon(swatch(null));
                cb.addActionListener(e -> toggle(name, cb.isSelected()));
                boxes.put(name, cb);
                listPanel.add(cb);
            }
            for (String d : r.defaultTraces()) { JCheckBox cb = boxes.get(d); if (cb != null) { cb.setSelected(true); toggle(d, true); } }
        }
        listPanel.revalidate(); listPanel.repaint(); plot.repaint();
    }

    private void toggle(String name, boolean on) {
        JCheckBox cb = boxes.get(name);
        if (on) {
            Color c = null;
            for (Color k : Theme.TRACE) if (!colors.containsValue(k)) { c = k; break; }
            if (c == null) c = Theme.TRACE[colors.size() % Theme.TRACE.length];
            colors.put(name, c);
            cb.setIcon(swatch(c)); cb.setSelectedIcon(swatch(c));
        } else {
            colors.remove(name);
            cb.setIcon(swatch(null)); cb.setSelectedIcon(swatch(null));
        }
        plot.repaint();
    }

    private static Icon swatch(Color c) {
        return new Icon() {
            public int getIconWidth() { return 16; }
            public int getIconHeight() { return 14; }
            public void paintIcon(java.awt.Component comp, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (c != null) { g.setColor(c); g.fillRoundRect(x + 1, y + 2, 12, 10, 4, 4); }
                else { g.setColor(Theme.GRID); g.drawRoundRect(x + 1, y + 2, 11, 9, 4, 4); }
                g.dispose();
            }
        };
    }

    private void exportCsv() {
        if (result == null || colors.isEmpty()) { JOptionPane.showMessageDialog(this, "Tick at least one trace to export."); return; }
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File("voltix-waveforms.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        List<String> names = new ArrayList<>();
        for (String k : result.traces().keySet()) if (colors.containsKey(k)) names.add(k);
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(fc.getSelectedFile().toPath(), StandardCharsets.UTF_8))) {
            w.print("time_s");
            for (String n : names) w.print("," + n.replace(",", ";"));
            w.println();
            double[] t = result.time();
            for (int i = 0; i < t.length; i++) {
                w.print(t[i]);
                for (String n : names) w.print("," + result.traces().get(n)[i]);
                w.println();
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not write file: " + ex.getMessage(), "Export failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static List<Double> niceTicks(double lo, double hi, int target) {
        double range = hi - lo;
        double rough = range / target;
        double mag = Math.pow(10, Math.floor(Math.log10(rough)));
        double norm = rough / mag;
        double step = (norm < 1.5 ? 1 : norm < 3 ? 2 : norm < 7 ? 5 : 10) * mag;
        List<Double> out = new ArrayList<>();
        for (double v = Math.ceil(lo / step) * step; v <= hi + step * 1e-9; v += step) out.add(Math.abs(v) < step * 1e-9 ? 0.0 : v);
        return out;
    }

    private final class Plot extends JPanel {
        private int hoverX = -1;
        Plot() {
            setBackground(Theme.PANEL);
            addMouseMotionListener(new MouseAdapter() { @Override public void mouseMoved(MouseEvent e) { hoverX = e.getX(); repaint(); } });
            addMouseListener(new MouseAdapter() { @Override public void mouseExited(MouseEvent e) { hoverX = -1; repaint(); } });
        }

        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int L = 64, R = 16, T = 14, B = 28;
            int pw = getWidth() - L - R, ph = getHeight() - T - B;
            if (result == null || result.time().length < 2 || pw < 40 || ph < 30) {
                g.setColor(Theme.LABEL); g.setFont(Theme.UI.deriveFont(13f));
                String m = result != null && result.status() != SimulationResult.Status.COMPLETED
                        ? "No waveform: the simulation did not complete." : "Run a simulation to see waveforms.";
                g.drawString(m, (getWidth() - g.getFontMetrics().stringWidth(m)) / 2, getHeight() / 2);
                g.dispose(); return;
            }
            double[] time = result.time();
            double tmax = time[time.length - 1];
            List<String> vis = new ArrayList<>();
            for (String k : result.traces().keySet()) if (colors.containsKey(k)) vis.add(k);

            double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
            for (String k : vis) for (double v : result.traces().get(k)) { lo = Math.min(lo, v); hi = Math.max(hi, v); }
            if (vis.isEmpty()) { lo = -1; hi = 1; }
            if (hi - lo < 1e-12) { lo -= 1; hi += 1; }
            double pad = (hi - lo) * 0.08; lo -= pad; hi += pad;

            g.setFont(Theme.UI.deriveFont(11f));
            FontMetrics fm = g.getFontMetrics();
            // grid + y labels
            for (double v : niceTicks(lo, hi, 5)) {
                double y = T + ph - (v - lo) / (hi - lo) * ph;
                g.setColor(v == 0 ? new Color(0xB8BFCC) : new Color(0xEBEEF2));
                g.draw(new Line2D.Double(L, y, L + pw, y));
                g.setColor(Theme.LABEL);
                String s = EngineeringValue.formatSi(v, "");
                g.drawString(s, L - 8 - fm.stringWidth(s), (float) (y + 4));
            }
            for (double v : niceTicks(0, tmax, 6)) {
                double x = L + v / tmax * pw;
                g.setColor(new Color(0xEBEEF2));
                g.draw(new Line2D.Double(x, T, x, T + ph));
                g.setColor(Theme.LABEL);
                String s = EngineeringValue.formatSi(v, "s");
                g.drawString(s, (float) (x - fm.stringWidth(s) / 2.0), T + ph + 17);
            }
            g.setColor(Theme.BORDER);
            g.draw(new Rectangle(L, T, pw, ph));

            // traces
            Shape oldClip = g.getClip();
            g.clipRect(L, T, pw + 1, ph + 1);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int n = time.length, step = Math.max(1, n / (pw * 2));
            for (String k : vis) {
                double[] y = result.traces().get(k);
                Path2D p = new Path2D.Double();
                for (int i = 0; i < n; i += step) {
                    double px = L + time[i] / tmax * pw, py = T + ph - (y[i] - lo) / (hi - lo) * ph;
                    if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
                }
                double pxl = L + pw, pyl = T + ph - (y[n - 1] - lo) / (hi - lo) * ph;
                p.lineTo(pxl, pyl);
                g.setColor(colors.get(k));
                g.draw(p);
            }
            g.setClip(oldClip);

            // hover cursor
            if (hoverX >= L && hoverX <= L + pw && !vis.isEmpty()) {
                int idx = (int) Math.round((hoverX - L) / (double) pw * (n - 1));
                idx = Math.max(0, Math.min(n - 1, idx));
                double cx = L + time[idx] / tmax * pw;
                g.setColor(new Color(0x9AA5B8));
                g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, new float[]{4f, 4f}, 0f));
                g.draw(new Line2D.Double(cx, T, cx, T + ph));
                List<String> lines = new ArrayList<>();
                lines.add("t = " + EngineeringValue.formatSi(time[idx], "s"));
                for (String k : vis) {
                    double v = result.traces().get(k)[idx];
                    lines.add(k + " = " + EngineeringValue.formatSi(v, k.startsWith("I(") ? "A" : "V"));
                    double cy = T + ph - (v - lo) / (hi - lo) * ph;
                    g.setColor(colors.get(k));
                    g.fill(new Ellipse2D.Double(cx - 3.5, cy - 3.5, 7, 7));
                }
                g.setFont(Theme.UI.deriveFont(11f));
                fm = g.getFontMetrics();
                int w = 0; for (String s : lines) w = Math.max(w, fm.stringWidth(s));
                int bh = lines.size() * 15 + 10, bw = w + 20;
                double bx = cx + 12 + bw > L + pw ? cx - 12 - bw : cx + 12, by = T + 8;
                g.setColor(new Color(255, 255, 255, 235));
                g.fill(new RoundRectangle2D.Double(bx, by, bw, bh, 8, 8));
                g.setColor(Theme.BORDER);
                g.setStroke(new BasicStroke(1f));
                g.draw(new RoundRectangle2D.Double(bx, by, bw, bh, 8, 8));
                g.setColor(Theme.INK);
                for (int i = 0; i < lines.size(); i++) g.drawString(lines.get(i), (float) (bx + 10), (float) (by + 15 + i * 15));
            }
            g.dispose();
        }
    }
}
