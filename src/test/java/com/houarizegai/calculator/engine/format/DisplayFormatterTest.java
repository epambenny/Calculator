package com.houarizegai.calculator.engine.format;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DisplayFormatterTest {

    @ParameterizedTest
    @CsvSource({
            "0.0,0",
            "-0.0,0",
            "445.0,445",
            "-6.0,-6",
            "3.5,3.5",
            "0.30000000000000004,0.3",
            "0.1,0.1",
            "1234567890123,1234567890123",
            "1.0E15,1E+15",
            "1.5E20,1.5E+20",
            "1.0E-9,0.000000001",
            "1.0E-10,1E-10",
            "0.000001,0.000001"
    })
    void formatsNumbers(double value, String expected) {
        assertEquals(expected, DisplayFormatter.format(value));
    }

    @Test
    void usesDotDecimalSeparatorRegardlessOfLocale() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.GERMANY);
            assertEquals("1234.5", DisplayFormatter.format(1234.5));
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void rejectsNonFiniteValues() {
        assertThrows(IllegalArgumentException.class, () -> DisplayFormatter.format(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> DisplayFormatter.format(Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> DisplayFormatter.format(Double.NEGATIVE_INFINITY));
    }
}
