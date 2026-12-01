package com.voltix.ui;

import com.voltix.model.*;
import com.voltix.model.Component;
import com.voltix.simulation.SimulationResult;
import com.voltix.simulation.SimulationResult.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Bottom panel. Shows only real information: circuit facts derived from the document and
 * data the solver produced. It never displays placeholder measurements.
 */
final class ResultsPanel extends JPanel {
    private final CircuitDocument doc;
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel banner = new JLabel();
    private final JLabel summary = new JLabel();
    private final DefaultTableModel volts = model("Node", "Voltage");
    private final DefaultTableModel currents = model("Device", "Current (pin 1 → 2)", "Voltage across");
    private final DefaultTableModel power = model("Device", "Absorbed power");
    private final WaveformPanel waves = new WaveformPanel();
    private final JTextArea diagnostics = new JTextArea();
    private SimulationResult last;
    private final int wavesIndex, diagIndex;

    ResultsPanel(CircuitDocument doc) {
        this.doc = doc;
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(100, 250));
        setBackground(Theme.PANEL);

        banner.setOpaque(true);
        banner.setFont(Theme.UI);
        banner.setBorder(new EmptyBorder(6, 14, 6, 14));
        banner.setVisible(false);
        add(banner, BorderLayout.NORTH);

        tabs.setFont(Theme.UI);
        summary.setVerticalAlignment(SwingConstants.TOP);
        summary.setBorder(new EmptyBorder(12, 16, 8, 16));
        tabs.addTab("Results", new JScrollPane(summary));
        tabs.addTab("Voltages", tableTab("DC operating point: capacitors open, inductors shorted, AC sources at 0.", volts));
        tabs.addTab("Currents", tableTab("DC operating point. Positive current flows from a device's first pin to its second.", currents));
        tabs.addTab("Power", tableTab("DC operating point. Positive = absorbed, negative = delivered.", power));
        tabs.addTab("Waveforms", waves);
        wavesIndex = tabs.getTabCount() - 1;
        diagnostics.setEditable(false);
        diagnostics.setFont(Theme.UI.deriveFont(12.5f));
        diagnostics.setBorder(new EmptyBorder(10, 16, 10, 16));
        diagnostics.setForeground(Theme.INK);
        tabs.addTab("Diagnostics", new JScrollPane(diagnostics));
        diagIndex = tabs.getTabCount() - 1;
        add(tabs, BorderLayout.CENTER);

        doc.addListener(this::refreshDiagnostics);
        showIdle();
        refreshDiagnostics();
    }

    void showDiagnostics() { tabs.setSelectedIndex(diagIndex); }
    void showSummary() { tabs.setSelectedIndex(0); }
    void showWaveforms() { tabs.setSelectedIndex(wavesIndex); }

    private void showBanner(String text, Color fg, Color bg) {
        banner.setText(text); banner.setForeground(fg); banner.setBackground(bg); banner.setVisible(true);
    }

    void setRunning() { showBanner("Running simulation…", Theme.ACCENT_DARK, Theme.ACCENT_SOFT); }

    void markStale() {
        if (last != null) showBanner("These results are from an earlier version of the circuit. Run again to refresh.", Theme.WARN, new Color(0xFFF4E0));
    }

    private void showIdle() {
        summary.setText("<html><b style='font-size:13px'>No simulation has been run.</b><br><span style='color:#6B7A99'>"
                + "Press Run (F5). Results here come only from the solver, never from placeholders.</span></html>");
    }

    void showResult(SimulationResult r) {
        last = r;
        banner.setVisible(false);
        volts.setRowCount(0); currents.setRowCount(0); power.setRowCount(0);
        waves.setResult(r);
        if (r.status() == Status.COMPLETED) {
            for (int i = 0; i < r.nodeNames().size(); i++)
                volts.addRow(new Object[]{r.nodeNames().get(i), EngineeringValue.formatSi(r.nodeVoltages()[i], "V")});
            double total = 0;
            for (DeviceReport d : r.devices()) {
                currents.addRow(new Object[]{d.ref(), EngineeringValue.formatSi(d.current(), "A"), EngineeringValue.formatSi(d.voltage(), "V")});
                power.addRow(new Object[]{d.ref(), EngineeringValue.formatSi(d.power(), "W")});
                total += d.power();
            }
            power.addRow(new Object[]{"Total (should be about 0)", EngineeringValue.formatSi(total, "W")});
        }
        summary.setText(summaryHtml(r));
        refreshDiagnostics();
    }

    private String summaryHtml(SimulationResult r) {
        StringBuilder sb = new StringBuilder("<html>");
        if (r.status() == Status.COMPLETED) {
            sb.append("<b style='font-size:13px;color:#1E8E5A'>Simulation completed</b><br>")
              .append("<span style='color:#6B7A99'>").append(esc(r.message())).append("</span>");
            if (!r.meters().isEmpty()) {
                sb.append("<br><br><b>Meters</b> <span style='color:#6B7A99'>(DC operating point)</span><br>");
                for (MeterReading m : r.meters()) {
                    String ref = doc.find(m.componentId()).map(c -> c.ref() + " (" + c.type().displayName() + ")").orElse("?");
                    sb.append(esc(ref)).append(": <b>").append(EngineeringValue.formatSi(m.value(), m.unit())).append("</b><br>");
                }
            }
            if (!r.warnings().isEmpty()) sb.append("<br><span style='color:#B45309'>").append(r.warnings().size()).append(" warning(s). See Diagnostics.</span>");
        } else {
            sb.append("<b style='font-size:13px;color:#C0392B'>Simulation ")
              .append(r.status() == Status.CANCELED ? "canceled" : "failed").append("</b><br>")
              .append(esc(r.message()).replace("\n", "<br>"));
        }
        return sb.append("</html>").toString();
    }

    private static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    private static DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } };
    }

    private static JComponent tableTab(String caption, DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setRowHeight(24);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setFont(Theme.UI);
        t.getTableHeader().setFont(Theme.UI_BOLD);
        t.getTableHeader().setReorderingAllowed(false);
        t.setFillsViewportHeight(true);
        t.setSelectionBackground(Theme.ACCENT_SOFT);
        t.setSelectionForeground(Theme.INK);
        DefaultTableCellRenderer r = new DefaultTableCellRenderer() {
            @Override public java.awt.Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int row, int col) {
                java.awt.Component c = super.getTableCellRendererComponent(tb, v, sel, foc, row, col);
                if (!sel) c.setBackground(row % 2 == 0 ? Color.WHITE : Theme.PANEL_ALT);
                setBorder(new EmptyBorder(0, 14, 0, 14));
                return c;
            }
        };
        t.setDefaultRenderer(Object.class, r);
        JLabel cap = new JLabel(caption);
        cap.setFont(Theme.UI.deriveFont(11f));
        cap.setForeground(Theme.LABEL);
        cap.setBorder(new EmptyBorder(8, 14, 6, 14));
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(cap, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER));
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    private void refreshDiagnostics() {
        StringBuilder sb = new StringBuilder();
        sb.append("Circuit: ").append(doc.components().size()).append(" components, ").append(doc.wires().size()).append(" wires\n\n");
        List<String> warnings = new ArrayList<>();
        if (doc.components().stream().noneMatch(c -> c.type() == ComponentType.GROUND)) warnings.add("No ground reference in the circuit.");
        List<String> open = new ArrayList<>();
        for (Component c : doc.components())
            for (int i = 0; i < c.type().pinCount(); i++)
                if (doc.wireCountAt(new PinRef(c.id(), i)) == 0 && c.type() != ComponentType.GROUND) open.add(c.ref() + "." + c.type().pin(i).name());
        if (!open.isEmpty()) {
            String shown = String.join(", ", open.subList(0, Math.min(8, open.size())));
            warnings.add(open.size() + " pin" + (open.size() == 1 ? "" : "s") + " without a wire: " + shown + (open.size() > 8 ? ", ..." : ""));
        }
        List<String> noModel = new ArrayList<>();
        for (Component c : doc.components()) if (!c.type().simulated()) noModel.add(c.ref());
        if (!noModel.isEmpty()) warnings.add("No simulation model yet (ignored when simulating): " + String.join(", ", noModel));
        if (warnings.isEmpty()) sb.append("• Basic checks found no issues.\n");
        for (String w : warnings) sb.append("• ").append(w).append('\n');

        if (last != null) {
            sb.append("\nLast simulation: ").append(last.status().name().toLowerCase()).append('\n');
            if (last.status() != Status.COMPLETED) sb.append(last.message()).append('\n');
            for (String w : last.warnings()) sb.append("• ").append(w).append('\n');
        }
        diagnostics.setText(sb.toString());
        diagnostics.setCaretPosition(0);
    }
}
