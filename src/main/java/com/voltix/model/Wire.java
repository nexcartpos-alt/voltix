package com.voltix.model;

/** An electrical connection between two pins. Routing is derived at render time. */
public record Wire(String id, PinRef a, PinRef b) {}
