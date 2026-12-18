package com.houarizegai.calculator.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

public final class MathUtil {

    private static final int RESULT_SCALE = 10;

    private MathUtil() {
        throw new AssertionError("Constructor is not allowed");
    }

    /**
     * Sine of an angle given in radians, formatted with {@link #formatDecimal(double)}.
     *
     * @return the formatted result, or an empty Optional when the angle is NaN or infinite
     */
    public static Optional<String> sin(double radians) {
        if (Double.isNaN(radians) || Double.isInfinite(radians)) {
            return Optional.empty();
        }
        return Optional.of(formatDecimal(Math.sin(radians)));
    }

    /**
     * Formats a finite double as a plain decimal string: at most 10 decimals (HALF_UP),
     * no trailing zeros, no scientific notation and never a negative zero.
     *
     * @throws IllegalArgumentException if the value is NaN or infinite
     */
    public static String formatDecimal(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new IllegalArgumentException("Value must be finite");
        }
        return BigDecimal.valueOf(value)
                .setScale(RESULT_SCALE, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }
}
