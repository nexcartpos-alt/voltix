package com.voltix.model;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class EngineeringValueTest {
    @Test void parsesPrefixes() {
        assertEquals(6800, EngineeringValue.parse("6.8k", "Ω"), 1e-9);
        assertEquals(1e-7, EngineeringValue.parse("0.1u", "F"), 1e-18);
        assertEquals(2.2e6, EngineeringValue.parse("2.2meg", "Ω"), 1e-3);
        assertEquals(3300, EngineeringValue.parse("3.3 kΩ", "Ω"), 1e-9);
        assertEquals(5, EngineeringValue.parse("5 V", "V"), 1e-12);
    }
    @Test void rejectsGarbage() {
        assertThrows(NumberFormatException.class, () -> EngineeringValue.parse("abc", "Ω"));
        assertThrows(NumberFormatException.class, () -> EngineeringValue.parse("NaN", "Ω"));
    }
    @Test void formats() {
        assertEquals("6.8 kΩ", EngineeringValue.format(6800, "Ω"));
        assertEquals("100 nF", EngineeringValue.format(1e-7, "F"));
    }
}
