package com.voltix.simulation;

import com.voltix.model.ComponentType;

import java.util.List;

/**
 * Immutable, solver-ready view of a circuit: electrical nodes plus elements wired to node indices.
 * Node 0 is the ground reference. Contains no geometry and no Swing types.
 */
public record CircuitSnapshot(long revision, int nodeCount, List<String> nodeNames,
                              List<Element> elements, List<String> warnings, List<String> errors) {

    /** nodes[i] is the node index of pin i. v1/v2 are the component's primary/secondary parameters. */
    public record Element(String id, String ref, ComponentType type, int[] nodes, double v1, double v2) {}
}
