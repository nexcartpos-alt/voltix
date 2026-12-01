package com.voltix.ui;

import com.voltix.connectivity.ConnectivityAnalyzer;
import com.voltix.model.*;
import com.voltix.model.Component;
import com.voltix.simulation.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/** Main application window: toolbar, palette, canvas, inspector, results, status bar. */
public final class MainWindow extends JFrame {
    private final CircuitDocument doc = new CircuitDocument();
    private final CircuitCanvas canvas = new CircuitCanvas(doc);
    private final ResultsPanel results = new ResultsPanel(doc);
    private final JLabel status = new JLabel();
    private final JLabel info = new JLabel(" ");
    private final AtomicBoolean cancel = new AtomicBoolean();
    private SimulationSettings settings = SimulationSettings.defaults();
    private boolean running, stale;
    private long lastRevision = -1;
    private JMenuItem undoItem, redoItem, runItem, stopItem;
    private JButton undoBtn, redoBtn, runBtn, stopBtn;

    public MainWindow() {
        super("Voltix");
        setIconImages(LogoIcon.images()); // replaces the default Java cup icon
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1360, 860);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        setContentPane(root);

        setJMenuBar(buildMenu());
        root.add(buildToolbar(), BorderLayout.NORTH);

        canvas.setBorder(null);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, canvas, results);
        split.setResizeWeight(0.72);
        split.setDividerSize(7);
        split.setBorder(null);
        split.setUI(new BasicSplitPaneUI() {
            @Override public BasicSplitPaneDivider createDefaultDivider() {
                return new BasicSplitPaneDivider(this) {
                    @Override public void paint(Graphics g) {
                        g.setColor(Theme.BG); g.fillRect(0, 0, getWidth(), getHeight());
                        g.setColor(Theme.BORDER); g.fillRect(0, getHeight() / 2, getWidth(), 1);
                    }
                };
            }
        });
        split.setBorder(null);

        root.add(new ComponentPalette(canvas), BorderLayout.WEST);
        root.add(split, BorderLayout.CENTER);
        root.add(new PropertiesPanel(doc, canvas), BorderLayout.EAST);
        root.add(buildStatusBar(), BorderLayout.SOUTH);

        canvas.setInfoListener(info::setText);
        doc.addListener(this::onDocChanged);
        loadDemo();
        syncButtons();
        setStatus("Ready", Theme.LABEL);
        SwingUtilities.invokeLater(canvas::fit);
    }

    // ---------------- menus & toolbar ----------------
    private JMenuBar buildMenu() {
        int mask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        JMenuBar bar = new JMenuBar();

        JMenu file = new JMenu("File");
        file.add(item("New", KeyStroke.getKeyStroke(KeyEvent.VK_N, mask), this::newCircuit));
        JMenuItem open = item("Open…", null, () -> {}); open.setEnabled(false); open.setToolTipText("Project loading arrives in Phase 4");
        JMenuItem save = item("Save", null, () -> {}); save.setEnabled(false); save.setToolTipText("Project saving arrives in Phase 4");
        file.add(open); file.add(save);
        file.addSeparator();
        file.add(item("Exit", null, () -> System.exit(0)));

        JMenu edit = new JMenu("Edit");
        undoItem = item("Undo", KeyStroke.getKeyStroke(KeyEvent.VK_Z, mask), doc::undo);
        redoItem = item("Redo", KeyStroke.getKeyStroke(KeyEvent.VK_Y, mask), doc::redo);
        edit.add(undoItem); edit.add(redoItem);
        edit.addSeparator();
        edit.add(item("Rotate", null, canvas::rotateSelected));
        edit.add(item("Delete", null, canvas::deleteSelected));

        JMenu view = new JMenu("View");
        view.add(item("Zoom In", KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, mask), canvas::zoomIn));
        view.add(item("Zoom Out", KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, mask), canvas::zoomOut));
        view.add(item("Fit to Window", null, canvas::fit));

        JMenu circuit = new JMenu("Circuit");
        circuit.add(item("Select Tool", null, () -> canvas.setTool(CircuitCanvas.Tool.SELECT, null)));
        circuit.add(item("Wire Tool", null, () -> canvas.setTool(CircuitCanvas.Tool.WIRE, null)));

        JMenu sim = new JMenu("Simulation");
        runItem = item("Run", KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), this::run);
        stopItem = item("Stop", KeyStroke.getKeyStroke(KeyEvent.VK_F6, 0), () -> cancel.set(true));
        sim.add(runItem); sim.add(stopItem);
        sim.addSeparator();
        sim.add(item("Settings…", null, this::editSettings));

        JMenu help = new JMenu("Help");
        help.add(item("About Voltix", null, () -> JOptionPane.showMessageDialog(this,
                "Voltix: The Open Electronic Engineering Workbench\nMNA solver: DC operating point + transient (backward Euler).",
                "About Voltix", JOptionPane.INFORMATION_MESSAGE)));

        for (JMenu m : new JMenu[]{file, edit, view, circuit, sim, help}) bar.add(m);
        return bar;
    }

    private JMenuItem item(String text, KeyStroke ks, Runnable r) {
        JMenuItem m = new JMenuItem(text);
        if (ks != null) m.setAccelerator(ks);
        m.addActionListener(e -> r.run());
        return m;
    }

    private static JComponent sep() {
        JSeparator s = new JSeparator(SwingConstants.VERTICAL);
        s.setPreferredSize(new Dimension(1, 22));
        s.setMaximumSize(new Dimension(1, 22));
        s.setForeground(Theme.BORDER);
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(0, 8, 0, 8));
        p.add(s);
        p.setMaximumSize(new Dimension(18, 24));
        return p;
    }

    private JToolBar buildToolbar() {
        JToolBar tb = new JToolBar();
        tb.setFloatable(false);
        tb.setBackground(Theme.PANEL);
        tb.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(6, 12, 6, 12)));

        JLabel brand = new JLabel("Voltix", LogoIcon.icon(24), SwingConstants.LEFT);
        brand.setFont(Theme.UI.deriveFont(Font.BOLD, 15f));
        brand.setForeground(Theme.INK);
        brand.setIconTextGap(8);
        tb.add(brand);
        tb.add(sep());

        tb.add(FlatButtons.icon(Icons.newDoc(), "New circuit (Ctrl+N)", this::newCircuit));
        undoBtn = FlatButtons.icon(Icons.undo(), "Undo (Ctrl+Z)", doc::undo);
        redoBtn = FlatButtons.icon(Icons.redo(), "Redo (Ctrl+Y)", doc::redo);
        tb.add(undoBtn); tb.add(redoBtn);
        tb.add(sep());

        ButtonGroup g = new ButtonGroup();
        JToggleButton sel = FlatButtons.toggle(Icons.select(), "Select", "Select and move (Esc)", () -> canvas.setTool(CircuitCanvas.Tool.SELECT, null));
        JToggleButton wire = FlatButtons.toggle(Icons.wire(), "Wire", "Draw wires (or just drag from any pin)", () -> canvas.setTool(CircuitCanvas.Tool.WIRE, null));
        g.add(sel); g.add(wire); sel.setSelected(true);
        tb.add(sel); tb.add(wire);
        canvas.addToolListener(() -> {
            switch (canvas.tool()) {
                case SELECT -> sel.setSelected(true);
                case WIRE -> wire.setSelected(true);
                default -> g.clearSelection();
            }
        });
        tb.add(sep());
        tb.add(FlatButtons.icon(Icons.rotate(), "Rotate selection (R)", canvas::rotateSelected));
        tb.add(FlatButtons.icon(Icons.delete(), "Delete selection (Del)", canvas::deleteSelected));
        tb.add(sep());
        tb.add(FlatButtons.icon(Icons.zoomIn(), "Zoom in (Ctrl + wheel)", canvas::zoomIn));
        tb.add(FlatButtons.icon(Icons.zoomOut(), "Zoom out", canvas::zoomOut));
        tb.add(FlatButtons.icon(Icons.fit(), "Fit circuit to window (F)", canvas::fit));
        tb.add(Box.createHorizontalGlue());
        tb.add(FlatButtons.text("Settings", Icons.settings(), "Simulation settings", this::editSettings));
        tb.add(Box.createHorizontalStrut(6));
        stopBtn = FlatButtons.text("Stop", Icons.stop(), "Stop the simulation (F6)", () -> cancel.set(true));
        tb.add(stopBtn);
        tb.add(Box.createHorizontalStrut(6));
        runBtn = FlatButtons.primary("Run", Icons.play(Color.WHITE), "Run simulation (F5)", this::run);
        tb.add(runBtn);
        return tb;
    }

    private JPanel buildStatusBar() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Theme.PANEL);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER), new EmptyBorder(5, 14, 5, 14)));
        status.setFont(Theme.UI); status.setForeground(Theme.INK);
        info.setFont(Theme.UI); info.setForeground(Theme.LABEL);
        p.add(status, BorderLayout.WEST);
        p.add(info, BorderLayout.EAST);
        return p;
    }

    private void setStatus(String text, Color dot) {
        status.setText(String.format("<html><span style='color:#%06X'>●</span>&nbsp; %s</html>", dot.getRGB() & 0xFFFFFF, text));
    }

    // ---------------- actions ----------------
    private void newCircuit() {
        doc.clear();
        results.showResult(SimulationResult.failed(SimulationResult.Status.CANCELED, doc.electricalRevision(), "", java.util.List.of()));
        canvas.setReadouts(Map.of());
        canvas.fit();
        setStatus("New circuit", Theme.LABEL);
    }

    private void onDocChanged() {
        syncButtons();
        if (!running && lastRevision >= 0 && !stale && doc.electricalRevision() != lastRevision) {
            stale = true;
            results.markStale();
            canvas.setReadouts(Map.of());
            setStatus("Results are outdated. Press Run to refresh.", Theme.WARN);
        }
    }

    private void syncButtons() {
        boolean u = doc.canUndo(), r = doc.canRedo();
        if (undoItem != null) { undoItem.setEnabled(u); redoItem.setEnabled(r); }
        if (undoBtn != null) { undoBtn.setEnabled(u); redoBtn.setEnabled(r); }
        if (runBtn != null) {
            runBtn.setEnabled(!running); stopBtn.setEnabled(running);
            runItem.setEnabled(!running); stopItem.setEnabled(running);
        }
    }

    private void run() {
        if (running) return;
        CircuitSnapshot snap = ConnectivityAnalyzer.analyze(doc); // immutable; the UI can keep editing safely
        running = true; stale = false; cancel.set(false);
        syncButtons();
        results.setRunning();
        setStatus("Simulating…", Theme.ACCENT);
        SimulationSettings st = settings;
        new SwingWorker<SimulationResult, Void>() {
            @Override protected SimulationResult doInBackground() { return SimulationEngine.run(snap, st, cancel::get); }
            @Override protected void done() {
                running = false;
                try { finish(get()); }
                catch (Exception e) {
                    setStatus("Simulation error: " + e.getMessage(), Theme.ERROR);
                }
                syncButtons();
            }
        }.execute();
    }

    private void finish(SimulationResult r) {
        results.showResult(r);
        lastRevision = r.revision();
        switch (r.status()) {
            case COMPLETED -> {
                Map<String, String> readouts = new HashMap<>();
                for (SimulationResult.MeterReading m : r.meters()) readouts.put(m.componentId(), EngineeringValue.formatSi(m.value(), m.unit()));
                canvas.setReadouts(readouts);
                setStatus("Simulation completed (" + EngineeringValue.formatSi(settings.stopTime(), "s") + ", " + settings.steps() + " steps)", Theme.SUCCESS);
                results.showWaveforms();
            }
            case FAILED -> { canvas.setReadouts(Map.of()); setStatus("Simulation failed. See Results.", Theme.ERROR); results.showSummary(); }
            case CANCELED -> { canvas.setReadouts(Map.of()); setStatus("Simulation canceled", Theme.WARN); results.showSummary(); }
        }
        if (doc.electricalRevision() != r.revision()) {
            stale = true; results.markStale(); canvas.setReadouts(Map.of());
            setStatus("Results are outdated. Press Run to refresh.", Theme.WARN);
        }
    }

    private void editSettings() {
        JTextField stop = new JTextField(EngineeringValue.formatSi(settings.stopTime(), "s"), 10);
        JTextField steps = new JTextField(String.valueOf(settings.steps()), 10);
        JCheckBox zero = new JCheckBox("Start capacitors and inductors from zero", settings.zeroInitialConditions());
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4); c.anchor = GridBagConstraints.WEST; c.gridx = 0;
        c.gridy = 0; p.add(new JLabel("Stop time"), c);
        c.gridx = 1; p.add(stop, c);
        c.gridx = 0; c.gridy = 1; p.add(new JLabel("Time steps"), c);
        c.gridx = 1; p.add(steps, c);
        c.gridx = 0; c.gridy = 2; c.gridwidth = 2; p.add(zero, c);
        c.gridy = 3; JLabel hint = new JLabel("<html><span style='color:#6B7A99'>Fixed-step backward Euler. Enter times like 10m, 500u, 2.</span></html>");
        p.add(hint, c);
        while (true) {
            if (JOptionPane.showConfirmDialog(this, p, "Simulation settings", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
            try {
                settings = new SimulationSettings(EngineeringValue.parse(stop.getText(), "s"), Integer.parseInt(steps.getText().trim()), zero.isSelected());
                setStatus("Settings updated: " + EngineeringValue.formatSi(settings.stopTime(), "s") + ", " + settings.steps() + " steps", Theme.LABEL);
                return;
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid settings", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    /** Starter schematic: an RC charging circuit with a scope on the capacitor. Placement only; results come from Run. */
    private void loadDemo() {
        Component v = doc.addComponent(ComponentType.DC_SOURCE, 6, 10);
        doc.rotateComponent(v.id());
        Component r1 = doc.addComponent(ComponentType.RESISTOR, 12, 7);
        Component c1 = doc.addComponent(ComponentType.CAPACITOR, 18, 10);
        doc.rotateComponent(c1.id());
        Component gnd = doc.addComponent(ComponentType.GROUND, 12, 16);
        Component scope = doc.addComponent(ComponentType.OSCILLOSCOPE, 28, 10);
        doc.addWire(new PinRef(v.id(), 0), new PinRef(r1.id(), 0));
        doc.addWire(new PinRef(r1.id(), 1), new PinRef(c1.id(), 0));
        doc.addWire(new PinRef(v.id(), 1), new PinRef(gnd.id(), 0));
        doc.addWire(new PinRef(c1.id(), 1), new PinRef(gnd.id(), 0));
        doc.addWire(new PinRef(c1.id(), 0), new PinRef(scope.id(), 0));
        doc.addWire(new PinRef(gnd.id(), 0), new PinRef(scope.id(), 2));
        doc.clearHistory();
    }
}
