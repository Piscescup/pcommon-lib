package io.github.piscescup.pcommon.util;

import io.github.piscescup.pcommon.contract.IntBuilder;
import io.github.piscescup.pcommon.lang.compare.ObjectComparison;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Comparator;

/**
 * Utilities for building lexicographical comparisons.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public class CompareUtils {
    private CompareUtils() {
    }

    /**
     * Creates a new {@code CompareBuilder} instance.
     *
     * @return a new {@code CompareBuilder}
     */
    @Contract(value = " -> new", pure = true)
    public static @NotNull CompareBuilder createCompareBuilder() {
        return new CompareBuilder();
    }


    /**
     * A fluent builder for performing chained, lexicographical comparisons
     * and producing a final comparison result.
     *
     * <p>This class implements a comparison strategy similar to
     * {@code Comparable#compareTo(Object)} and is intended to simplify
     * multi-field comparison logic by allowing comparisons to be
     * expressed in a fluent, readable manner.
     *
     * <h2>Comparison Rules</h2>
     *
     * <p>The comparison follows these rules strictly:
     *
     * <ol>
     *   <li><b>Short-circuit evaluation</b><br>
     *       Once a non-zero comparison result is produced, all subsequent
     *       {@code compare(...)} calls are ignored.</li>
     *
     *   <li><b>Lexicographical order</b><br>
     *       Fields are compared in the order they are added to the builder.
     *       The first differing field determines the final result.</li>
     *
     *   <li><b>Primitive comparison</b><br>
     *       Primitive values are compared using their corresponding
     *       {@code compare} methods, such as
     *       {@link Integer#compare(int, int)} and
     *       {@link Double#compare(double, double)}.</li>
     *
     *   <li><b>Array comparison</b><br>
     *       Arrays are compared lexicographically using
     *       {@link Arrays#compare}:
     *       <ul>
     *         <li>Elements are compared in index order</li>
     *         <li>The first differing element determines the result</li>
     *         <li>If all elements are equal, the shorter array is considered smaller</li>
     *       </ul>
     *       Use the primitive array methods or {@code compareObjectArray}
     *       for reference arrays.</li>
     *
     *   <li><b>Object comparison</b><br>
     *       For object comparisons:
     *       <ul>
     *         <li>{@code null} is considered less than any non-null value</li>
     *         <li>If both references are identical ({@code self == other}),
     *             the values are considered equal</li>
     *         <li>If a {@link Comparator} is provided, it is used</li>
     *         <li>Otherwise, {@link Comparable#compareTo(Object)} is used</li>
     *       </ul>
     *   </li>
     * </ol>
     *
     * <h2>Usage Example</h2>
     *
     * <pre>{@code
     * int result = CompareUtils.createCompareBuilder()
     *     .compareInt(id1, id2)
     *     .compare(name1, name2)
     *     .compare(age1, age2)
     *     .compareObjectArray(tags1, tags2)
     *     .buildAsInt();
     * }</pre>
     *
     * <p>This class is mutable and not thread-safe.
     * Each {@code CompareBuilder} instance is intended to be used for
     * a single comparison operation.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class CompareBuilder implements IntBuilder {

        private int comparison;

        private CompareBuilder() {
        }

        /**
         * Creates a new {@code CompareBuilder} instance.
         *
         * <p>The returned builder starts with an initial comparison result of {@code 0}.</p>
         *
         * @return a new {@code CompareBuilder}
         */
        @Contract(value = " -> new", pure = true)
        public static @NotNull CompareBuilder create() {
            return new CompareBuilder();
        }

        /**
         * Compares two {@code char} values.
         *
         * @param self  the first value
         * @param other the second value
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareChar(final char self, final char other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Character.compare(self, other);
            return this;
        }

        /**
         * Compares two {@code char} arrays lexicographically.
         *
         * @param self  the first array
         * @param other the second array
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareCharArray(final char[] self, final char[] other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Arrays.compare(self, other);
            return this;
        }

        /**
         * Compares two {@code byte} values.
         *
         * @param self  the first value
         * @param other the second value
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareByte(final byte self, final byte other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Byte.compare(self, other);
            return this;
        }

        /**
         * Compares two {@code byte} arrays lexicographically.
         *
         * @param self  the first array
         * @param other the second array
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareByteArray(final byte[] self, final byte[] other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Arrays.compare(self, other);
            return this;
        }

        /**
         * Compares two {@code short} values.
         *
         * @param self  the first value
         * @param other the second value
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareShort(final short self, final short other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Short.compare(self, other);
            return this;
        }

        /**
         * Compares two {@code short} arrays lexicographically.
         *
         * @param self  the first array
         * @param other the second array
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareShortArray(final short[] self, final short[] other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Arrays.compare(self, other);
            return this;
        }

        /**
         * Compares two {@code int} values.
         *
         * @param self  the first value
         * @param other the second value
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareInt(final int self, final int other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Integer.compare(self, other);
            return this;
        }

        /**
         * Compares two {@code int} arrays lexicographically.
         *
         * @param self  the first array
         * @param other the second array
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareIntArray(final int[] self, final int[] other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Arrays.compare(self, other);
            return this;
        }

        /**
         * Compares two {@code long} values.
         *
         * @param self  the first value
         * @param other the second value
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareLong(final long self, final long other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Long.compare(self, other);
            return this;
        }

        /**
         * Compares two {@code long} arrays lexicographically.
         *
         * @param self  the first array
         * @param other the second array
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareLongArray(final long[] self, final long[] other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Arrays.compare(self, other);
            return this;
        }

        /**
         * Compares two {@code float} values.
         *
         * @param self  the first value
         * @param other the second value
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareFloat(final float self, final float other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Float.compare(self, other);
            return this;
        }

        /**
         * Compares two {@code float} arrays lexicographically.
         *
         * @param self  the first array
         * @param other the second array
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareFloatArray(final float[] self, final float[] other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Arrays.compare(self, other);
            return this;
        }

        /**
         * Compares two {@code double} values.
         *
         * @param self  the first value
         * @param other the second value
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareDouble(final double self, final double other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Double.compare(self, other);
            return this;
        }

        /**
         * Compares two {@code double} arrays.
         *
         * @param self  the first array
         * @param other the second array
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareDoubleArray(final double[] self, final double[] other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Arrays.compare(self, other);
            return this;
        }


        /**
         * Compares two {@code boolean} values.
         *
         * @param self  the first value
         * @param other the second value
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareBoolean(final boolean self, final boolean other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Boolean.compare(self, other);
            return this;
        }

        /**
         * Compares two {@code boolean} arrays.
         *
         * @param self  the first array
         * @param other the second array
         * @return this builder instance for method chaining
         */
        public @NotNull CompareBuilder compareBooleanArray(final boolean[] self, final boolean[] other) {
            if (comparison != 0) {
                return this;
            }
            comparison = Arrays.compare(self, other);
            return this;
        }

        /**
         * Compares reference arrays lexicographically using natural element order.
         * Null arrays and null elements precede non-null values.
         *
         * @param <T>   the element type
         * @param self  the first array
         * @param other the second array
         * @return this builder instance for method chaining
         */
        public <T extends Comparable<? super T>>
        @NotNull CompareBuilder compareObjectArray(final T[] self, final T[] other) {
            if (comparison == 0) {
                comparison = Arrays.compare(self, other);
            }
            return this;
        }

        /**
         * Compares reference arrays lexicographically using an element comparator.
         * Null arrays precede non-null arrays. The comparator determines how
         * null elements are handled.
         *
         * @param <T>        the element type
         * @param self       the first array
         * @param other      the second array
         * @param comparator the non-null element comparator
         * @return this builder instance for method chaining
         * @throws NullPointerException if comparison is needed and the comparator is null
         */
        public <T> @NotNull CompareBuilder compareObjectArray(
            final T[] self, final T[] other, final Comparator<? super T> comparator
        ) {
            if (comparison == 0) {
                comparison = Arrays.compare(self, other, comparator);
            }
            return this;
        }

        /**
         * Compares two objects using the specified comparator or natural ordering.
         *
         * <p>If {@code comparator} is {@code null}, natural ordering is used and the
         * objects must implement {@link Comparable}.</p>
         *
         * @param <T>        the type of objects being compared
         * @param self       the first object
         * @param other      the second object
         * @param comparator the comparator to use, or {@code null}
         * @return this builder instance for method chaining
         * @throws IllegalArgumentException if natural ordering requires a missing Comparable implementation
         * @throws ClassCastException       if the natural orderings are incompatible
         */
        public <T> @NotNull CompareBuilder compare(final T self, final T other, final Comparator<? super T> comparator) {
            return tryCompare(self, other, comparator);
        }

        /**
         * Compares two objects using their natural ordering.
         *
         * @param <T>   the type of objects being compared
         * @param self  the first object
         * @param other the second object
         * @return this builder instance for method chaining
         */
        public <T extends Comparable<? super T>>
        @NotNull CompareBuilder compare(final T self, final T other) {
            return compare(self, other, null);
        }

        /**
         * Attempts to compare two objects using a comparator or natural ordering.
         *
         * <p>Equivalent to {@link #compare(Object, Object, Comparator)}.
         * Natural ordering is checked at runtime for distinct non-null values.</p>
         *
         * @param <T>        the type of objects being compared
         * @param self       the first object
         * @param other      the second object
         * @param comparator the comparator to use, or {@code null}
         * @return this builder instance for method chaining
         * @throws IllegalArgumentException if natural ordering is required but the
         *                                  objects do not implement {@link Comparable}
         * @throws ClassCastException       if natural ordering fails at runtime
         */
        public <T> CompareBuilder tryCompare(final T self, final T other, final Comparator<? super T> comparator) throws ClassCastException {
            if (comparison == 0) {
                comparison = ObjectComparison.compare(self, other, comparator);
            }
            return this;
        }

        /**
         * Attempts to compare two objects using natural ordering.
         *
         * @param <T>   the type of objects being compared
         * @param self  the first object
         * @param other the second object
         * @return this builder instance for method chaining
         * @throws IllegalArgumentException if natural ordering is required but the
         *                                  objects do not implement {@link Comparable}
         * @throws ClassCastException       if natural ordering fails at runtime
         */
        public <T> CompareBuilder tryCompare(final T self, final T other) {
            return tryCompare(self, other, null);
        }

        /**
         * Returns the accumulated comparison result.
         *
         * @return the comparison result
         */
        public int executeCompare() {
            return comparison;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public int buildAsInt() {
            return executeCompare();
        }

    }

}
