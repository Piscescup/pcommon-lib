package io.github.piscescup.pcommon.lang.number;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.OptionalInt;
import java.util.OptionalLong;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Utility methods for non-throwing integer parsing and {@link BigDecimal}
 * conversion.
 *
 * <p>Parsing methods follow {@link Integer#parseInt(String, int)} and
 * {@link Long#parseLong(String, int)} syntax: an optional leading sign, digits
 * valid for the radix, and no surrounding whitespace. {@code null}, empty,
 * malformed, or overflowing inputs yield an empty {@link OptionalInt} or
 * {@link OptionalLong}. A radix outside
 * [{@link Character#MIN_RADIX}, {@link Character#MAX_RADIX}] throws
 * {@link IllegalArgumentException} even when the input string is {@code null}
 * or empty.
 *
 * <p>{@link #toBigDecimal(Number)} requires a non-null argument
 * ({@link NullPointerException}) and converts values using their exact decimal
 * representation for {@link BigDecimal}, {@link BigInteger}, {@link Byte},
 * {@link Short}, {@link Integer}, and {@link Long}. Other {@link Number}
 * subtypes (including {@link Float} and {@link Double}) are parsed from
 * {@link Object#toString()}, throwing {@link NumberFormatException} for
 * non-finite values or non-decimal text.
 *
 * <pre>{@code
 * OptionalInt port = NumberUtils.parseInt("8080");       // OptionalInt[8080]
 * OptionalInt hex  = NumberUtils.parseInt("ff", 16);     // OptionalInt[255]
 * OptionalLong bad = NumberUtils.parseLong(" 42 ");      // OptionalLong.empty()
 * BigDecimal exact = NumberUtils.toBigDecimal(123456L);  // 123456
 * }</pre>
 *
 * <p>This class cannot be instantiated, holds no mutable state, and is thread-safe.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class NumberUtils {
    private NumberUtils() {
    }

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
     * @param text  the input, possibly null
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
     * @param text  the input, possibly null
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
