package com.voltix.model;

/** Static definition of every placeable component type. No Swing dependencies. */
public enum ComponentType {
    // ---- Passive ----
    RESISTOR("Resistor", "R", "Passive", "Resistance", "Ω", 1_000, ValueKind.POSITIVE, true, bnd(-3, -1, 3, 1), two("1", "2")),
    CAPACITOR("Capacitor", "C", "Passive", "Capacitance", "F", 1e-6, ValueKind.POSITIVE, true, bnd(-3, -1.2, 3, 1.2), two("1", "2")),
    ELECTROLYTIC("Electrolytic Cap", "C", "Passive", "Capacitance", "F", 10e-6, ValueKind.POSITIVE, true, bnd(-3, -1.3, 3, 1.2), two("+", "−")),
    INDUCTOR("Inductor", "L", "Passive", "Inductance", "H", 0.01, ValueKind.POSITIVE, true, bnd(-3, -1, 3, 0.6), two("1", "2")),
    POTENTIOMETER("Potentiometer", "RV", "Passive", "Resistance", "Ω", 10_000, ValueKind.POSITIVE, true, bnd(-3, -2, 3, 0.8),
            pins(p("1", -3, 0), p("2", 3, 0), p("W", 0, -2)), ex("Wiper position (0–1)", "", 0.5, 1)),
    THERMISTOR("Thermistor", "RT", "Passive", "Resistance", "Ω", 10_000, ValueKind.POSITIVE, true, bnd(-3, -1.4, 3, 1.4), two("1", "2")),
    LDR("Photoresistor", "LDR", "Passive", "Resistance", "Ω", 10_000, ValueKind.POSITIVE, true, bnd(-3, -2.4, 3, 1), two("1", "2")),
    CRYSTAL("Crystal", "Y", "Passive", "Frequency", "Hz", 32_768, ValueKind.POSITIVE, false, bnd(-3, -1, 3, 1), two("1", "2")),
    FUSE("Fuse", "F", "Passive", "Rating", "A", 1, ValueKind.POSITIVE, false, bnd(-3, -0.7, 3, 0.7), two("1", "2")),
    TRANSFORMER("Transformer", "T", "Passive", "Turns ratio", "", 1, ValueKind.POSITIVE, false, bnd(-3, -2, 3, 2),
            pins(p("P1", -3, -2), p("P2", -3, 2), p("S1", 3, -2), p("S2", 3, 2))),

    // ---- Sources ----
    DC_SOURCE("DC Source", "V", "Sources", "Voltage", "V", 5, ValueKind.ANY, true, bnd(-3, -1.1, 3, 1.1), two("+", "−")),
    AC_SOURCE("AC Source", "V", "Sources", "Amplitude", "V", 5, ValueKind.POSITIVE, true, bnd(-3, -1.5, 3, 1.5), two("+", "−"),
            ex("Frequency", "Hz", 1000, 0)),
    CURRENT_SOURCE("Current Source", "I", "Sources", "Current", "A", 1e-3, ValueKind.ANY, true, bnd(-3, -1.5, 3, 1.5), two("+", "−")),
    VCC("VCC Rail", "VCC", "Sources", "Voltage", "V", 5, ValueKind.ANY, true, bnd(-1, -1.3, 1, 0.2), pins(p("V", 0, 0))),
    GROUND("Ground", "GND", "Sources", "", "", Double.NaN, ValueKind.NONE, true, bnd(-1, 0, 1, 1.8), pins(p("G", 0, 0))),

    // ---- Switches ----
    SWITCH("Switch (SPST)", "S", "Switches", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -1.3, 3, 0.4), two("1", "2")),
    PUSH_BUTTON("Push Button", "SW", "Switches", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -1.8, 3, 0.2), two("1", "2")),
    SWITCH_SPDT("Switch (SPDT)", "S", "Switches", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -1.5, 3, 1.5),
            pins(p("COM", -3, 0), p("A", 3, -1), p("B", 3, 1))),

    // ---- Diodes ----
    DIODE("Diode", "D", "Diodes", "", "", Double.NaN, ValueKind.NONE, true, bnd(-3, -1.1, 3, 1.1), two("A", "K")),
    LED("LED", "D", "Diodes", "", "", Double.NaN, ValueKind.NONE, true, bnd(-3, -2, 3, 1.1), two("A", "K")),
    ZENER("Zener Diode", "D", "Diodes", "Zener voltage", "V", 5.1, ValueKind.POSITIVE, false, bnd(-3, -1.4, 3, 1.4), two("A", "K")),
    SCHOTTKY("Schottky Diode", "D", "Diodes", "", "", Double.NaN, ValueKind.NONE, true, bnd(-3, -1.1, 3, 1.1), two("A", "K")),
    PHOTODIODE("Photodiode", "D", "Diodes", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -2.1, 3, 1.1), two("A", "K")),
    BRIDGE("Bridge Rectifier", "BR", "Diodes", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -3, 3, 3),
            pins(p("~1", -3, 0), p("~2", 3, 0), p("+", 0, -3), p("−", 0, 3))),

    // ---- Transistors ----
    NPN("NPN Transistor", "Q", "Transistors", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -3, 2, 3),
            pins(p("B", -3, 0), p("C", 1, -3), p("E", 1, 3))),
    PNP("PNP Transistor", "Q", "Transistors", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -3, 2, 3),
            pins(p("B", -3, 0), p("C", 1, -3), p("E", 1, 3))),
    NMOS("N-MOSFET", "M", "Transistors", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -3, 2, 3),
            pins(p("G", -3, 0), p("D", 1, -3), p("S", 1, 3))),
    PMOS("P-MOSFET", "M", "Transistors", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -3, 2, 3),
            pins(p("G", -3, 0), p("D", 1, -3), p("S", 1, 3))),
    NJFET("N-JFET", "J", "Transistors", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -3, 2, 3),
            pins(p("G", -3, 0), p("D", 1, -3), p("S", 1, 3))),
    PJFET("P-JFET", "J", "Transistors", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -3, 2, 3),
            pins(p("G", -3, 0), p("D", 1, -3), p("S", 1, 3))),
    SCR("SCR (Thyristor)", "SCR", "Transistors", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -3, 1.4, 3),
            pins(p("A", 0, -3), p("K", 0, 3), p("G", -3, 2))),

    // ---- Integrated ----
    OPAMP("Op-Amp", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -2, 3, 2),
            pins(p("+", -3, -1), p("−", -3, 1), p("OUT", 3, 0))),
    REGULATOR("Voltage Regulator", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -2, 3, 2),
            pins(p("IN", -3, -1), p("GND", -3, 1), p("OUT", 3, 0))),
    TIMER_555("555 Timer", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -4, 3, 4),
            pins(p("GND", -3, -3), p("TRI", -3, -1), p("OUT", -3, 1), p("RES", -3, 3),
                    p("VCC", 3, -3), p("DIS", 3, -1), p("THR", 3, 1), p("CON", 3, 3))),
    BUFFER("Buffer", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -1.2, 3, 1.2), pins(p("A", -3, 0), p("Y", 3, 0))),
    AND("AND Gate", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -1.6, 3, 1.6), gate2()),
    OR("OR Gate", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -1.6, 3, 1.6), gate2()),
    NOT("NOT Gate", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -1.2, 3, 1.2), pins(p("A", -3, 0), p("Y", 3, 0))),
    NAND("NAND Gate", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -1.6, 3, 1.6), gate2()),
    NOR("NOR Gate", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -1.6, 3, 1.6), gate2()),
    XOR("XOR Gate", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -1.6, 3, 1.6), gate2()),
    XNOR("XNOR Gate", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -1.6, 3, 1.6), gate2()),
    FLIP_FLOP("D Flip-Flop", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -2, 3, 2),
            pins(p("D", -3, -1), p("CLK", -3, 1), p("Q", 3, -1), p("/Q", 3, 1))),
    COUNTER("Counter", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -2, 3, 2),
            pins(p("CLK", -3, -1), p("RST", -3, 1), p("Q0", 3, -1), p("Q1", 3, 1))),
    SHIFT_REG("Shift Register", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -2, 3, 2),
            pins(p("D", -3, -1), p("CLK", -3, 1), p("Q0", 3, -1), p("Q1", 3, 1))),
    FULL_ADDER("Full Adder", "U", "Integrated", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -3, 3, 3),
            pins(p("A", -3, -2), p("B", -3, 0), p("Ci", -3, 2), p("Σ", 3, -1), p("Co", 3, 1))),

    // ---- Measurement ----
    VOLTMETER("Voltmeter", "VM", "Measurement", "", "", Double.NaN, ValueKind.NONE, true, bnd(-3, -1.3, 3, 1.3), two("+", "−")),
    AMMETER("Ammeter", "AM", "Measurement", "", "", Double.NaN, ValueKind.NONE, true, bnd(-3, -1.3, 3, 1.3), two("+", "−")),
    MULTIMETER("Multimeter", "XMM", "Measurement", "", "", Double.NaN, ValueKind.NONE, true, bnd(-3, -2, 3, 2), two("+", "−")),
    OSCILLOSCOPE("Oscilloscope", "XSC", "Measurement", "", "", Double.NaN, ValueKind.NONE, true, bnd(-3, -2, 3, 2),
            pins(p("A", -3, -1), p("B", -3, 1), p("GND", 3, 0))),
    FUNC_GEN("Function Generator", "XFG", "Measurement", "Amplitude", "V", 5, ValueKind.POSITIVE, true, bnd(-3, -2, 3, 2),
            pins(p("+", 3, -1), p("−", 3, 1)), ex("Frequency", "Hz", 1000, 0)),
    LOGIC_PROBE("Logic Probe", "PR", "Measurement", "", "", Double.NaN, ValueKind.NONE, false, bnd(-3, -1.3, 1.3, 1.3), pins(p("P", -3, 0))),

    // ---- Indicators ----
    LAMP("Lamp", "LP", "Indicators", "Resistance", "Ω", 100, ValueKind.POSITIVE, true, bnd(-3, -1.3, 3, 1.3), two("1", "2")),
    BUZZER("Buzzer", "BZ", "Indicators", "Resistance", "Ω", 16, ValueKind.POSITIVE, true, bnd(-3, -1.3, 3, 1.3), two("+", "−")),
    SPEAKER("Speaker", "LS", "Indicators", "Impedance", "Ω", 8, ValueKind.POSITIVE, true, bnd(-3, -1.8, 1.6, 1.8), pins(p("+", -3, -1), p("−", -3, 1))),
    MOTOR("DC Motor", "MOT", "Indicators", "Winding resistance", "Ω", 10, ValueKind.POSITIVE, true, bnd(-3, -1.3, 3, 1.3), two("+", "−"));

    public enum ValueKind { NONE, POSITIVE, ANY }

    /** Optional second parameter (e.g. frequency, wiper position). max = 0 means unbounded. */
    public record Extra(String label, String unit, double def, double max) {}

    private final String displayName, refPrefix, category, valueLabel, unit;
    private final double defaultValue;
    private final ValueKind valueKind;
    private final boolean simulated;
    private final double[] bounds; // x0,y0,x1,y1 in local grid units
    private final PinDef[] pins;
    private final Extra extra;

    ComponentType(String displayName, String refPrefix, String category, String valueLabel, String unit,
                  double defaultValue, ValueKind valueKind, boolean simulated, double[] bounds, PinDef[] pins) {
        this(displayName, refPrefix, category, valueLabel, unit, defaultValue, valueKind, simulated, bounds, pins, null);
    }

    ComponentType(String displayName, String refPrefix, String category, String valueLabel, String unit,
                  double defaultValue, ValueKind valueKind, boolean simulated, double[] bounds, PinDef[] pins, Extra extra) {
        this.displayName = displayName;
        this.refPrefix = refPrefix;
        this.category = category;
        this.valueLabel = valueLabel;
        this.unit = unit;
        this.defaultValue = defaultValue;
        this.valueKind = valueKind;
        this.simulated = simulated;
        this.bounds = bounds;
        this.pins = pins;
        this.extra = extra;
    }

    private static double[] bnd(double x0, double y0, double x1, double y1) { return new double[]{x0, y0, x1, y1}; }
    private static PinDef p(String n, int x, int y) { return new PinDef(n, x, y); }
    private static PinDef[] pins(PinDef... p) { return p; }
    private static PinDef[] two(String a, String b) { return pins(p(a, -3, 0), p(b, 3, 0)); }
    private static PinDef[] gate2() { return pins(p("A", -3, -1), p("B", -3, 1), p("Y", 3, 0)); }
    private static Extra ex(String label, String unit, double def, double max) { return new Extra(label, unit, def, max); }

    public String displayName() { return displayName; }
    public String refPrefix() { return refPrefix; }
    public String category() { return category; }
    public String valueLabel() { return valueLabel.isEmpty() ? "Value" : valueLabel; }
    public String unit() { return unit; }
    public double defaultValue() { return defaultValue; }
    public ValueKind valueKind() { return valueKind; }
    /** True when the simulation engine has a model for this component. */
    public boolean simulated() { return simulated; }
    public Extra extra() { return extra; }
    public double[] bounds() { return bounds.clone(); }
    public PinDef[] pins() { return pins.clone(); }
    public PinDef pin(int i) { return pins[i]; }
    public int pinCount() { return pins.length; }
}
