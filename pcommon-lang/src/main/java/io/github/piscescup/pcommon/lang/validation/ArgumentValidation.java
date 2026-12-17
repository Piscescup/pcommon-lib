package io.github.piscescup.pcommon.lang.validation;

import io.github.piscescup.pcommon.lang.range.Range;

import java.util.function.Supplier;

/**
 * Utility class for validating arguments.
 *
 * <p>
 * Each validation method throws {@link IllegalArgumentException}
 * when a constraint is violated.
 *
 * <h2>Example</h2>
 * <pre>{@code
 * public void setSize(int size) {
 *     ArgumentValidation.requiresPositive(size);
 *     this.size = size;
 * }
 *
 * public void setTimeoutMillis(long timeoutMillis) {
 *     ArgumentValidation.requiresPositive(
 *         timeoutMillis,
 *         () -> "Timeout must be > 0 but was: " + timeoutMillis
 *     );
 *     this.timeoutMillis = timeoutMillis;
 * }
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ArgumentValidation {

    private ArgumentValidation() {
        throw new UnsupportedOperationException(
            "No instance of " + ArgumentValidation.class.getCanonicalName() + " for you."
        );
    }

    /**
     * Requires at least one non-whitespace character.
     *
     * @param value the text to check
     * @throws IllegalArgumentException if the text is null, empty or blank
     */
    public static void requiresNotBlank(CharSequence value) {
        requiresNotBlank(value, "Text must not be blank.");
    }

    /**
     * Requires non-blank text with a custom failure message.
     *
     * @param value   the text to check
     * @param message the failure message
     * @throws IllegalArgumentException if the text is null, empty or blank
     */
    public static void requiresNotBlank(CharSequence value, String message) {
        requiresTrue(value != null && !value.toString().isBlank(), message);
    }

    /**
     * Requires non-blank text and builds the message only on failure.
     *
     * @param value    the text to check
     * @param supplier the failure message supplier
     * @throws IllegalArgumentException if the text is null, empty or blank
     */
    public static void requiresNotBlank(CharSequence value, Supplier<String> supplier) {
        requiresTrue(value != null && !value.toString().isBlank(), supplier);
    }

    /**
     * Tests an argument against the bounds and ordering of a range.
     *
     * @param value the argument to check
     * @param range the permitted range
     * @param <T>   the argument type
     * @throws IllegalArgumentException if the value is null or outside the range
     */
    public static <T> void requiresInRange(T value, Range<? super T> range) {
        requiresInRange(value, range, () -> "Value must be in " + range);
    }

    /**
     * Requires a value in the given range with a custom failure message.
     *
     * @param value   the argument to check
     * @param range   the permitted range
     * @param message the failure message
     * @param <T>     the argument type
     * @throws IllegalArgumentException if the value is null or outside the range
     */
    public static <T> void requiresInRange(T value, Range<? super T> range, String message) {
        requiresTrue(range.contains(value), message);
    }

    /**
     * Requires a value in the given range and builds the message only on failure.
     *
     * @param value    the argument to check
     * @param range    the permitted range
     * @param supplier the failure message supplier
     * @param <T>      the argument type
     * @throws IllegalArgumentException if the value is null or outside the range
     */
    public static <T> void requiresInRange(T value, Range<? super T> range, Supplier<String> supplier) {
        requiresTrue(range.contains(value), supplier);
    }

    /**
     * Ensures that the given expression is {@code true}.
     *
     * @param expression the expression to validate
     * @throws IllegalArgumentException if {@code expression} is {@code false}
     */
    public static void requiresTrue(boolean expression) {
        if (!expression) {
            throw new IllegalArgumentException("Expression must be true.");
        }
    }

    /**
     * Ensures that the given expression is {@code true}.
     *
     * @param expression the expression to validate
     * @param message    custom error message
     * @throws IllegalArgumentException if {@code expression} is {@code false}
     */
    public static void requiresTrue(boolean expression, String message) {
        if (!expression) {
            throw new IllegalArgumentException(message);
        }
    }

    /**
     * Ensures that the given expression is {@code true}.
     *
     * <p>
     * The message supplier is only invoked if validation fails.
     *
     * @param expression the expression to validate
     * @param supplier   supplies the error message lazily
     * @throws IllegalArgumentException if {@code expression} is {@code false}
     */
    public static void requiresTrue(boolean expression, Supplier<String> supplier) {
        if (!expression) {
            throw new IllegalArgumentException(supplier.get());
        }
    }

    /**
     * Ensures that the given expression is {@code false}.
     *
     * @param expression the expression to validate
     * @throws IllegalArgumentException if {@code expression} is {@code true}
     */
    public static void requiresFalse(boolean expression) {
        if (expression) {
            throw new IllegalArgumentException("Expression must be false.");
        }
    }

    /**
     * Ensures that the given expression is {@code false}.
     *
     * @param expression the expression to validate
     * @param message    custom error message
     * @throws IllegalArgumentException if {@code expression} is {@code true}
     */
    public static void requiresFalse(boolean expression, String message) {
        if (expression) {
            throw new IllegalArgumentException(message);
        }
    }

    /**
     * Ensures that the given expression is {@code false}.
     *
     * <p>
     * The message supplier is evaluated only when validation fails.
     *
     * @param expression the expression to validate
     * @param supplier   supplies the error message lazily
     * @throws IllegalArgumentException if {@code expression} is {@code true}
     */
    public static void requiresFalse(boolean expression, Supplier<String> supplier) {
        if (expression) {
            throw new IllegalArgumentException(supplier.get());
        }
    }


    /**
     * Ensures that the given integer is strictly positive ({@code > 0}).
     *
     * @param number the value to validate
     * @throws IllegalArgumentException if {@code number <= 0}
     */
    public static void requiresPositive(int number) {
        requiresPositive((long) number);
    }

    /**
     * Ensures that the given integer is strictly positive ({@code > 0}).
     *
     * @param number  the value to validate
     * @param message custom error message
     * @throws IllegalArgumentException if {@code number <= 0}
     */
    public static void requiresPositive(int number, String message) {
        requiresPositive((long) number, message);
    }

    /**
     * Ensures that the given integer is strictly positive ({@code > 0}).
     *
     * <p>
     * The message supplier is invoked only if validation fails.
     *
     * @param number   the value to validate
     * @param supplier supplies the error message lazily
     * @throws IllegalArgumentException if {@code number <= 0}
     */
    public static void requiresPositive(int number, Supplier<String> supplier) {
        requiresPositive((long) number, supplier);
    }

    /**
     * Ensures that the given value is strictly positive ({@code > 0}).
     *
     * @param number the value to validate
     * @throws IllegalArgumentException if {@code number <= 0}
     */
    public static void requiresPositive(long number) {
        requiresPositive(number, "Value must be positive.");
    }

    /**
     * Ensures that the given value is strictly positive ({@code > 0}).
     *
     * @param number  the value to validate
     * @param message custom error message
     * @throws IllegalArgumentException if {@code number <= 0}
     */
    public static void requiresPositive(long number, String message) {
        requiresTrue(number > 0, message);
    }

    /**
     * Ensures that the given value is strictly positive ({@code > 0}).
     *
     * <p>The message supplier is evaluated only when validation fails.
     *
     * @param number   the value to validate
     * @param supplier supplies the error message lazily
     * @throws IllegalArgumentException if {@code number <= 0}
     */
    public static void requiresPositive(long number, Supplier<String> supplier) {
        requiresTrue(number > 0, supplier);
    }


    /**
     * Ensures that the given integer is strictly negative ({@code < 0}).
     *
     * @param number the value to validate
     * @throws IllegalArgumentException if {@code number >= 0}
     */
    public static void requiresNegative(int number) {
        requiresNegative((long) number);
    }

    /**
     * Ensures that the given integer is strictly negative ({@code < 0}).
     *
     * @param number  the value to validate
     * @param message custom error message
     * @throws IllegalArgumentException if {@code number >= 0}
     */
    public static void requiresNegative(int number, String message) {
        requiresNegative((long) number, message);
    }

    /**
     * Ensures that the given integer is strictly negative ({@code < 0}).
     *
     * @param number   the value to validate
     * @param supplier supplies the error message lazily
     * @throws IllegalArgumentException if {@code number >= 0}
     */
    public static void requiresNegative(int number, Supplier<String> supplier) {
        requiresNegative((long) number, supplier);
    }

    /**
     * Ensures that the given value is strictly negative ({@code < 0}).
     *
     * @param number the value to validate
     * @throws IllegalArgumentException if {@code number >= 0}
     */
    public static void requiresNegative(long number) {
        requiresNegative(number, "Value must be negative.");
    }

    /**
     * Ensures that the given value is strictly negative ({@code < 0}).
     *
     * @param number  the value to validate
     * @param message custom error message
     * @throws IllegalArgumentException if {@code number >= 0}
     */
    public static void requiresNegative(long number, String message) {
        requiresTrue(number < 0, message);
    }

    /**
     * Ensures that the given value is strictly negative ({@code < 0}).
     *
     * <p>The message supplier is evaluated only when validation fails.
     *
     * @param number   the value to validate
     * @param supplier supplies the error message lazily
     * @throws IllegalArgumentException if {@code number >= 0}
     */
    public static void requiresNegative(long number, Supplier<String> supplier) {
        requiresTrue(number < 0, supplier);
    }


    /**
     * Ensures that the given integer is non-negative ({@code >= 0}).
     *
     * @param number the value to validate
     * @throws IllegalArgumentException if {@code number < 0}
     */
    public static void requiresNonNegative(int number) {
        requiresNonNegative((long) number);
    }

    /**
     * Ensures that the given value is non-negative ({@code >= 0}).
     *
     * @param number the value to validate
     * @throws IllegalArgumentException if {@code number < 0}
     */
    public static void requiresNonNegative(long number) {
        requiresTrue(number >= 0, "Value must be non-negative.");
    }

    /**
     * Ensures that the given integer is non-positive ({@code <= 0}).
     *
     * @param number the value to validate
     * @throws IllegalArgumentException if {@code number > 0}
     */
    public static void requiresNonPositive(int number) {
        requiresNonPositive((long) number);
    }

    /**
     * Ensures that the given value is non-positive ({@code <= 0}).
     *
     * @param number the value to validate
     * @throws IllegalArgumentException if {@code number > 0}
     */
    public static void requiresNonPositive(long number) {
        requiresTrue(number <= 0, "Value must be non-positive.");
    }

    /**
     * Ensures that the value is in the half-open range {@code [minInclusive, maxExclusive)}.
     *
     * @param value        the value to validate
     * @param minInclusive the inclusive lower bound
     * @param maxExclusive the exclusive upper bound
     * @throws IllegalArgumentException if the value is outside the range or
     *                                  {@code minInclusive >= maxExclusive}
     */
    public static void requiresInRange(int value, int minInclusive, int maxExclusive) {
        requiresInRange((long) value, minInclusive, maxExclusive);
    }

    /**
     * Ensures that the value is in the half-open range {@code [minInclusive, maxExclusive)}.
     *
     * @param value        the value to validate
     * @param minInclusive the inclusive lower bound
     * @param maxExclusive the exclusive upper bound
     * @param message      custom error message
     * @throws IllegalArgumentException if the value is outside the range or
     *                                  {@code minInclusive >= maxExclusive}
     */
    public static void requiresInRange(int value, int minInclusive, int maxExclusive, String message) {
        requiresInRange((long) value, minInclusive, maxExclusive, message);
    }

    /**
     * Ensures that the value is in the half-open range {@code [minInclusive, maxExclusive)}.
     *
     * <p>The message supplier is evaluated only when validation fails.
     *
     * @param value        the value to validate
     * @param minInclusive the inclusive lower bound
     * @param maxExclusive the exclusive upper bound
     * @param supplier     supplies the error message lazily
     * @throws IllegalArgumentException if the value is outside the range or
     *                                  {@code minInclusive >= maxExclusive}
     */
    public static void requiresInRange(int value, int minInclusive, int maxExclusive, Supplier<String> supplier) {
        requiresInRange((long) value, minInclusive, maxExclusive, supplier);
    }

    /**
     * Ensures that the value is in the half-open range {@code [minInclusive, maxExclusive)}.
     *
     * @param value        the value to validate
     * @param minInclusive the inclusive lower bound
     * @param maxExclusive the exclusive upper bound
     * @throws IllegalArgumentException if the value is outside the range or
     *                                  {@code minInclusive >= maxExclusive}
     */
    public static void requiresInRange(long value, long minInclusive, long maxExclusive) {
        if (!isInRange(value, minInclusive, maxExclusive)) {
            throw new IllegalArgumentException(
                "Value " + value + " must be in range [" + minInclusive + ", " + maxExclusive + ")."
            );
        }
    }

    /**
     * Ensures that the value is in the half-open range {@code [minInclusive, maxExclusive)}.
     *
     * @param value        the value to validate
     * @param minInclusive the inclusive lower bound
     * @param maxExclusive the exclusive upper bound
     * @param message      custom error message
     * @throws IllegalArgumentException if the value is outside the range or
     *                                  {@code minInclusive >= maxExclusive}
     */
    public static void requiresInRange(long value, long minInclusive, long maxExclusive, String message) {
        requiresTrue(isInRange(value, minInclusive, maxExclusive), message);
    }

    /**
     * Ensures that the value is in the half-open range {@code [minInclusive, maxExclusive)}.
     *
     * <p>The message supplier is evaluated only when validation fails.
     *
     * @param value        the value to validate
     * @param minInclusive the inclusive lower bound
     * @param maxExclusive the exclusive upper bound
     * @param supplier     supplies the error message lazily
     * @throws IllegalArgumentException if the value is outside the range or
     *                                  {@code minInclusive >= maxExclusive}
     */
    public static void requiresInRange(long value, long minInclusive, long maxExclusive, Supplier<String> supplier) {
        requiresTrue(isInRange(value, minInclusive, maxExclusive), supplier);
    }

    private static boolean isInRange(long value, long minInclusive, long maxExclusive) {
        return value >= minInclusive && value < maxExclusive;
    }

    /**
     * Ensures that the value is in the closed range {@code [minInclusive, maxInclusive]}.
     *
     * @param value        the value to validate
     * @param minInclusive the inclusive lower bound
     * @param maxInclusive the inclusive upper bound
     * @throws IllegalArgumentException if the value is outside the range or
     *                                  {@code minInclusive > maxInclusive}
     */
    public static void requiresInClosedRange(int value, int minInclusive, int maxInclusive) {
        requiresInClosedRange((long) value, minInclusive, maxInclusive);
    }

    /**
     * Ensures that the value is in the closed range {@code [minInclusive, maxInclusive]}.
     *
     * @param value        the value to validate
     * @param minInclusive the inclusive lower bound
     * @param maxInclusive the inclusive upper bound
     * @param message      custom error message
     * @throws IllegalArgumentException if the value is outside the range or
     *                                  {@code minInclusive > maxInclusive}
     */
    public static void requiresInClosedRange(int value, int minInclusive, int maxInclusive, String message) {
        requiresInClosedRange((long) value, minInclusive, maxInclusive, message);
    }

    /**
     * Ensures that the value is in the closed range {@code [minInclusive, maxInclusive]}.
     *
     * <p>The message supplier is evaluated only when validation fails.
     *
     * @param value        the value to validate
     * @param minInclusive the inclusive lower bound
     * @param maxInclusive the inclusive upper bound
     * @param supplier     supplies the error message lazily
     * @throws IllegalArgumentException if the value is outside the range or
     *                                  {@code minInclusive > maxInclusive}
     */
    public static void requiresInClosedRange(int value, int minInclusive, int maxInclusive, Supplier<String> supplier) {
        requiresInClosedRange((long) value, minInclusive, maxInclusive, supplier);
    }

    /**
     * Ensures that the value is in the closed range {@code [minInclusive, maxInclusive]}.
     *
     * @param value        the value to validate
     * @param minInclusive the inclusive lower bound
     * @param maxInclusive the inclusive upper bound
     * @throws IllegalArgumentException if the value is outside the range or
     *                                  {@code minInclusive > maxInclusive}
     */
    public static void requiresInClosedRange(long value, long minInclusive, long maxInclusive) {
        if (!isInClosedRange(value, minInclusive, maxInclusive)) {
            throw new IllegalArgumentException(
                "Value " + value + " must be in range [" + minInclusive + ", " + maxInclusive + "]."
            );
        }
    }

    /**
     * Ensures that the value is in the closed range {@code [minInclusive, maxInclusive]}.
     *
     * @param value        the value to validate
     * @param minInclusive the inclusive lower bound
     * @param maxInclusive the inclusive upper bound
     * @param message      custom error message
     * @throws IllegalArgumentException if the value is outside the range or
     *                                  {@code minInclusive > maxInclusive}
     */
    public static void requiresInClosedRange(long value, long minInclusive, long maxInclusive, String message) {
        requiresTrue(isInClosedRange(value, minInclusive, maxInclusive), message);
    }

    /**
     * Ensures that the value is in the closed range {@code [minInclusive, maxInclusive]}.
     *
     * <p>The message supplier is evaluated only when validation fails.
     *
     * @param value        the value to validate
     * @param minInclusive the inclusive lower bound
     * @param maxInclusive the inclusive upper bound
     * @param supplier     supplies the error message lazily
     * @throws IllegalArgumentException if the value is outside the range or
     *                                  {@code minInclusive > maxInclusive}
     */
    public static void requiresInClosedRange(long value, long minInclusive, long maxInclusive, Supplier<String> supplier) {
        requiresTrue(isInClosedRange(value, minInclusive, maxInclusive), supplier);
    }

    private static boolean isInClosedRange(long value, long minInclusive, long maxInclusive) {
        return value >= minInclusive && value <= maxInclusive;
    }
}
