package com.voltix.simulation;

import com.voltix.model.ComponentType;
import com.voltix.simulation.CircuitSnapshot.Element;
import com.voltix.simulation.SimulationResult.*;

import java.util.*;
import java.util.function.BooleanSupplier;

/**
 * Modified Nodal Analysis solver: DC operating point plus fixed-step backward-Euler transient analysis.
 * Linear elements are stamped directly; diodes use Newton-Raphson with SPICE-style voltage limiting.
 * No Swing, no geometry; it works only on an immutable {@link CircuitSnapshot}.
 */
public final class SimulationEngine {
    private static final double GMIN = 1e-12;
    private static final double VT = 0.025852; // thermal voltage at ~300 K
    private static final int MAX_NEWTON = 150;

    private SimulationEngine() {}

    public static SimulationResult run(CircuitSnapshot snap, SimulationSettings st, BooleanSupplier cancelled) {
        List<String> warnings = new ArrayList<>(snap.warnings());
        if (!snap.errors().isEmpty())
            return SimulationResult.failed(SimulationResult.Status.FAILED, snap.revision(), String.join("\n", snap.errors()), warnings);
        try {
            Solver s = new Solver(snap, warnings, cancelled);
            return s.runAll(st);
        } catch (Cancel c) {
            return SimulationResult.failed(SimulationResult.Status.CANCELED, snap.revision(), "Simulation canceled.", warnings);
        } catch (SimException e) {
            return SimulationResult.failed(SimulationResult.Status.FAILED, snap.revision(), e.getMessage(), warnings);
        }
    }

    // ---------------------------------------------------------------------------------------------

    private static final class SimException extends Exception { SimException(String m) { super(m); } }
    private static final class Cancel extends RuntimeException {}

    private enum Kind { R, C, L, V, I, D }

    private static final class Dev {
        Kind kind; int a, b, k = -1;
        double p1, p2;       // R: g | C: farads | L: henries | V: amplitude, frequency | I: amps | D: Is, n
        boolean sine;
        double s;            // C: previous voltage, L: previous current
        double vt, vcrit, vd; // diode
    }

    private static final class Report {
        String ref; int na, nb; Dev main; List<Dev> all = new ArrayList<>();
    }

    private record Meter(String id, boolean ammeter, Dev dev, int na, int nb) {}
    private record Scope(String ref, int a, int b, int gnd) {}

    private static final class Solver {
        final CircuitSnapshot snap;
        final List<String> warnings;
        final BooleanSupplier cancelled;
        final List<Dev> devs = new ArrayList<>();
        final List<Report> reports = new ArrayList<>();
        final List<Meter> meters = new ArrayList<>();
        final List<Scope> scopes = new ArrayList<>();
        final int nNodes;
        int size;
        boolean nonlinear;
        List<Integer> usedCache = List.of();

        Solver(CircuitSnapshot snap, List<String> warnings, BooleanSupplier cancelled) throws SimException {
            this.snap = snap; this.warnings = warnings; this.cancelled = cancelled;
            this.nNodes = snap.nodeCount() - 1;
            build();
        }

        // ----- model construction -----
        private Dev add(Kind k, int a, int b, double p1, double p2) {
            Dev d = new Dev(); d.kind = k; d.a = a; d.b = b; d.p1 = p1; d.p2 = p2;
            devs.add(d);
            return d;
        }

        private Report report(String ref, int na, int nb, Dev main, Dev... all) {
            Report r = new Report(); r.ref = ref; r.na = na; r.nb = nb; r.main = main; r.all.addAll(List.of(all));
            reports.add(r);
            return r;
        }

        private Dev diode(Element e, double is, double n) {
            Dev d = add(Kind.D, e.nodes()[0], e.nodes()[1], is, n);
            d.vt = n * VT;
            d.vcrit = d.vt * Math.log(d.vt / (Math.sqrt(2) * is));
            nonlinear = true;
            report(e.ref(), d.a, d.b, d, d);
            return d;
        }

        private double positive(Element e, double v, String what) throws SimException {
            if (!(v > 0) || !Double.isFinite(v)) throw new SimException(e.ref() + ": " + what + " must be greater than zero.");
            return v;
        }

        private void build() throws SimException {
            for (Element e : snap.elements()) {
                int[] n = e.nodes();
                switch (e.type()) {
                    case RESISTOR, LAMP, THERMISTOR, LDR, BUZZER, SPEAKER, MOTOR -> {
                        Dev d = add(Kind.R, n[0], n[1], 1.0 / positive(e, e.v1(), "resistance"), 0);
                        report(e.ref(), n[0], n[1], d, d);
                    }
                    case POTENTIOMETER -> {
                        double r = positive(e, e.v1(), "resistance");
                        double x = Math.min(0.999, Math.max(0.001, e.v2()));
                        Dev d1 = add(Kind.R, n[0], n[2], 1.0 / (r * x), 0);
                        Dev d2 = add(Kind.R, n[2], n[1], 1.0 / (r * (1 - x)), 0);
                        report(e.ref(), n[0], n[1], d1, d1, d2);
                    }
                    case CAPACITOR, ELECTROLYTIC -> {
                        Dev d = add(Kind.C, n[0], n[1], positive(e, e.v1(), "capacitance"), 0);
                        report(e.ref(), n[0], n[1], d, d);
                    }
                    case INDUCTOR -> {
                        Dev d = add(Kind.L, n[0], n[1], positive(e, e.v1(), "inductance"), 0);
                        report(e.ref(), n[0], n[1], d, d);
                    }
                    case DC_SOURCE -> { Dev d = add(Kind.V, n[0], n[1], e.v1(), 0); report(e.ref(), n[0], n[1], d, d); }
                    case AC_SOURCE, FUNC_GEN -> {
                        Dev d = add(Kind.V, n[0], n[1], positive(e, e.v1(), "amplitude"), positive(e, e.v2(), "frequency"));
                        d.sine = true;
                        report(e.ref(), n[0], n[1], d, d);
                    }
                    case VCC -> { Dev d = add(Kind.V, n[0], 0, e.v1(), 0); report(e.ref(), n[0], 0, d, d); }
                    case CURRENT_SOURCE -> { Dev d = add(Kind.I, n[0], n[1], e.v1(), 0); report(e.ref(), n[0], n[1], d, d); }
                    case AMMETER -> {
                        Dev d = add(Kind.V, n[0], n[1], 0, 0);
                        report(e.ref(), n[0], n[1], d, d);
                        meters.add(new Meter(e.id(), true, d, n[0], n[1]));
                    }
                    case VOLTMETER, MULTIMETER -> {
                        Dev d = add(Kind.R, n[0], n[1], 1e-7, 0); // 10 MΩ input resistance
                        report(e.ref(), n[0], n[1], d, d);
                        meters.add(new Meter(e.id(), false, d, n[0], n[1]));
                    }
                    case OSCILLOSCOPE -> scopes.add(new Scope(e.ref(), n[0], n[1], n[2]));
                    case DIODE -> diode(e, 1e-14, 1.0);
                    case LED -> diode(e, 1e-20, 1.8);
                    case SCHOTTKY -> diode(e, 1e-8, 1.05);
                    default -> warnings.add(e.ref() + " (" + e.type().displayName()
                            + ") has no simulation model yet; it is ignored and treated as an open circuit.");
                }
            }
            if (devs.isEmpty()) throw new SimException("Nothing to simulate. Add sources and components and wire them up.");

            int branches = 0;
            for (Dev d : devs) if (d.kind == Kind.V || d.kind == Kind.L) d.k = nNodes + branches++;
            size = nNodes + branches;

            checkGroundPaths();
        }

        /** Every node touched by an element must have some topological path to ground. */
        private void checkGroundPaths() throws SimException {
            int[] p = new int[snap.nodeCount()];
            for (int i = 0; i < p.length; i++) p[i] = i;
            boolean[] used = new boolean[p.length];
            for (Dev d : devs) { union(p, d.a, d.b); used[d.a] = true; used[d.b] = true; }
            List<String> bad = new ArrayList<>();
            for (int i = 1; i < p.length; i++)
                if (used[i] && find(p, i) != find(p, 0)) bad.add(snap.nodeNames().get(i));
            if (!bad.isEmpty())
                throw new SimException("Part of the circuit has no connection to ground (near "
                        + String.join(", ", bad.subList(0, Math.min(4, bad.size()))) + "). Connect it to the ground symbol.");
        }

        private static int find(int[] p, int x) { while (p[x] != x) { p[x] = p[p[x]]; x = p[x]; } return x; }
        private static void union(int[] p, int a, int b) { p[find(p, a)] = find(p, b); }

        // ----- stamping -----
        private static double v(double[] x, int node) { return node == 0 ? 0 : x[node - 1]; }

        private void g(double[][] A, int a, int b, double g) {
            if (a > 0) A[a - 1][a - 1] += g;
            if (b > 0) A[b - 1][b - 1] += g;
            if (a > 0 && b > 0) { A[a - 1][b - 1] -= g; A[b - 1][a - 1] -= g; }
        }

        private void inject(double[] z, int node, double i) { if (node > 0) z[node - 1] += i; }

        private double source(Dev d, double t, double scale) {
            return d.sine ? d.p1 * Math.sin(2 * Math.PI * d.p2 * t) * scale : d.p1 * scale;
        }

        private static double pnjlim(double vnew, double vold, double vt, double vcrit) {
            if (vnew > vcrit && Math.abs(vnew - vold) > 2 * vt) {
                if (vold > 0) {
                    double arg = (vnew - vold) / vt;
                    vnew = arg > 0 ? vold + vt * (2 + Math.log(arg - 2)) : vold - vt * (2 + Math.log(2 - arg));
                } else vnew = vt * Math.log(vnew / vt);
            }
            return vnew;
        }

        private static double diodeI(Dev d, double vd) { return d.p1 * (Math.exp(Math.min(vd / d.vt, 80)) - 1); }
        private static double diodeG(Dev d, double vd) { return d.p1 / d.vt * Math.exp(Math.min(vd / d.vt, 80)); }

        private void assemble(double[][] A, double[] z, double t, double dt, boolean tran, double scale, double[] xg) {
            for (int i = 0; i < nNodes; i++) A[i][i] += GMIN;
            for (Dev d : devs) {
                switch (d.kind) {
                    case R -> g(A, d.a, d.b, d.p1);
                    case C -> {
                        if (tran) { double gc = d.p1 / dt; g(A, d.a, d.b, gc); inject(z, d.a, gc * d.s); inject(z, d.b, -gc * d.s); }
                    }
                    case L -> {
                        stampBranch(A, d);
                        if (tran) { double r = d.p1 / dt; A[d.k][d.k] -= r; z[d.k] += -r * d.s; }
                    }
                    case V -> { stampBranch(A, d); z[d.k] += source(d, t, scale); }
                    case I -> { double i = d.p1 * scale; inject(z, d.a, -i); inject(z, d.b, i); }
                    case D -> {
                        double vx = v(xg, d.a) - v(xg, d.b);
                        double vd = pnjlim(vx, d.vd, d.vt, d.vcrit);
                        d.vd = vd;
                        double gd = diodeG(d, vd) + GMIN, id = diodeI(d, vd);
                        double ieq = id - diodeG(d, vd) * vd;
                        g(A, d.a, d.b, gd);
                        inject(z, d.a, -ieq); inject(z, d.b, ieq);
                    }
                }
            }
        }

        private void stampBranch(double[][] A, Dev d) {
            if (d.a > 0) { A[d.a - 1][d.k] += 1; A[d.k][d.a - 1] += 1; }
            if (d.b > 0) { A[d.b - 1][d.k] -= 1; A[d.k][d.b - 1] -= 1; }
        }

        private double[] newton(double t, double dt, boolean tran, double scale, double[] guess) throws SimException {
            double[] x = guess.clone();
            int iters = nonlinear ? MAX_NEWTON : 1;
            for (int it = 0; it < iters; it++) {
                double[][] A = new double[size][size];
                double[] z = new double[size];
                assemble(A, z, t, dt, tran, scale, x);
                double[] xn = gauss(A, z);
                if (!nonlinear) return xn;
                boolean ok = true;
                for (int i = 0; i < size && ok; i++)
                    if (Math.abs(xn[i] - x[i]) > 1e-9 + 1e-6 * Math.max(Math.abs(xn[i]), Math.abs(x[i]))) ok = false;
                for (Dev d : devs) {
                    if (d.kind != Kind.D || !ok) continue;
                    double vx = v(xn, d.a) - v(xn, d.b);
                    if (Math.abs(vx - d.vd) > 1e-9 + 1e-6 * Math.abs(vx)) ok = false;
                }
                x = xn;
                if (ok) return x;
            }
            throw new SimException("The solver did not converge (nonlinear diode equations). Check for unrealistic source values or loops.");
        }

        private double[] gauss(double[][] A, double[] b) throws SimException {
            int n = b.length;
            for (int col = 0; col < n; col++) {
                int piv = col; double max = Math.abs(A[col][col]);
                for (int r = col + 1; r < n; r++) if (Math.abs(A[r][col]) > max) { max = Math.abs(A[r][col]); piv = r; }
                if (!(max > 1e-14))
                    throw new SimException("The circuit matrix is singular.\n\nPossible causes:\n"
                            + "- Conflicting ideal voltage sources, or a loop made only of voltage sources and inductors.\n"
                            + "- A floating or underdetermined part of the circuit.");
                double[] tr = A[col]; A[col] = A[piv]; A[piv] = tr;
                double tb = b[col]; b[col] = b[piv]; b[piv] = tb;
                for (int r = col + 1; r < n; r++) {
                    double f = A[r][col] / A[col][col];
                    if (f == 0) continue;
                    for (int c = col; c < n; c++) A[r][c] -= f * A[col][c];
                    b[r] -= f * b[col];
                }
            }
            double[] x = new double[n];
            for (int r = n - 1; r >= 0; r--) {
                double s = b[r];
                for (int c = r + 1; c < n; c++) s -= A[r][c] * x[c];
                x[r] = s / A[r][r];
                if (!Double.isFinite(x[r])) throw new SimException("The solver produced a non-finite value.");
            }
            return x;
        }

        // ----- analyses -----
        private double[] dcOperatingPoint() throws SimException {
            double[] x = new double[size];
            for (Dev d : devs) d.vd = 0;
            try { return newton(0, 0, false, 1.0, x); }
            catch (SimException first) {
                if (!nonlinear) throw first;
                for (Dev d : devs) d.vd = 0;
                x = new double[size];
                for (int step = 1; step <= 20; step++) x = newton(0, 0, false, step / 20.0, x); // source stepping
                return x;
            }
        }

        private double current(Dev d, double[] x, double dt, boolean tran) {
            return switch (d.kind) {
                case R -> (v(x, d.a) - v(x, d.b)) * d.p1;
                case C -> tran ? d.p1 / dt * ((v(x, d.a) - v(x, d.b)) - d.s) : 0;
                case L, V -> x[d.k];
                case I -> d.p1;
                case D -> diodeI(d, v(x, d.a) - v(x, d.b));
            };
        }

        SimulationResult runAll(SimulationSettings st) throws SimException {
            double[] dc = dcOperatingPoint();

            // operating-point tables
            List<Integer> usedNodes = usedNodes();
            usedCache = usedNodes;
            List<String> names = new ArrayList<>();
            double[] nv = new double[usedNodes.size()];
            for (int i = 0; i < nv.length; i++) { names.add(snap.nodeNames().get(usedNodes.get(i))); nv[i] = v(dc, usedNodes.get(i)); }
            List<DeviceReport> devReports = new ArrayList<>();
            for (Report r : reports) {
                double volt = v(dc, r.na) - v(dc, r.nb);
                double power = 0;
                for (Dev d : r.all) power += (v(dc, d.a) - v(dc, d.b)) * current(d, dc, 0, false);
                devReports.add(new DeviceReport(r.ref, volt, current(r.main, dc, 0, false), power));
            }
            List<MeterReading> readings = new ArrayList<>();
            for (Meter m : meters)
                readings.add(m.ammeter() ? new MeterReading(m.id(), current(m.dev(), dc, 0, false), "A")
                        : new MeterReading(m.id(), v(dc, m.na()) - v(dc, m.nb()), "V"));

            // transient
            int steps = st.steps();
            double dt = st.stopTime() / steps;
            LinkedHashMap<String, double[]> traces = new LinkedHashMap<>();
            for (int n : usedNodes) traces.put("V(" + snap.nodeNames().get(n) + ")", new double[steps + 1]);
            for (Report r : reports) traces.put("I(" + r.ref + ")", new double[steps + 1]);
            List<String> defaults = new ArrayList<>();
            for (Scope sc : scopes) {
                String ca = sc.ref() + " ch A", cb = sc.ref() + " ch B";
                traces.put(ca, new double[steps + 1]);
                defaults.add(ca);
                if (usedNodes.contains(sc.b())) { traces.put(cb, new double[steps + 1]); defaults.add(cb); }
            }
            if (scopes.isEmpty()) for (String k : traces.keySet()) { if (k.startsWith("V(") && defaults.size() < 4) defaults.add(k); }

            double[] time = new double[steps + 1];
            double[] x;
            if (st.zeroInitialConditions()) {
                for (Dev d : devs) if (d.kind == Kind.C || d.kind == Kind.L) d.s = 0;
                for (Dev d : devs) d.vd = 0;
                double dt0 = st.stopTime() * 1e-9;
                x = newton(0, dt0, true, 1.0, new double[size]);
                record(traces, 0, x, dt0, true);
            } else {
                x = dc;
                for (Dev d : devs) { if (d.kind == Kind.C) d.s = v(dc, d.a) - v(dc, d.b); if (d.kind == Kind.L) d.s = dc[d.k]; }
                record(traces, 0, x, dt, false);
            }
            for (int n = 1; n <= steps; n++) {
                if ((n & 63) == 0 && cancelled.getAsBoolean()) throw new Cancel();
                double t = n * dt;
                time[n] = t;
                x = newton(t, dt, true, 1.0, x);
                record(traces, n, x, dt, true);
                for (Dev d : devs) { if (d.kind == Kind.C) d.s = v(x, d.a) - v(x, d.b); if (d.kind == Kind.L) d.s = x[d.k]; }
            }
            String msg = String.format(Locale.ROOT, "Completed: %d nodes, %d devices, %d time steps.", usedNodes.size(), reports.size(), steps);
            return new SimulationResult(SimulationResult.Status.COMPLETED, snap.revision(), msg, List.copyOf(warnings),
                    names, nv, devReports, readings, time, traces, defaults);
        }

        private List<Integer> usedNodes() {
            TreeSet<Integer> set = new TreeSet<>();
            for (Dev d : devs) { if (d.a > 0) set.add(d.a); if (d.b > 0) set.add(d.b); }
            for (Scope s : scopes) { if (s.a() > 0) set.add(s.a()); }
            return new ArrayList<>(set);
        }

        private void record(LinkedHashMap<String, double[]> traces, int i, double[] x, double dt, boolean tran) {
            for (int n : usedCache) traces.get("V(" + snap.nodeNames().get(n) + ")")[i] = v(x, n);
            for (Report r : reports) traces.get("I(" + r.ref + ")")[i] = current(r.main, x, dt, tran);
            for (Scope s : scopes) {
                double[] a = traces.get(s.ref() + " ch A"), b = traces.get(s.ref() + " ch B");
                a[i] = v(x, s.a()) - v(x, s.gnd());
                if (b != null) b[i] = v(x, s.b()) - v(x, s.gnd());
            }
        }
    }
}
