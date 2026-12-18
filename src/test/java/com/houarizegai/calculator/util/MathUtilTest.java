package com.houarizegai.calculator.util;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MathUtilTest {

    // Same pattern as CalculatorUI.DOUBLE_OR_NUMBER_REGEX
    private static final String DOUBLE_OR_NUMBER_REGEX = "([-]?\\d+[.]\\d*)|(\\d+)|(-\\d+)";

    @ParameterizedTest
    @CsvSource({
            "0,0",
            "1,0.8414709848",
            "0.5,0.4794255386",
            "-1,-0.8414709848",
            "30,-0.9880316241",
            "100,-0.5063656411",
            "1000000,-0.3499935022",
            "7,0.6569865987",
            "0.8414709848,0.7456241417"
    })
    void sinReferenceValuesInRadians(double radians, String expected) {
        assertEquals(Optional.of(expected), MathUtil.sin(radians));
    }

    static Stream<Arguments> piMultiples() {
        return Stream.of(
                Arguments.of(Math.PI, "0"),
                Arguments.of(Math.PI / 2, "1"),
                Arguments.of(-Math.PI, "0"),
                Arguments.of(-0.0, "0"),
                Arguments.of(-1.2246467991473532E-16, "0"),
                Arguments.of(Double.MIN_VALUE, "0")
        );
    }

    @ParameterizedTest
    @MethodSource("piMultiples")
    void sinRoundsToWholeNumberWithoutNegativeZero(double radians, String expected) {
        Optional<String> result = MathUtil.sin(radians);

        assertEquals(Optional.of(expected), result);
        assertNotEquals(Optional.of("-0"), result);
    }

    @ParameterizedTest
    @CsvSource({
            "0.00001,0.00001",
            "3.14159,0.0000026536",
            "-3.14159,-0.0000026536"
    })
    void sinOfTinyResultStaysPlainAndValid(double radians, String expected) {
        Optional<String> result = MathUtil.sin(radians);

        assertEquals(Optional.of(expected), result);
        assertTrue(Pattern.matches(DOUBLE_OR_NUMBER_REGEX, result.get()));
    }

    static Stream<Double> largeAngles() {
        return Stream.of(1e12, -1e12, 1e15, Double.MAX_VALUE);
    }

    // No exact value is asserted for huge angles: it depends on Math.sin accuracy (1 ulp) and the JDK.
    @ParameterizedTest
    @MethodSource("largeAngles")
    void sinOfLargeAngleSatisfiesInvariants(double radians) {
        Optional<String> result = MathUtil.sin(radians);

        assertTrue(result.isPresent());
        assertOutputInvariants(result.get());
    }

    static Stream<Double> sweepValues() {
        List<Double> values = new ArrayList<>();
        for (int k = -100; k <= 100; k++) {
            values.add(k * 0.5);
        }
        values.add(0.0);
        values.add(1e-5);
        values.add(-1e-5);
        values.add(Math.PI);
        values.add(-Math.PI);
        values.add(Math.PI / 2);
        values.add(1e6);
        values.add(-1e6);
        return values.stream();
    }

    @ParameterizedTest
    @MethodSource("sweepValues")
    void sinOutputInvariantsHoldOverSweep(double radians) {
        Optional<String> result = MathUtil.sin(radians);

        assertTrue(result.isPresent());
        assertOutputInvariants(result.get());
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void sinOfNonFiniteIsEmpty(double radians) {
        assertDoesNotThrow(() -> assertEquals(Optional.empty(), MathUtil.sin(radians)));
    }

    @ParameterizedTest
    @CsvSource({
            "0.5,0.5",
            "1.0,1",
            "-0.0,0",
            "5e-11,0.0000000001",
            "-5e-11,-0.0000000001",
            "4e-11,0",
            "1e-16,0",
            "100.0,100",
            "123456.789,123456.789",
            "1e20,100000000000000000000"
    })
    void formatDecimalProducesPlainRoundedText(double value, String expected) {
        assertEquals(expected, MathUtil.formatDecimal(value));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void formatDecimalRejectsNonFinite(double value) {
        assertThrows(IllegalArgumentException.class, () -> MathUtil.formatDecimal(value));
    }

    private static void assertOutputInvariants(String text) {
        assertTrue(Pattern.matches(DOUBLE_OR_NUMBER_REGEX, text), "not regex-valid: " + text);
        for (String forbidden : new String[]{"E", "e", "NaN", "Infinity"}) {
            assertFalse(text.contains(forbidden), "contains " + forbidden + ": " + text);
        }
        assertNotEquals("-0", text);
        assertNotEquals("-0.0", text);
        assertFalse(text.endsWith("."), "trailing point: " + text);

        int point = text.indexOf('.');
        if (point >= 0) {
            assertFalse(text.endsWith("0"), "trailing zero: " + text);
            assertTrue(text.length() - point - 1 <= 10, "more than 10 decimals: " + text);
        }

        double parsed = Double.parseDouble(text);
        assertTrue(parsed >= -1.0 && parsed <= 1.0, "out of range: " + text);
    }
}
