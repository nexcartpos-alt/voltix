package com.voltix.model;

import com.voltix.connectivity.ConnectivityAnalyzer;
import com.voltix.simulation.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Numerical results are checked against analytic solutions. */
class SimulationEngineTest {
    private static void wire(CircuitDocument d, Component a, int pa, Component b, int pb) {
        d.addWire(new PinRef(a.id(), pa), new PinRef(b.id(), pb));
    }

    private static SimulationResult run(CircuitDocument d, double stop, int steps) {
        return SimulationEngine.run(ConnectivityAnalyzer.analyze(d), new SimulationSettings(stop, steps, true), () -> false);
    }

    @Test void voltageDivider() {
        CircuitDocument d = new CircuitDocument();
        Component v = d.addComponent(ComponentType.DC_SOURCE, 0, 0), r1 = d.addComponent(ComponentType.RESISTOR, 0, 0),
                r2 = d.addComponent(ComponentType.RESISTOR, 0, 0), g = d.addComponent(ComponentType.GROUND, 0, 0);
        wire(d, v, 0, r1, 0); wire(d, r1, 1, r2, 0); wire(d, r2, 1, g, 0); wire(d, v, 1, g, 0);
        SimulationResult r = run(d, 1e-3, 100);
        assertEquals(SimulationResult.Status.COMPLETED, r.status());
        assertEquals(2.5, r.nodeVoltages()[r.nodeNames().indexOf("R1.2")], 1e-6);
        double total = r.devices().stream().mapToDouble(SimulationResult.DeviceReport::power).sum();
        assertEquals(0, total, 1e-9); // power balance
    }

    @Test void rcChargingMatchesAnalyticCurve() {
        CircuitDocument d = new CircuitDocument();
        Component v = d.addComponent(ComponentType.DC_SOURCE, 0, 0), r = d.addComponent(ComponentType.RESISTOR, 0, 0),
                c = d.addComponent(ComponentType.CAPACITOR, 0, 0), g = d.addComponent(ComponentType.GROUND, 0, 0);
        wire(d, v, 0, r, 0); wire(d, r, 1, c, 0); wire(d, c, 1, g, 0); wire(d, v, 1, g, 0);
        SimulationResult res = run(d, 5e-3, 5000);
        double[] vc = res.traces().get("V(R1.2)");
        assertEquals(0, vc[0], 1e-3);
        assertEquals(5 * (1 - Math.exp(-1)), vc[1000], 5e-3); // t = RC = 1 ms
        assertEquals(5 * (1 - Math.exp(-5)), vc[5000], 5e-3);
    }

    @Test void rlResponse() {
        CircuitDocument d = new CircuitDocument();
        Component v = d.addComponent(ComponentType.DC_SOURCE, 0, 0), r = d.addComponent(ComponentType.RESISTOR, 0, 0),
                l = d.addComponent(ComponentType.INDUCTOR, 0, 0), g = d.addComponent(ComponentType.GROUND, 0, 0);
        d.setValue(r.id(), 100);
        wire(d, v, 0, r, 0); wire(d, r, 1, l, 0); wire(d, l, 1, g, 0); wire(d, v, 1, g, 0);
        SimulationResult res = run(d, 1e-3, 10000); // tau = L/R = 0.1 ms
        assertEquals(0.05 * (1 - Math.exp(-1)), res.traces().get("I(L1)")[1000], 1e-4);
    }

    @Test void diodeForwardDropIsPlausible() {
        CircuitDocument d = new CircuitDocument();
        Component v = d.addComponent(ComponentType.DC_SOURCE, 0, 0), r = d.addComponent(ComponentType.RESISTOR, 0, 0),
                di = d.addComponent(ComponentType.DIODE, 0, 0), g = d.addComponent(ComponentType.GROUND, 0, 0);
        wire(d, v, 0, r, 0); wire(d, r, 1, di, 0); wire(d, di, 1, g, 0); wire(d, v, 1, g, 0);
        SimulationResult res = run(d, 1e-3, 100);
        double vd = res.nodeVoltages()[res.nodeNames().indexOf("R1.2")];
        assertTrue(vd > 0.6 && vd < 0.8, "diode drop " + vd);
    }

    @Test void reportsMissingGroundAndConflictingSources() {
        CircuitDocument d = new CircuitDocument();
        Component v = d.addComponent(ComponentType.DC_SOURCE, 0, 0), r = d.addComponent(ComponentType.RESISTOR, 0, 0);
        wire(d, v, 0, r, 0); wire(d, v, 1, r, 1);
        assertEquals(SimulationResult.Status.FAILED, run(d, 1e-3, 100).status());

        CircuitDocument d2 = new CircuitDocument();
        Component a = d2.addComponent(ComponentType.DC_SOURCE, 0, 0), b = d2.addComponent(ComponentType.DC_SOURCE, 0, 0),
                g = d2.addComponent(ComponentType.GROUND, 0, 0);
        d2.setValue(b.id(), 3);
        wire(d2, a, 0, b, 0); wire(d2, a, 1, g, 0); wire(d2, b, 1, g, 0);
        SimulationResult res = run(d2, 1e-3, 100);
        assertEquals(SimulationResult.Status.FAILED, res.status());
        assertTrue(res.message().contains("singular"));
    }
}
