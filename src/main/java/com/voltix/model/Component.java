package com.voltix.model;

/** A component instance in the schematic. Identity is the stable id, never the position. */
public final class Component {
    private final String id;
    private final ComponentType type;
    private String ref;
    private int gx, gy, rot; // rot = quarter turns clockwise
    private double value, value2;

    Component(String id, ComponentType type, String ref, int gx, int gy, int rot, double value, double value2) {
        this.id = id; this.type = type; this.ref = ref;
        this.gx = gx; this.gy = gy; this.rot = rot; this.value = value; this.value2 = value2;
    }

    public String id() { return id; }
    public ComponentType type() { return type; }
    public String ref() { return ref; }
    public int gx() { return gx; }
    public int gy() { return gy; }
    public int rot() { return rot; }
    public double value() { return value; }
    public double value2() { return value2; }

    void setRef(String r) { ref = r; }
    void setValue(double v) { value = v; }
    void setValue2(double v) { value2 = v; }
    void moveTo(int x, int y) { gx = x; gy = y; }
    void rotateCw() { rot = (rot + 1) % 4; }

    Component copy() { return new Component(id, type, ref, gx, gy, rot, value, value2); }

    /** Rotates a local grid vector by the given number of clockwise quarter turns (screen coords, y down). */
    public static int[] rotate(int x, int y, int quarterTurns) {
        for (int k = 0; k < quarterTurns; k++) { int t = x; x = -y; y = t; }
        return new int[]{x, y};
    }

    /** Absolute grid position of a pin, after rotation. */
    public GridPoint pin(int index) {
        PinDef d = type.pin(index);
        int[] r = rotate(d.x(), d.y(), rot);
        return new GridPoint(gx + r[0], gy + r[1]);
    }

    /** Axis-aligned bounds in absolute grid units: {minX, minY, maxX, maxY}. */
    public double[] worldBounds() {
        double[] b = type.bounds();
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        double[][] corners = {{b[0], b[1]}, {b[2], b[1]}, {b[2], b[3]}, {b[0], b[3]}};
        for (double[] c : corners) {
            double x = c[0], y = c[1];
            for (int k = 0; k < rot; k++) { double t = x; x = -y; y = t; }
            minX = Math.min(minX, x); maxX = Math.max(maxX, x);
            minY = Math.min(minY, y); maxY = Math.max(maxY, y);
        }
        return new double[]{gx + minX, gy + minY, gx + maxX, gy + maxY};
    }

    /** Hit test in absolute grid units (fractional allowed). */
    public boolean contains(double px, double py) {
        double[] b = worldBounds();
        return px >= b[0] && px <= b[2] && py >= b[1] && py <= b[3];
    }
}
