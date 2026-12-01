package com.voltix.model;

import java.util.*;

/**
 * Authoritative circuit model. No Swing, no equations.
 * Undo/redo here is snapshot-based; it is a stand-in until the command architecture (Phase 1) lands.
 */
public final class CircuitDocument {
    private record State(List<Component> components, List<Wire> wires, Map<String, Integer> counters, long nextId) {}

    private final List<Component> components = new ArrayList<>();
    private final List<Wire> wires = new ArrayList<>();
    private final Map<String, Integer> counters = new HashMap<>();
    private final Deque<State> undo = new ArrayDeque<>();
    private final Deque<State> redo = new ArrayDeque<>();
    private final List<Runnable> listeners = new ArrayList<>();
    private long nextId = 1;
    private long revision = 0, electricalRevision = 0;

    public List<Component> components() { return Collections.unmodifiableList(components); }
    public List<Wire> wires() { return Collections.unmodifiableList(wires); }
    public long revision() { return revision; }
    /** Changes only when the electrical circuit changes (not on pure moves/rotations). */
    public long electricalRevision() { return electricalRevision; }

    public void addListener(Runnable r) { listeners.add(r); }
    private void changed() { changed(true); }
    private void changed(boolean electrical) {
        revision++;
        if (electrical) electricalRevision++;
        for (Runnable r : List.copyOf(listeners)) r.run();
    }

    public Optional<Component> find(String id) {
        return components.stream().filter(c -> c.id().equals(id)).findFirst();
    }

    public Component addComponent(ComponentType type, int gx, int gy) {
        int n;
        do { n = counters.merge(type.refPrefix(), 1, Integer::sum); } while (isRefInUse(type.refPrefix() + n, null));
        Component c = new Component("c" + nextId++, type, type.refPrefix() + n, gx, gy, 0, type.defaultValue(),
                type.extra() == null ? Double.NaN : type.extra().def());
        components.add(c);
        changed();
        return c;
    }

    public void removeComponent(String id) {
        components.removeIf(c -> c.id().equals(id));
        wires.removeIf(w -> w.a().componentId().equals(id) || w.b().componentId().equals(id));
        changed();
    }

    public void moveComponent(String id, int gx, int gy) {
        find(id).ifPresent(c -> { if (c.gx() != gx || c.gy() != gy) { c.moveTo(gx, gy); changed(false); } });
    }

    public void rotateComponent(String id) { find(id).ifPresent(c -> { c.rotateCw(); changed(false); }); }

    public boolean isRefInUse(String ref, String exceptId) {
        return components.stream().anyMatch(c -> c.ref().equalsIgnoreCase(ref) && !c.id().equals(exceptId));
    }

    public void setRef(String id, String ref) { find(id).ifPresent(c -> { c.setRef(ref); changed(); }); }

    public void setValue(String id, double value) { find(id).ifPresent(c -> { c.setValue(value); changed(); }); }

    public void setValue2(String id, double value) { find(id).ifPresent(c -> { c.setValue2(value); changed(); }); }

    public boolean canAddWire(PinRef a, PinRef b) {
        if (a.equals(b) || find(a.componentId()).isEmpty() || find(b.componentId()).isEmpty()) return false;
        for (Wire w : wires) {
            if ((w.a().equals(a) && w.b().equals(b)) || (w.a().equals(b) && w.b().equals(a))) return false;
        }
        return true;
    }

    /** Adds a wire; returns empty if it would be degenerate or a duplicate. */
    public Optional<Wire> addWire(PinRef a, PinRef b) {
        if (a.equals(b) || find(a.componentId()).isEmpty() || find(b.componentId()).isEmpty()) return Optional.empty();
        for (Wire w : wires) {
            if ((w.a().equals(a) && w.b().equals(b)) || (w.a().equals(b) && w.b().equals(a))) return Optional.empty();
        }
        Wire w = new Wire("w" + nextId++, a, b);
        wires.add(w);
        changed();
        return Optional.of(w);
    }

    public void removeWire(String id) { wires.removeIf(w -> w.id().equals(id)); changed(); }

    public int wireCountAt(PinRef p) {
        int n = 0;
        for (Wire w : wires) if (w.a().equals(p) || w.b().equals(p)) n++;
        return n;
    }

    // ---- undo / redo (snapshot based) ----

    private State snapshot() {
        List<Component> cs = new ArrayList<>();
        for (Component c : components) cs.add(c.copy());
        return new State(cs, new ArrayList<>(wires), new HashMap<>(counters), nextId);
    }

    private void restore(State s) {
        components.clear(); wires.clear(); counters.clear();
        for (Component c : s.components()) components.add(c.copy());
        wires.addAll(s.wires());
        counters.putAll(s.counters());
        nextId = s.nextId();
        changed();
    }

    /** Call immediately before a user-level edit. */
    public void checkpoint() {
        undo.push(snapshot());
        redo.clear();
        while (undo.size() > 200) undo.removeLast();
    }

    public void clearHistory() { undo.clear(); redo.clear(); }

    public boolean canUndo() { return !undo.isEmpty(); }
    public boolean canRedo() { return !redo.isEmpty(); }

    public void undo() {
        if (undo.isEmpty()) return;
        redo.push(snapshot());
        restore(undo.pop());
    }

    public void redo() {
        if (redo.isEmpty()) return;
        undo.push(snapshot());
        restore(redo.pop());
    }

    public void clear() {
        checkpoint();
        components.clear(); wires.clear(); counters.clear();
        changed();
    }
}
