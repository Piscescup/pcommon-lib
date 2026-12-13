package io.github.piscescup.pcommon.lang.number;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.OptionalInt;
import java.util.OptionalLong;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Parsing and decimal conversion for numeric values.
 * Parsing follows the JDK integer syntax, including an optional sign and no surrounding whitespace.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class NumberUtils {
    private NumberUtils() {}

    /**
     * Parses a signed decimal integer.
     *
     * @param text the input, possibly null
     * @return an empty result for missing, malformed or overflowing input
     */
    public static OptionalInt parseInt(String text) {
        return parseInt(text, 10);
    }

    /**
     * Parses a signed integer in the specified radix.
     *
     * @param text the input, possibly null
     * @param radix the base, from 2 to 36
     * @return an empty result for missing, malformed or overflowing input
     * @throws IllegalArgumentException if the radix is out of range
     */
    public static OptionalInt parseInt(String text, int radix) {
        checkRadix(radix);
        if (text == null || text.isEmpty()) return OptionalInt.empty();
        try {
            return OptionalInt.of(Integer.parseInt(text, radix));
        } catch (NumberFormatException ignored) {
            return OptionalInt.empty();
        }
    }

    /**
     * Parses a signed decimal long.
     *
     * @param text the input, possibly null
     * @return an empty result for missing, malformed or overflowing input
     */
    public static OptionalLong parseLong(String text) {
        return parseLong(text, 10);
    }

    /**
     * Parses a signed long in the specified radix.
     *
     * @param text the input, possibly null
     * @param radix the base, from 2 to 36
     * @return an empty result for missing, malformed or overflowing input
     * @throws IllegalArgumentException if the radix is out of range
     */
    public static OptionalLong parseLong(String text, int radix) {
        checkRadix(radix);
        if (text == null || text.isEmpty()) return OptionalLong.empty();
        try {
            return OptionalLong.of(Long.parseLong(text, radix));
        } catch (NumberFormatException ignored) {
            return OptionalLong.empty();
        }
    }

    private static void checkRadix(int radix) {
        if (radix < Character.MIN_RADIX || radix > Character.MAX_RADIX) {
            throw new IllegalArgumentException("Radix must be between 2 and 36");
        }
    }

    /**
     * Converts a number using its decimal representation. Integral values retain
     * their full precision. Floats and doubles use their standard decimal strings.
     *
     * @param value the non-null number
     * @return its decimal value
     * @throws NumberFormatException if the value is non-finite or its text is not a decimal number
     */
    public static BigDecimal toBigDecimal(Number value) {
        requireNonNull(value, "value");
        if (value instanceof BigDecimal decimal) return decimal;
        if (value instanceof BigInteger integer) return new BigDecimal(integer);
        if (value instanceof Integer || value instanceof Long || value instanceof Short || value instanceof Byte) {
            return BigDecimal.valueOf(value.longValue());
        }
        return new BigDecimal(value.toString());
    }
}
