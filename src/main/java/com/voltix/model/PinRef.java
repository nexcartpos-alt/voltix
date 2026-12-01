package com.voltix.model;

/** Stable reference to a pin: owning component ID + pin index. */
public record PinRef(String componentId, int pin) {}
