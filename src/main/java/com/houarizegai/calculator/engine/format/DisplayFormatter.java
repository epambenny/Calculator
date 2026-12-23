package com.houarizegai.calculator.engine.format;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

public final class DisplayFormatter {

    private static final MathContext PRECISION = new MathContext(15, RoundingMode.HALF_UP);
    private static final BigDecimal SCIENTIFIC_UPPER = new BigDecimal("1E15");
    private static final BigDecimal SCIENTIFIC_LOWER = new BigDecimal("1E-9");

    private DisplayFormatter() {
    }

    /**
     * Formats a finite number: rounded to 15 significant digits, no trailing zeros, '.' as decimal
     * separator regardless of locale, scientific notation only for very large or very small magnitudes.
     */
    public static String format(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new IllegalArgumentException("Cannot format non-finite value: " + value);
        }

        BigDecimal rounded = BigDecimal.valueOf(value).round(PRECISION).stripTrailingZeros();
        if (rounded.signum() == 0) {
            return "0";
        }

        BigDecimal magnitude = rounded.abs();
        if (magnitude.compareTo(SCIENTIFIC_UPPER) >= 0 || magnitude.compareTo(SCIENTIFIC_LOWER) < 0) {
            return rounded.toString();
        }
        return rounded.toPlainString();
    }
}
