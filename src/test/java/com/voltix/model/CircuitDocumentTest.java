package com.voltix.model;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class CircuitDocumentTest {
    @Test void rotationMovesPinsClockwise() {
        CircuitDocument d = new CircuitDocument();
        Component r = d.addComponent(ComponentType.RESISTOR, 10, 10);
        assertEquals(new GridPoint(7, 10), r.pin(0));
        d.rotateComponent(r.id());
        assertEquals(new GridPoint(10, 7), r.pin(0));
        assertEquals(new GridPoint(10, 13), r.pin(1));
    }
    @Test void rejectsDuplicateAndSelfWires() {
        CircuitDocument d = new CircuitDocument();
        Component a = d.addComponent(ComponentType.RESISTOR, 0, 0), b = d.addComponent(ComponentType.RESISTOR, 10, 0);
        PinRef pa = new PinRef(a.id(), 1), pb = new PinRef(b.id(), 0);
        assertTrue(d.addWire(pa, pb).isPresent());
        assertTrue(d.addWire(pb, pa).isEmpty());
        assertTrue(d.addWire(pa, pa).isEmpty());
    }
    @Test void deletingComponentRemovesItsWires() {
        CircuitDocument d = new CircuitDocument();
        Component a = d.addComponent(ComponentType.RESISTOR, 0, 0), b = d.addComponent(ComponentType.RESISTOR, 10, 0);
        d.addWire(new PinRef(a.id(), 1), new PinRef(b.id(), 0));
        d.removeComponent(a.id());
        assertTrue(d.wires().isEmpty());
    }
    @Test void undoRedoRestoresState() {
        CircuitDocument d = new CircuitDocument();
        d.checkpoint();
        Component a = d.addComponent(ComponentType.CAPACITOR, 0, 0);
        d.undo();
        assertTrue(d.components().isEmpty());
        d.redo();
        assertEquals(1, d.components().size());
        assertEquals(a.id(), d.components().get(0).id());
    }
}
