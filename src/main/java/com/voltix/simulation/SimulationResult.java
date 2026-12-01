package com.voltix.simulation;

import java.util.LinkedHashMap;
import java.util.List;

/** Output of one simulation run. Everything in here was computed by the solver. */
public record SimulationResult(Status status, long revision, String message, List<String> warnings,
                               List<String> nodeNames, double[] nodeVoltages,
                               List<DeviceReport> devices, List<MeterReading> meters,
                               double[] time, LinkedHashMap<String, double[]> traces, List<String> defaultTraces) {
    public enum Status { COMPLETED, FAILED, CANCELED }

    /** Operating-point report. Current flows pin 0 → pin 1 through the device; power is absorbed power (v·i). */
    public record DeviceReport(String ref, double voltage, double current, double power) {}

    /** A meter reading from the DC operating point. unit is "V" or "A". */
    public record MeterReading(String componentId, double value, String unit) {}

    public static SimulationResult failed(Status s, long rev, String msg, List<String> warnings) {
        return new SimulationResult(s, rev, msg, warnings, List.of(), new double[0], List.of(), List.of(),
                new double[0], new LinkedHashMap<>(), List.of());
    }
}
