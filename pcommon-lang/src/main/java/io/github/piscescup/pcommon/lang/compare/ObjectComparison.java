package io.github.piscescup.pcommon.lang.compare;

import java.util.Comparator;

/**
 * Utility methods for comparing nullable values whose natural ordering may only
 * be known at runtime, optionally using a supplied {@link Comparator}.
 *
 * <p>Comparison follows a fixed precedence order:
 * <ol>
 *   <li>Identical references ({@code self == other}) compare equal ({@code 0}),
 *       including {@code (null, null)}, without invoking any comparator or
 *       {@link Comparable#compareTo(Object)}.</li>
 *   <li>{@code null} sorts before any non-null value.</li>
 *   <li>If a non-null {@code comparator} is supplied, comparison delegates to
 *       {@link Comparator#compare(Object, Object)}.</li>
 *   <li>Otherwise, both values must implement {@link Comparable}; natural
 *       comparison delegates to {@link Comparable#compareTo(Object)}.</li>
 * </ol>
 *
 * <pre>{@code
 * int nullsFirst = ObjectComparison.compare(null, "alpha"); // -1
 * int natural    = ObjectComparison.compare("alpha", "beta"); // < 0
 * int custom     = ObjectComparison.compare("a", "A", String.CASE_INSENSITIVE_ORDER); // 0
 * }</pre>
 *
 * <p>If natural ordering is requested and either distinct non-null value does not
 * implement {@link Comparable}, {@link IllegalArgumentException} is thrown. If
 * {@code compareTo} throws {@link ClassCastException}, a new
 * {@link ClassCastException} with both runtime class names and the original
 * exception as its cause is thrown.
 *
 * <p>This class cannot be instantiated, holds no mutable state, and is thread-safe.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ObjectComparison {
    private ObjectComparison() {
    }

    /**
     * Compares two values using their natural ordering.
     *
     * @param self  the first value
     * @param other the second value
     * @return a negative value, zero, or a positive value according to the ordering
     * @throws IllegalArgumentException if distinct non-null values are not comparable
     * @throws ClassCastException       if the values have incompatible natural orderings
     */
    public static int compare(Object self, Object other) {
        return compare(self, other, null);
    }

    /**
     * Compares distinct non-null values with the supplied comparator or their natural ordering.
     *
     * @param self       the first value
     * @param other      the second value
     * @param comparator the comparator, or null for natural ordering
     * @param <T>        the value type
     * @return a negative value, zero, or a positive value according to the ordering
     * @throws IllegalArgumentException if natural ordering requires a missing Comparable implementation
     * @throws ClassCastException       if the values have incompatible natural orderings
     */
    public static <T> int compare(T self, T other, Comparator<? super T> comparator) {
        if (self == other) return 0;
        if (self == null) return -1;
        if (other == null) return 1;
        if (comparator != null) return comparator.compare(self, other);

        if (!(self instanceof Comparable<?> && other instanceof Comparable<?>)) {
            throw new IllegalArgumentException("self and other must implement Comparable");
        }
        try {
            @SuppressWarnings("unchecked")
            Comparable<? super T> comparable = (Comparable<? super T>) self;
            return comparable.compareTo(other);
        } catch (ClassCastException cause) {
            ClassCastException failure = new ClassCastException(
                "Natural comparison failed: self is Comparable but cannot compare to other. " +
                    "self=" + self.getClass().getName() +
                    ", other=" + other.getClass().getName()
            );
            failure.initCause(cause);
            throw failure;
        }
    }
}
