package com.voltix.simulation;

/** Transient analysis settings. Fixed-step backward Euler. */
public record SimulationSettings(double stopTime, int steps, boolean zeroInitialConditions) {
    public SimulationSettings {
        if (!(stopTime > 0) || !Double.isFinite(stopTime)) throw new IllegalArgumentException("Stop time must be greater than zero.");
        if (steps < 10 || steps > 50_000) throw new IllegalArgumentException("Steps must be between 10 and 50000.");
    }
    public static SimulationSettings defaults() { return new SimulationSettings(0.01, 1000, true); }
}
