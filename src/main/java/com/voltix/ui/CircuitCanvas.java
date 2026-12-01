package com.voltix.ui;

import com.voltix.model.*;
import com.voltix.model.Component;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/** Java2D schematic canvas. Renders the document and turns mouse/keyboard input into document edits. */
public final class CircuitCanvas extends JPanel {
    public enum Tool { SELECT, WIRE, PLACE }

    static final int G = 20; // world pixels per grid unit

    private final CircuitDocument doc;
    private Tool tool = Tool.SELECT;
    private ComponentType placeType;
    private double zoom = 1.0, panX = 80, panY = 60;
    private String selComp, selWire, dragId;
    private PinRef hoverPin, wireStart;
    private double curGx, curGy, dragOffX, dragOffY;
    private boolean dragMoved, panning;
    private Point lastScreen = new Point();
    private final List<Runnable> selectionListeners = new ArrayList<>();
    private final List<Runnable> toolListeners = new ArrayList<>();
    private Consumer<String> infoListener = s -> {};
    private ComponentType dragType;
    private Point dragPt;
    private Map<String, String> readouts = Map.of();

    public CircuitCanvas(CircuitDocument doc) {
        this.doc = doc;
        setBackground(Theme.BG);
        setFocusable(true);
        doc.addListener(() -> {
            if (selComp != null && doc.find(selComp).isEmpty()) selComp = null;
            if (selWire != null && doc.wires().stream().noneMatch(w -> w.id().equals(selWire))) selWire = null;
            repaint();
            selectionListeners.forEach(Runnable::run);
        });
        MouseAdapter m = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { onPress(e); }
            @Override public void mouseDragged(MouseEvent e) { onDrag(e); }
            @Override public void mouseReleased(MouseEvent e) { dragId = null; panning = false; updateCursor(); }
            @Override public void mouseMoved(MouseEvent e) { onMove(e); }
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                if (e.isControlDown() || e.isMetaDown()) zoomAt(e.getPoint(), Math.pow(1.1, -e.getPreciseWheelRotation()));
                else {
                    double d = -e.getPreciseWheelRotation() * 40;
                    if (e.isShiftDown()) panX += d; else panY += d;
                    repaint();
                }
            }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
        addMouseWheelListener(m);
        bind("R", "rotate", this::rotateSelected);
        bind("DELETE", "delete", this::deleteSelected);
        bind("BACK_SPACE", "delete2", this::deleteSelected);
        bind("ESCAPE", "cancel", this::cancel);
        bind("F", "fit", this::fit);
        bind("LEFT", "panL", () -> { panX += 60; repaint(); });
        bind("RIGHT", "panR", () -> { panX -= 60; repaint(); });
        bind("UP", "panU", () -> { panY += 60; repaint(); });
        bind("DOWN", "panD", () -> { panY -= 60; repaint(); });
    }

    private void bind(String key, String name, Runnable r) {
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key), name);
        getActionMap().put(name, new AbstractAction() { public void actionPerformed(ActionEvent e) { r.run(); } });
    }

    // ---------- public API ----------
    public void addSelectionListener(Runnable r) { selectionListeners.add(r); }
    public void addToolListener(Runnable r) { toolListeners.add(r); }
    public void setInfoListener(Consumer<String> l) { infoListener = l; }
    public Tool tool() { return tool; }
    public double zoom() { return zoom; }
    public Optional<Component> selectedComponent() { return selComp == null ? Optional.empty() : doc.find(selComp); }
    public Optional<Wire> selectedWire() {
        return selWire == null ? Optional.empty() : doc.wires().stream().filter(w -> w.id().equals(selWire)).findFirst();
    }

    /** Meter readouts (component id → text) from the last simulation; empty map clears them. */
    public void setReadouts(Map<String, String> r) { readouts = Map.copyOf(r); repaint(); }

    /** Called by the palette while a component is being dragged; p is in canvas coordinates. */
    public void paletteDragMove(ComponentType t, Point p) {
        dragType = t; dragPt = p;
        double[] g = toGrid(p);
        curGx = g[0]; curGy = g[1];
        repaint();
    }

    /** Called when the drag is released; places the component if released over the canvas. */
    public void paletteDragEnd(ComponentType t, Point p) {
        boolean inside = p.x >= 0 && p.y >= 0 && p.x < getWidth() && p.y < getHeight();
        dragType = null; dragPt = null;
        if (inside) {
            double[] g = toGrid(p);
            doc.checkpoint();
            Component c = doc.addComponent(t, (int) Math.round(g[0]), (int) Math.round(g[1]));
            setTool(Tool.SELECT, null);
            select(c.id(), null);
            requestFocusInWindow();
        }
        repaint();
    }

    /** Runs a user-level edit as one undo step. */
    public void edit(Runnable r) { doc.checkpoint(); r.run(); }

    public void setTool(Tool t, ComponentType type) {
        tool = t; placeType = type; wireStart = null;
        updateCursor();
        repaint();
        toolListeners.forEach(Runnable::run);
    }

    public void rotateSelected() { if (selComp != null) edit(() -> doc.rotateComponent(selComp)); }

    public void deleteSelected() {
        if (selComp != null) { String id = selComp; edit(() -> doc.removeComponent(id)); }
        else if (selWire != null) { String id = selWire; edit(() -> doc.removeWire(id)); }
    }

    public void cancel() {
        if (wireStart != null) { wireStart = null; repaint(); }
        else if (tool != Tool.SELECT) setTool(Tool.SELECT, null);
        else select(null, null);
    }

    public void zoomIn() { zoomAt(new Point(getWidth() / 2, getHeight() / 2), 1.25); }
    public void zoomOut() { zoomAt(new Point(getWidth() / 2, getHeight() / 2), 0.8); }

    /** Frames the whole circuit in the view. */
    public void fit() {
        if (doc.components().isEmpty() || getWidth() < 10) { zoom = 1; panX = 80; panY = 60; repaint(); return; }
        double minX = 1e9, minY = 1e9, maxX = -1e9, maxY = -1e9;
        for (Component c : doc.components()) {
            double[] b = c.worldBounds();
            minX = Math.min(minX, b[0]); minY = Math.min(minY, b[1]);
            maxX = Math.max(maxX, b[2]); maxY = Math.max(maxY, b[3]);
        }
        double w = (maxX - minX) * G + 120, h = (maxY - minY) * G + 120;
        zoom = Math.max(0.25, Math.min(3.0, Math.min(getWidth() / w, getHeight() / h)));
        panX = getWidth() / 2.0 - (minX + maxX) / 2 * G * zoom;
        panY = getHeight() / 2.0 - (minY + maxY) / 2 * G * zoom;
        repaint();
        reportInfo();
    }

    // ---------- coordinate helpers ----------
    private double[] toGrid(Point p) { return new double[]{(p.x - panX) / zoom / G, (p.y - panY) / zoom / G}; }

    private void zoomAt(Point p, double factor) {
        double nz = Math.max(0.25, Math.min(4.0, zoom * factor));
        panX = p.x - (p.x - panX) * nz / zoom;
        panY = p.y - (p.y - panY) * nz / zoom;
        zoom = nz;
        repaint();
        reportInfo();
    }

    private void reportInfo() {
        infoListener.accept(String.format("x %d, y %d   |   %d%%", Math.round(curGx), Math.round(curGy), Math.round(zoom * 100)));
    }

    private PinRef pinAt(double gx, double gy) {
        double thr = Math.max(0.45, 9.0 / (zoom * G));
        PinRef best = null; double bestD = thr;
        for (Component c : doc.components()) {
            for (int i = 0; i < c.type().pinCount(); i++) {
                GridPoint p = c.pin(i);
                double d = Math.hypot(p.x() - gx, p.y() - gy);
                if (d <= bestD) { bestD = d; best = new PinRef(c.id(), i); }
            }
        }
        return best;
    }

    private Component componentAt(double gx, double gy) {
        List<Component> cs = doc.components();
        for (int i = cs.size() - 1; i >= 0; i--) if (cs.get(i).contains(gx, gy)) return cs.get(i);
        return null;
    }

    private Wire wireAt(double gx, double gy) {
        double thr = Math.max(0.3, 6.0 / (zoom * G));
        for (Wire w : doc.wires()) {
            List<GridPoint> r = route(pinPoint(w.a()), pinPoint(w.b()));
            for (int i = 0; i + 1 < r.size(); i++) {
                if (Line2D.ptSegDist(r.get(i).x(), r.get(i).y(), r.get(i + 1).x(), r.get(i + 1).y(), gx, gy) <= thr) return w;
            }
        }
        return null;
    }

    private GridPoint pinPoint(PinRef r) { return doc.find(r.componentId()).orElseThrow().pin(r.pin()); }

    /** Orthogonal L-shaped route: horizontal first, then vertical. */
    static List<GridPoint> route(GridPoint a, GridPoint b) {
        List<GridPoint> pts = new ArrayList<>();
        pts.add(a);
        if (a.x() != b.x() && a.y() != b.y()) pts.add(new GridPoint(b.x(), a.y()));
        pts.add(b);
        return pts;
    }

    private void select(String comp, String wire) {
        selComp = comp; selWire = wire;
        repaint();
        selectionListeners.forEach(Runnable::run);
    }

    private void updateCursor() {
        setCursor(panning ? Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR)
                : tool == Tool.SELECT ? Cursor.getDefaultCursor() : Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
    }

    // ---------- input ----------
    private void onPress(MouseEvent e) {
        requestFocusInWindow();
        if (SwingUtilities.isMiddleMouseButton(e) || SwingUtilities.isRightMouseButton(e)) {
            panning = true; lastScreen = e.getPoint(); updateCursor(); return;
        }
        if (!SwingUtilities.isLeftMouseButton(e)) return;
        double[] g = toGrid(e.getPoint());

        if (tool == Tool.PLACE && placeType != null) {
            doc.checkpoint();
            Component c = doc.addComponent(placeType, (int) Math.round(g[0]), (int) Math.round(g[1]));
            setTool(Tool.SELECT, null);
            select(c.id(), null);
            return;
        }
        PinRef pin = pinAt(g[0], g[1]);
        if (wireStart != null) {
            if (pin != null && doc.canAddWire(wireStart, pin)) {
                PinRef from = wireStart;
                doc.checkpoint();
                doc.addWire(from, pin);
            }
            wireStart = null;
            repaint();
            return;
        }
        if (pin != null) { wireStart = pin; select(null, null); return; }
        if (tool == Tool.WIRE) { startPan(e); return; }

        Component hit = componentAt(g[0], g[1]);
        if (hit != null) {
            select(hit.id(), null);
            dragId = hit.id(); dragOffX = g[0] - hit.gx(); dragOffY = g[1] - hit.gy(); dragMoved = false;
            return;
        }
        Wire w = wireAt(g[0], g[1]);
        if (w != null) select(null, w.id());
        else { select(null, null); startPan(e); } // drag on empty space pans the view
    }

    private void startPan(MouseEvent e) { panning = true; lastScreen = e.getPoint(); updateCursor(); }

    private void onDrag(MouseEvent e) {
        if (panning) {
            panX += e.getX() - lastScreen.x; panY += e.getY() - lastScreen.y;
            lastScreen = e.getPoint(); repaint(); return;
        }
        double[] g = toGrid(e.getPoint());
        curGx = g[0]; curGy = g[1];
        if (dragId != null) {
            int nx = (int) Math.round(g[0] - dragOffX), ny = (int) Math.round(g[1] - dragOffY);
            Component c = doc.find(dragId).orElse(null);
            if (c != null && (c.gx() != nx || c.gy() != ny)) {
                if (!dragMoved) { doc.checkpoint(); dragMoved = true; } // whole drag = one undo step
                doc.moveComponent(dragId, nx, ny);
            }
        }
        reportInfo();
    }

    private void onMove(MouseEvent e) {
        double[] g = toGrid(e.getPoint());
        curGx = g[0]; curGy = g[1];
        hoverPin = pinAt(g[0], g[1]);
        reportInfo();
        repaint();
    }

    // ---------- rendering ----------
    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(panX, panY);
        g.scale(zoom, zoom);

        paintGrid(g);
        for (Wire w : doc.wires()) paintWire(g, w, w.id().equals(selWire));
        for (Component c : doc.components()) paintPart(g, c);
        paintPins(g);
        paintPreview(g);
        g.dispose();

        if (doc.components().isEmpty()) {
            Graphics2D h = (Graphics2D) g0.create();
            h.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            h.setColor(Theme.LABEL);
            h.setFont(Theme.UI.deriveFont(13f));
            String msg = "Pick a component on the left and click here to place it. Drag from a pin to draw a wire.";
            h.drawString(msg, (getWidth() - h.getFontMetrics().stringWidth(msg)) / 2, getHeight() / 2);
            h.dispose();
        }
    }

    private void paintGrid(Graphics2D g) {
        if (zoom * G < 7) return;
        int x0 = (int) Math.floor(-panX / (zoom * G)), x1 = (int) Math.ceil((getWidth() - panX) / (zoom * G));
        int y0 = (int) Math.floor(-panY / (zoom * G)), y1 = (int) Math.ceil((getHeight() - panY) / (zoom * G));
        g.setColor(Theme.GRID);
        double s = 1.6 / zoom;
        for (int x = x0; x <= x1; x++)
            for (int y = y0; y <= y1; y++)
                g.fill(new Rectangle2D.Double(x * G - s / 2, y * G - s / 2, s, s));
    }

    private void paintWire(Graphics2D g, Wire w, boolean selected) {
        List<GridPoint> r = route(pinPoint(w.a()), pinPoint(w.b()));
        Path2D p = new Path2D.Double();
        for (int i = 0; i < r.size(); i++) {
            if (i == 0) p.moveTo(r.get(i).x() * G, r.get(i).y() * G); else p.lineTo(r.get(i).x() * G, r.get(i).y() * G);
        }
        g.setStroke(new BasicStroke(selected ? 3f : 2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(selected ? Theme.ACCENT : Theme.WIRE);
        g.draw(p);
    }

    private void paintPart(Graphics2D g, Component c) {
        boolean selected = c.id().equals(selComp);
        Graphics2D cg = (Graphics2D) g.create();
        cg.translate(c.gx() * G, c.gy() * G);
        cg.rotate(c.rot() * Math.PI / 2);
        cg.scale(G, G);
        cg.setStroke(new BasicStroke(0.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (selected) {
            double[] b = c.type().bounds();
            cg.setColor(Theme.ACCENT_SOFT);
            cg.fill(new RoundRectangle2D.Double(b[0] - 0.2, b[1] - 0.2, b[2] - b[0] + 0.4, b[3] - b[1] + 0.4, 0.5, 0.5));
        }
        SymbolPainter.paint(cg, c.type(), selected ? Theme.ACCENT : Theme.INK, c.rot(), G);
        cg.dispose();

        if (c.type() == ComponentType.GROUND) return;
        double[] wb = c.worldBounds();
        String reading = readouts.get(c.id());
        double cx = (wb[0] + wb[2]) / 2 * G;
        g.setFont(Theme.UI.deriveFont(11f));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(Theme.LABEL);
        g.drawString(c.ref(), (float) (cx - fm.stringWidth(c.ref()) / 2.0), (float) (wb[1] * G - 6));
        if (c.type().valueKind() != ComponentType.ValueKind.NONE) {
            String v = EngineeringValue.format(c.value(), c.type().unit());
            g.drawString(v, (float) (cx - fm.stringWidth(v) / 2.0), (float) (wb[3] * G + 14));
        }
        if (reading != null) {
            g.setFont(Theme.UI.deriveFont(Font.BOLD, 12f));
            FontMetrics bf = g.getFontMetrics();
            int w = bf.stringWidth(reading) + 14;
            double bx = cx - w / 2.0, by = wb[3] * G + 8;
            g.setColor(Theme.ACCENT_SOFT);
            g.fill(new RoundRectangle2D.Double(bx, by, w, 20, 10, 10));
            g.setColor(Theme.ACCENT_DARK);
            g.drawString(reading, (float) (bx + 7), (float) (by + 14));
        }
    }

    private void paintPins(Graphics2D g) {
        for (Component c : doc.components()) {
            for (int i = 0; i < c.type().pinCount(); i++) {
                PinRef ref = new PinRef(c.id(), i);
                GridPoint p = c.pin(i);
                double px = p.x() * G, py = p.y() * G;
                boolean hover = ref.equals(hoverPin) || ref.equals(wireStart);
                if (doc.wireCountAt(ref) > 0) {
                    g.setColor(Theme.WIRE);
                    g.fill(new Ellipse2D.Double(px - 3.5, py - 3.5, 7, 7));
                } else {
                    g.setColor(Color.WHITE);
                    g.fill(new Ellipse2D.Double(px - 3, py - 3, 6, 6));
                    g.setColor(Theme.ACCENT);
                    g.setStroke(new BasicStroke(1.4f));
                    g.draw(new Ellipse2D.Double(px - 3, py - 3, 6, 6));
                }
                if (hover) {
                    g.setColor(Theme.ACCENT);
                    g.setStroke(new BasicStroke(1.6f));
                    g.draw(new Ellipse2D.Double(px - 7, py - 7, 14, 14));
                    PinDef d = c.type().pin(i);
                    g.setFont(Theme.UI.deriveFont(Font.BOLD, 10f));
                    g.drawString(c.ref() + "." + d.name(), (float) (px + 9), (float) (py - 8));
                }
            }
        }
    }

    private void paintPreview(Graphics2D g) {
        if (wireStart != null) {
            GridPoint a = pinPoint(wireStart);
            GridPoint b = hoverPin != null ? pinPoint(hoverPin) : new GridPoint((int) Math.round(curGx), (int) Math.round(curGy));
            List<GridPoint> r = route(a, b);
            Path2D p = new Path2D.Double();
            for (int i = 0; i < r.size(); i++) {
                if (i == 0) p.moveTo(r.get(i).x() * G, r.get(i).y() * G); else p.lineTo(r.get(i).x() * G, r.get(i).y() * G);
            }
            g.setColor(Theme.ACCENT);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{6f, 5f}, 0f));
            g.draw(p);
        } else if (tool == Tool.PLACE && placeType != null) {
            ghost(g, placeType, Math.round(curGx), Math.round(curGy));
        } else if (dragType != null && dragPt != null) {
            double[] gp = toGrid(dragPt);
            ghost(g, dragType, Math.round(gp[0]), Math.round(gp[1]));
        }
    }

    private void ghost(Graphics2D g, ComponentType t, long gx, long gy) {
        Graphics2D cg = (Graphics2D) g.create();
        cg.translate(gx * G, gy * G);
        cg.scale(G, G);
        cg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
        cg.setStroke(new BasicStroke(0.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        SymbolPainter.paint(cg, t, Theme.ACCENT, 0, G);
        cg.dispose();
    }
}
