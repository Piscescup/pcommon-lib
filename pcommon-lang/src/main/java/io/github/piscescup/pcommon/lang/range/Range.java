package io.github.piscescup.pcommon.lang.range;

import java.math.BigInteger;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import static io.github.piscescup.pcommon.lang.range.BoundType.CLOSED;
import static io.github.piscescup.pcommon.lang.range.BoundType.OPEN;
import static java.util.Objects.requireNonNull;

/**
 * An immutable interval with optional lower and upper bounds. Endpoints and
 * comparators must be non-null and their ordering must remain stable.
 *
 * <pre>{@code
 * Range<Integer> workingHours = Range.closedOpen(9, 18);
 * workingHours.contains(18);                          // false
 * workingHours.intersection(Range.atLeast(16));       // [16, 18)
 * workingHours.intersection(Range.lessThan(9));       // empty
 * workingHours.span(Range.closed(20, 22));           // [9, 22]
 * }</pre>
 *
 * <p>Binary operations require equal comparators. The empty and universal
 * ranges work with any ordering. Equality compares the declared endpoints,
 * bound types and comparator. All empty results compare equal.</p>
 *
 * <p>Natural order accounts for adjacent values of {@link Byte}, {@link Short},
 * {@link Integer}, {@link Long}, {@link Character} and {@link BigInteger}.
 * For example, {@code Range.open(1, 2)} is empty. For other types and custom
 * orderings, a strict gap between distinct endpoints is treated as nonempty.</p>
 *
 * @param <T> the element type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class Range<T> {
    // Empty ranges have no cuts. An unbounded side has a cut at infinity.
    private final Cut<T> lower;
    private final Cut<T> upper;
    private final Comparator<? super T> comparator;

    private Range(Cut<T> lower, Cut<T> upper, Comparator<? super T> comparator) {
        this.lower = lower;
        this.upper = upper;
        this.comparator = comparator;
    }

    /**
     * Creates a range with no elements, independent of the ordering.
     *
     * @param <T> the element type
     * @return the empty range
     */
    public static <T> Range<T> empty() {
        return new Range<>(null, null, null);
    }

    /**
     * Creates a range unbounded on both sides.
     *
     * @param <T> the element type
     * @return the range of all non-null values
     */
    public static <T> Range<T> all() {
        return new Range<>(Cut.belowAll(), Cut.aboveAll(), null);
    }

    /**
     * Creates a bounded range with explicit bound types in natural order.
     *
     * @param lower     the lower endpoint
     * @param lowerType the inclusion rule for the lower endpoint
     * @param upper     the upper endpoint
     * @param upperType the inclusion rule for the upper endpoint
     * @param <T>       the element type
     * @return the range, possibly empty
     * @throws IllegalArgumentException if the lower endpoint follows the upper endpoint
     */
    public static <T extends Comparable<? super T>> Range<T> of(
        T lower, BoundType lowerType, T upper, BoundType upperType
    ) {
        return of(lower, lowerType, upper, upperType, Comparator.naturalOrder());
    }

    /**
     * Creates a bounded range with explicit bound types and ordering.
     *
     * @param lower      the lower endpoint
     * @param lowerType  the inclusion rule for the lower endpoint
     * @param upper      the upper endpoint
     * @param upperType  the inclusion rule for the upper endpoint
     * @param comparator the ordering of the elements
     * @param <T>        the element type
     * @return the range, possibly empty
     * @throws IllegalArgumentException if the lower endpoint follows the upper endpoint
     */
    public static <T> Range<T> of(
        T lower, BoundType lowerType, T upper, BoundType upperType, Comparator<? super T> comparator
    ) {
        Cut<T> start = Cut.lower(lower, lowerType);
        Cut<T> end = Cut.upper(upper, upperType);
        Range<T> range = create(start, end, comparator);
        if (range.isEmpty() && comparator.compare(lower, upper) > 0) {
            throw new IllegalArgumentException("The lower endpoint must not follow the upper endpoint");
        }
        return range;
    }

    private static <T> Range<T> create(Cut<T> lower, Cut<T> upper, Comparator<? super T> comparator) {
        requireNonNull(comparator, "comparator");
        return lower.hasValuesBefore(upper, comparator) ? new Range<>(lower, upper, comparator) : empty();
    }

    /**
     * Creates {@code [lower, upper]} in natural order.
     *
     * @param lower the lower endpoint
     * @param upper the upper endpoint
     * @param <T>   the element type
     * @return the range, possibly empty
     * @throws IllegalArgumentException if the lower endpoint follows the upper endpoint
     */
    public static <T extends Comparable<? super T>> Range<T> closed(T lower, T upper) {
        return closed(lower, upper, Comparator.naturalOrder());
    }

    /**
     * Creates {@code [lower, upper]} in the supplied order.
     *
     * @param lower      the lower endpoint
     * @param upper      the upper endpoint
     * @param comparator the ordering of the elements
     * @param <T>        the element type
     * @return the range, possibly empty
     * @throws IllegalArgumentException if the lower endpoint follows the upper endpoint
     */
    public static <T> Range<T> closed(T lower, T upper, Comparator<? super T> comparator) {
        return of(lower, CLOSED, upper, CLOSED, comparator);
    }

    /**
     * Creates {@code (lower, upper)} in natural order.
     *
     * @param lower the lower endpoint
     * @param upper the upper endpoint
     * @param <T>   the element type
     * @return the range, possibly empty
     * @throws IllegalArgumentException if the lower endpoint follows the upper endpoint
     */
    public static <T extends Comparable<? super T>> Range<T> open(T lower, T upper) {
        return open(lower, upper, Comparator.naturalOrder());
    }

    /**
     * Creates {@code (lower, upper)} in the supplied order.
     *
     * @param lower      the lower endpoint
     * @param upper      the upper endpoint
     * @param comparator the ordering of the elements
     * @param <T>        the element type
     * @return the range, possibly empty
     * @throws IllegalArgumentException if the lower endpoint follows the upper endpoint
     */
    public static <T> Range<T> open(T lower, T upper, Comparator<? super T> comparator) {
        return of(lower, OPEN, upper, OPEN, comparator);
    }

    /**
     * Creates {@code [lower, upper)} in natural order.
     *
     * @param lower the lower endpoint
     * @param upper the upper endpoint
     * @param <T>   the element type
     * @return the range, possibly empty
     * @throws IllegalArgumentException if the lower endpoint follows the upper endpoint
     */
    public static <T extends Comparable<? super T>> Range<T> closedOpen(T lower, T upper) {
        return closedOpen(lower, upper, Comparator.naturalOrder());
    }

    /**
     * Creates {@code [lower, upper)} in the supplied order.
     *
     * @param lower      the lower endpoint
     * @param upper      the upper endpoint
     * @param comparator the ordering of the elements
     * @param <T>        the element type
     * @return the range, possibly empty
     * @throws IllegalArgumentException if the lower endpoint follows the upper endpoint
     */
    public static <T> Range<T> closedOpen(T lower, T upper, Comparator<? super T> comparator) {
        return of(lower, CLOSED, upper, OPEN, comparator);
    }

    /**
     * Creates {@code (lower, upper]} in natural order.
     *
     * @param lower the lower endpoint
     * @param upper the upper endpoint
     * @param <T>   the element type
     * @return the range, possibly empty
     * @throws IllegalArgumentException if the lower endpoint follows the upper endpoint
     */
    public static <T extends Comparable<? super T>> Range<T> openClosed(T lower, T upper) {
        return openClosed(lower, upper, Comparator.naturalOrder());
    }

    /**
     * Creates {@code (lower, upper]} in the supplied order.
     *
     * @param lower      the lower endpoint
     * @param upper      the upper endpoint
     * @param comparator the ordering of the elements
     * @param <T>        the element type
     * @return the range, possibly empty
     * @throws IllegalArgumentException if the lower endpoint follows the upper endpoint
     */
    public static <T> Range<T> openClosed(T lower, T upper, Comparator<? super T> comparator) {
        return of(lower, OPEN, upper, CLOSED, comparator);
    }

    /**
     * Creates {@code [lower, +∞)} in natural order.
     *
     * @param lower the lower endpoint
     * @param <T>   the element type
     * @return the range, possibly empty
     */
    public static <T extends Comparable<? super T>> Range<T> atLeast(T lower) {
        return atLeast(lower, Comparator.naturalOrder());
    }

    /**
     * Creates {@code [lower, +∞)} in the supplied order.
     *
     * @param lower      the lower endpoint
     * @param comparator the ordering of the elements
     * @param <T>        the element type
     * @return the range, possibly empty
     */
    public static <T> Range<T> atLeast(T lower, Comparator<? super T> comparator) {
        return create(Cut.lower(lower, CLOSED), Cut.aboveAll(), comparator);
    }

    /**
     * Creates {@code (lower, +∞)} in natural order.
     *
     * @param lower the lower endpoint
     * @param <T>   the element type
     * @return the range, possibly empty
     */
    public static <T extends Comparable<? super T>> Range<T> greaterThan(T lower) {
        return greaterThan(lower, Comparator.naturalOrder());
    }

    /**
     * Creates {@code (lower, +∞)} in the supplied order.
     *
     * @param lower      the lower endpoint
     * @param comparator the ordering of the elements
     * @param <T>        the element type
     * @return the range, possibly empty
     */
    public static <T> Range<T> greaterThan(T lower, Comparator<? super T> comparator) {
        return create(Cut.lower(lower, OPEN), Cut.aboveAll(), comparator);
    }

    /**
     * Creates {@code (-∞, upper]} in natural order.
     *
     * @param upper the upper endpoint
     * @param <T>   the element type
     * @return the range, possibly empty
     */
    public static <T extends Comparable<? super T>> Range<T> atMost(T upper) {
        return atMost(upper, Comparator.naturalOrder());
    }

    /**
     * Creates {@code (-∞, upper]} in the supplied order.
     *
     * @param upper      the upper endpoint
     * @param comparator the ordering of the elements
     * @param <T>        the element type
     * @return the range, possibly empty
     */
    public static <T> Range<T> atMost(T upper, Comparator<? super T> comparator) {
        return create(Cut.belowAll(), Cut.upper(upper, CLOSED), comparator);
    }

    /**
     * Creates {@code (-∞, upper)} in natural order.
     *
     * @param upper the upper endpoint
     * @param <T>   the element type
     * @return the range, possibly empty
     */
    public static <T extends Comparable<? super T>> Range<T> lessThan(T upper) {
        return lessThan(upper, Comparator.naturalOrder());
    }

    /**
     * Creates {@code (-∞, upper)} in the supplied order.
     *
     * @param upper      the upper endpoint
     * @param comparator the ordering of the elements
     * @param <T>        the element type
     * @return the range, possibly empty
     */
    public static <T> Range<T> lessThan(T upper, Comparator<? super T> comparator) {
        return create(Cut.belowAll(), Cut.upper(upper, OPEN), comparator);
    }

    /**
     * {@return whether the range has no elements}
     */
    public boolean isEmpty() {
        return lower == null;
    }

    /**
     * {@return whether both sides are unbounded}
     */
    public boolean isAll() {
        return !isEmpty() && lower.endpoint == null && upper.endpoint == null;
    }

    /**
     * {@return whether the range has a finite lower endpoint}
     */
    public boolean hasLowerBound() {
        return !isEmpty() && lower.endpoint != null;
    }

    /**
     * {@return whether the range has a finite upper endpoint}
     */
    public boolean hasUpperBound() {
        return !isEmpty() && upper.endpoint != null;
    }

    /**
     * {@return the lower endpoint, even when excluded}
     *
     * @throws IllegalStateException if there is no lower bound
     */
    public T getLowerEndpoint() {
        return lowerBound().endpoint;
    }

    /**
     * {@return the upper endpoint, even when excluded}
     *
     * @throws IllegalStateException if there is no upper bound
     */
    public T getUpperEndpoint() {
        return upperBound().endpoint;
    }

    /**
     * {@return the inclusion rule for the lower endpoint}
     *
     * @throws IllegalStateException if there is no lower bound
     */
    public BoundType getLowerBoundType() {
        return lowerBound().after ? OPEN : CLOSED;
    }

    /**
     * {@return the inclusion rule for the upper endpoint}
     *
     * @throws IllegalStateException if there is no upper bound
     */
    public BoundType getUpperBoundType() {
        return upperBound().after ? CLOSED : OPEN;
    }

    private Cut<T> lowerBound() {
        if (!hasLowerBound()) throw new IllegalStateException("Range has no lower bound");
        return lower;
    }

    private Cut<T> upperBound() {
        if (!hasUpperBound()) throw new IllegalStateException("Range has no upper bound");
        return upper;
    }

    /**
     * Tests membership using both bounds.
     *
     * @param value the value to check
     * @return whether the range includes the value, always false for null
     */
    public boolean contains(T value) {
        return value != null && !isEmpty()
            && lower.before(value, comparator) && !upper.before(value, comparator);
    }

    /**
     * Every range contains the empty range.
     *
     * @param other the range to check
     * @return whether every element of the other range belongs to this range
     * @throws IllegalArgumentException if the orderings are incompatible
     */
    public boolean containsRange(Range<T> other) {
        requireNonNull(other, "other");
        if (other.isEmpty() || isAll()) return true;
        if (isEmpty()) return false;
        requireCompatible(other);
        return !other.lower.hasValuesBefore(lower, comparator)
            && !upper.hasValuesBefore(other.upper, comparator);
    }

    /**
     * Tests whether the two ranges share any elements.
     *
     * @param other the range to check
     * @return whether the two ranges have a nonempty intersection
     * @throws IllegalArgumentException if the orderings are incompatible
     */
    public boolean overlaps(Range<T> other) {
        requireNonNull(other, "other");
        if (isEmpty() || other.isEmpty()) return false;
        if (isAll() || other.isAll()) return true;
        requireCompatible(other);
        return lower.hasValuesBefore(other.upper, comparator)
            && other.lower.hasValuesBefore(upper, comparator);
    }

    /**
     * Returns the shared portion of both ranges, preserving the tighter
     * bound on each side. Disjoint ranges yield {@link #empty()}.
     *
     * @param other the range to intersect
     * @return the intersection
     * @throws IllegalArgumentException if the orderings are incompatible
     */
    public Range<T> intersection(Range<T> other) {
        requireNonNull(other, "other");
        if (isEmpty() || other.isEmpty()) return empty();
        if (isAll()) return other;
        if (other.isAll()) return this;
        requireCompatible(other);
        Cut<T> start = lower.compare(other.lower, comparator) >= 0 ? lower : other.lower;
        Cut<T> end = upper.compare(other.upper, comparator) <= 0 ? upper : other.upper;
        return create(start, end, comparator);
    }

    /**
     * Returns the smallest interval covering both ranges, including any gap
     * between them. Spanning an empty range leaves the other range unchanged.
     *
     * @param other the other range to cover
     * @return the enclosing range
     * @throws IllegalArgumentException if the orderings are incompatible
     */
    public Range<T> span(Range<T> other) {
        requireNonNull(other, "other");
        if (isEmpty() || other.isAll()) return other;
        if (other.isEmpty() || isAll()) return this;
        requireCompatible(other);
        Cut<T> start = lower.compare(other.lower, comparator) <= 0 ? lower : other.lower;
        Cut<T> end = upper.compare(other.upper, comparator) >= 0 ? upper : other.upper;
        if (start.endpoint == null && end.endpoint == null) return all();
        return new Range<>(start, end, comparator);
    }

    // Both range collections use the very same cuts as the scalar operators.
    // Empty and universal intervals do not impose an ordering.
    void requireCompatible(Range<T> other) {
        if (comparator != null && other.comparator != null && !comparator.equals(other.comparator)) {
            throw new IllegalArgumentException("Ranges must use the same ordering");
        }
    }

    int compareLower(Range<T> other) {
        return lower.compare(other.lower, comparator);
    }

    int compareUpper(Range<T> other) {
        return upper.compare(other.upper, comparator);
    }

    // These comparisons take two nonempty, compatible ranges. In particular,
    // a gap between cuts may contain no representable integer.
    boolean precedes(Range<T> other) {
        return !other.lower.hasValuesBefore(upper, comparator);
    }

    boolean hasGapBefore(Range<T> other) {
        return upper.hasValuesBefore(other.lower, comparator);
    }

    Range<T> below() {
        return hasLowerBound() ? create(Cut.belowAll(), lower, comparator) : empty();
    }

    Range<T> above() {
        return hasUpperBound() ? create(upper, Cut.aboveAll(), comparator) : empty();
    }

    // Binary search over nonempty, disjoint ranges in lower-bound order.
    static <T> Range<T> containing(List<Range<T>> ranges, T value) {
        if (value == null) return null;
        int low = 0;
        int high = ranges.size();
        while (low < high) {
            int mid = (low + high) >>> 1;
            Range<T> range = ranges.get(mid);
            if (!range.lower.before(value, range.comparator)) high = mid;
            else if (range.upper.before(value, range.comparator)) low = mid + 1;
            else return range;
        }
        return null;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Range<?> range && Objects.equals(lower, range.lower)
            && Objects.equals(upper, range.upper) && Objects.equals(comparator, range.comparator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(lower, upper, comparator);
    }

    @Override
    public String toString() {
        if (isEmpty()) return "∅";
        String start = hasLowerBound() ? (lower.after ? "(" : "[") + lower.endpoint : "(-∞";
        String end = hasUpperBound() ? upper.endpoint + (upper.after ? "]" : ")") : "+∞)";
        return start + ", " + end;
    }

    // A cut lies just before or just after its endpoint. For example, [a, b)
    // starts before a and ends before b. This gives all four bound types one order.
    private record Cut<T>(T endpoint, boolean after) {
        static <T> Cut<T> lower(T value, BoundType type) {
            return new Cut<>(requireNonNull(value, "lower"), requireNonNull(type, "lowerType") == OPEN);
        }

        static <T> Cut<T> upper(T value, BoundType type) {
            return new Cut<>(requireNonNull(value, "upper"), requireNonNull(type, "upperType") == CLOSED);
        }

        static <T> Cut<T> belowAll() {
            return new Cut<>(null, false);
        }

        static <T> Cut<T> aboveAll() {
            return new Cut<>(null, true);
        }

        boolean before(T value, Comparator<? super T> order) {
            if (endpoint == null) return !after;
            int comparison = order.compare(endpoint, value);
            return comparison < 0 || (comparison == 0 && !after);
        }

        int compare(Cut<T> other, Comparator<? super T> order) {
            if (endpoint == null && other.endpoint == null) return Boolean.compare(after, other.after);
            if (endpoint == null) return after ? 1 : -1;
            if (other.endpoint == null) return other.after ? -1 : 1;
            int comparison = order.compare(endpoint, other.endpoint);
            return comparison != 0 ? comparison : Boolean.compare(after, other.after);
        }

        // There must be room for at least one value between the two cuts.
        boolean hasValuesBefore(Cut<T> other, Comparator<? super T> order) {
            if (compare(other, order) >= 0) return false;
            if (order != Comparator.naturalOrder()) return true;
            if (endpoint == null) return other.after || !atLimit(other.endpoint, false);
            if (other.endpoint == null) return !after || !atLimit(endpoint, true);
            return !after || other.after || !adjacent(endpoint, other.endpoint);
        }

        private static boolean atLimit(Object value, boolean maximum) {
            return switch (value) {
                case Integer x -> x == (maximum ? Integer.MAX_VALUE : Integer.MIN_VALUE);
                case Long x -> x == (maximum ? Long.MAX_VALUE : Long.MIN_VALUE);
                case Short x -> x == (maximum ? Short.MAX_VALUE : Short.MIN_VALUE);
                case Byte x -> x == (maximum ? Byte.MAX_VALUE : Byte.MIN_VALUE);
                case Character x -> x == (maximum ? Character.MAX_VALUE : Character.MIN_VALUE);
                default -> false;
            };
        }

        // Called only for strictly increasing endpoints, so adding one cannot overflow.
        private static boolean adjacent(Object lower, Object upper) {
            return switch (lower) {
                case Integer x -> x + 1 == (Integer) upper;
                case Long x -> x + 1 == (Long) upper;
                case Short x -> x + 1 == (Short) upper;
                case Byte x -> x + 1 == (Byte) upper;
                case Character x -> x + 1 == (Character) upper;
                case BigInteger x -> x.add(BigInteger.ONE).equals(upper);
                default -> false;
            };
        }
    }
}
