package io.github.piscescup.pcommon.lang.range;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static java.util.Objects.requireNonNull;

/**
 * An immutable union of disjoint, nonempty {@link Range ranges}, ordered by
 * their lower endpoints. Overlapping intervals and intervals with no values
 * between them are stored as one interval.
 *
 * <p>Construction checks all input orderings, even if the union covers the
 * entire domain. Empty and universal ranges are independent of the ordering.
 * Natural order uses the discrete domains documented by {@link Range}.
 *
 * <pre>{@code
 * var busy = RangeSet.of(Range.closedOpen(9, 12), Range.closedOpen(12, 14));
 * busy.asRanges();                            // [[9, 14)]
 * busy.complement(Range.closedOpen(9, 17));  // [[14, 17)]
 * }</pre>
 *
 * <p>Endpoints and comparators must remain stable. Equality uses the stored
 * ranges, including their declared bound types. Passing a null range or
 * collection throws {@link NullPointerException}.
 *
 * @implNote Construction sorts a snapshot. Point queries take logarithmic
 * time. Intersection and difference advance through the two lists in order.
 * @param <T> the element type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class RangeSet<T> {
    private final List<Range<T>> ranges;

    private RangeSet(List<Range<T>> normalized) {
        ranges = List.copyOf(normalized);
    }

    /**
     * Creates the union of the supplied ranges. With no arguments this
     * creates an empty set.
     *
     * @param ranges the ranges in any order
     * @param <T>    the element type
     * @return a normalized snapshot
     * @throws IllegalArgumentException if the orderings differ
     */
    @SafeVarargs
    public static <T> RangeSet<T> of(Range<T>... ranges) {
        return copyOf(Arrays.asList(ranges));
    }

    /**
     * Reads the source once and merges all connected intervals.
     *
     * @param ranges the ranges to combine
     * @param <T>    the element type
     * @return a normalized snapshot
     * @throws IllegalArgumentException if the orderings differ
     */
    public static <T> RangeSet<T> copyOf(Iterable<? extends Range<T>> ranges) {
        var sorted = new ArrayList<Range<T>>();
        boolean universal = false;
        for (var range : ranges) {
            if (range.isEmpty()) continue;
            if (range.isAll()) {
                universal = true;
                continue;
            }
            if (!sorted.isEmpty()) sorted.getFirst().requireCompatible(range);
            sorted.add(range);
        }
        if (universal) return new RangeSet<>(List.of(Range.all()));
        sorted.sort(Range::compareLower);
        var result = new ArrayList<Range<T>>();
        for (var range : sorted) {
            if (result.isEmpty() || result.getLast().hasGapBefore(range)) result.add(range);
            else result.set(result.size() - 1, result.getLast().span(range));
        }
        return new RangeSet<>(result);
    }

    /**
     * Tests whether the union contains no elements.
     *
     * @return true for the empty union
     */
    public boolean isEmpty() {
        return ranges.isEmpty();
    }

    /**
     * Searches the ordered intervals for a value.
     *
     * @param value the value to find
     * @return whether a range contains the value, always false for null
     */
    public boolean contains(T value) {
        return Range.containing(ranges, value) != null;
    }

    /**
     * Tests whether every element of an interval belongs to the union.
     * The empty interval is enclosed by every set.
     *
     * @param range the interval to check
     * @return whether the interval is enclosed
     * @throws IllegalArgumentException if the orderings differ
     */
    public boolean encloses(Range<T> range) {
        if (range.isEmpty()) return true;
        if (isEmpty()) return false;
        ranges.getFirst().requireCompatible(range);
        int low = 0;
        int high = ranges.size();
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (ranges.get(mid).precedes(range)) low = mid + 1;
            else high = mid;
        }
        return low < ranges.size() && ranges.get(low).containsRange(range);
    }

    /**
     * Returns the portions of a bounding interval outside this union.
     *
     * @param bounds the domain in which gaps are wanted
     * @return the gaps in ascending order
     * @throws IllegalArgumentException if the orderings differ
     */
    public RangeSet<T> complement(Range<T> bounds) {
        return RangeSet.of(bounds).difference(this);
    }

    /**
     * Combines all values present in at least one set.
     *
     * @param other the other set
     * @return the union
     * @throws IllegalArgumentException if the orderings differ
     */
    public RangeSet<T> union(RangeSet<T> other) {
        var combined = new ArrayList<>(ranges);
        combined.addAll(other.ranges);
        return copyOf(combined);
    }

    /**
     * Finds the values shared by both sets.
     *
     * @param other the other set
     * @return the intersection
     * @throws IllegalArgumentException if the orderings differ
     */
    public RangeSet<T> intersection(RangeSet<T> other) {
        requireNonNull(other, "other");
        var result = new ArrayList<Range<T>>();
        int i = 0;
        int j = 0;
        while (i < ranges.size() && j < other.ranges.size()) {
            var left = ranges.get(i);
            var right = other.ranges.get(j);
            var shared = left.intersection(right);
            if (!shared.isEmpty()) result.add(shared);
            int order = left.compareUpper(right);
            if (order <= 0) i++;
            if (order >= 0) j++;
        }
        return new RangeSet<>(result);
    }

    /**
     * Removes every value belonging to the other set, splitting intervals
     * around excluded portions as necessary.
     *
     * @param other the values to exclude
     * @return the remaining intervals
     * @throws IllegalArgumentException if the orderings differ
     */
    public RangeSet<T> difference(RangeSet<T> other) {
        requireNonNull(other, "other");
        if (isEmpty() || other.isEmpty()) return this;
        ranges.getFirst().requireCompatible(other.ranges.getFirst());
        var result = new ArrayList<Range<T>>();
        int index = 0;
        for (var range : ranges) {
            var rest = range;
            while (index < other.ranges.size()) {
                var removed = other.ranges.get(index);
                if (rest.precedes(removed)) break;
                if (rest.overlaps(removed)) {
                    var left = rest.intersection(removed.below());
                    if (!left.isEmpty()) result.add(left);
                    rest = rest.intersection(removed.above());
                    if (rest.isEmpty()) break;
                }
                index++;
            }
            if (!rest.isEmpty()) result.add(rest);
        }
        return new RangeSet<>(result);
    }

    /**
     * Covers all stored intervals, including the gaps between them.
     *
     * @return the outermost interval or {@link Range#empty()} for an empty set
     */
    public Range<T> span() {
        return isEmpty() ? Range.empty() : ranges.getFirst().span(ranges.getLast());
    }

    /**
     * Exposes the minimal list of intervals without copying their endpoints.
     *
     * @return an unmodifiable list in lower-bound order
     */
    public List<Range<T>> asRanges() {
        return ranges;
    }

    /**
     * Compares the normalized ranges, including their bound types and orderings.
     *
     * @param other the object to compare
     * @return true if both sets contain equal stored ranges
     */
    @Override
    public boolean equals(Object other) {
        return other instanceof RangeSet<?> set && ranges.equals(set.ranges);
    }

    /**
     * Computes the hash of the ordered range list.
     *
     * @return the hash code
     */
    @Override
    public int hashCode() {
        return ranges.hashCode();
    }

    /**
     * Formats the stored ranges in lower-bound order.
     *
     * @return the ordered range list as text
     */
    @Override
    public String toString() {
        return ranges.toString();
    }
}
