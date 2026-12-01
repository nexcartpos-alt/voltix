package com.voltix.connectivity;

import com.voltix.model.*;
import com.voltix.simulation.CircuitSnapshot;

import java.util.*;

/**
 * Turns the drawn circuit into an electrical topology: wires and ground symbols are merged
 * with union-find into nodes. Geometry is never consulted, only explicit pin references.
 */
public final class ConnectivityAnalyzer {
    private ConnectivityAnalyzer() {}

    public static CircuitSnapshot analyze(CircuitDocument doc) {
        List<Component> comps = doc.components();
        Map<PinRef, Integer> idx = new HashMap<>();
        List<PinRef> pins = new ArrayList<>();
        for (Component c : comps)
            for (int i = 0; i < c.type().pinCount(); i++) { PinRef r = new PinRef(c.id(), i); idx.put(r, pins.size()); pins.add(r); }

        int[] parent = new int[pins.size()];
        for (int i = 0; i < parent.length; i++) parent[i] = i;

        for (Wire w : doc.wires()) {
            Integer a = idx.get(w.a()), b = idx.get(w.b());
            if (a != null && b != null) union(parent, a, b);
        }
        int groundPin = -1;
        for (Component c : comps) {
            if (c.type() != ComponentType.GROUND) continue;
            int p = idx.get(new PinRef(c.id(), 0));
            if (groundPin < 0) groundPin = p; else union(parent, groundPin, p);
        }

        List<String> errors = new ArrayList<>(), warnings = new ArrayList<>();
        if (groundPin < 0) errors.add("No ground reference. Add a Ground symbol and connect it to the circuit.");

        // node numbering: ground = 0, others in order of first pin
        Map<Integer, Integer> nodeOfRoot = new LinkedHashMap<>();
        if (groundPin >= 0) nodeOfRoot.put(find(parent, groundPin), 0);
        List<String> names = new ArrayList<>();
        names.add("GND");
        int[] pinCount = new int[pins.size()];
        for (int i = 0; i < pins.size(); i++) pinCount[find(parent, i)]++;
        for (int i = 0; i < pins.size(); i++) {
            int root = find(parent, i);
            if (!nodeOfRoot.containsKey(root)) {
                nodeOfRoot.put(root, names.size());
                PinRef r = pins.get(i);
                Component c = byId(comps, r.componentId());
                names.add(c.ref() + "." + c.type().pin(r.pin()).name());
            }
        }

        List<CircuitSnapshot.Element> elements = new ArrayList<>();
        for (Component c : comps) {
            if (c.type() == ComponentType.GROUND) continue;
            int[] nodes = new int[c.type().pinCount()];
            for (int i = 0; i < nodes.length; i++) {
                int pi = idx.get(new PinRef(c.id(), i));
                nodes[i] = nodeOfRoot.get(find(parent, pi));
                if (pinCount[find(parent, pi)] == 1 && c.type().simulated())
                    warnings.add(c.ref() + "." + c.type().pin(i).name() + " is not connected.");
            }
            elements.add(new CircuitSnapshot.Element(c.id(), c.ref(), c.type(), nodes, c.value(), c.value2()));
        }
        return new CircuitSnapshot(doc.electricalRevision(), names.size(), List.copyOf(names),
                List.copyOf(elements), List.copyOf(warnings), List.copyOf(errors));
    }

    private static Component byId(List<Component> cs, String id) {
        for (Component c : cs) if (c.id().equals(id)) return c;
        throw new IllegalStateException("Broken reference: " + id);
    }

    private static int find(int[] p, int x) { while (p[x] != x) { p[x] = p[p[x]]; x = p[x]; } return x; }
    private static void union(int[] p, int a, int b) { p[find(p, a)] = find(p, b); }
}
