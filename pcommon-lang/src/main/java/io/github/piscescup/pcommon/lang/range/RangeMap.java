package io.github.piscescup.pcommon.lang.range;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static java.util.Objects.requireNonNull;

/**
 * An immutable mapping from nonempty, disjoint {@link Range ranges} to
 * non-null values. A point can belong to at most one entry. Adjacent entries
 * retain their boundaries even when their values are equal.
 *
 * <pre>{@code
 * var rates = RangeMap.<Integer, String>builder()
 *     .put(Range.lessThan(10), "standard")
 *     .put(Range.atLeast(10), "bulk")
 *     .build();
 * rates.get(10);                                 // "bulk"
 * rates.subRangeMap(Range.closed(8, 12)).get(7); // null
 * }</pre>
 *
 * <p>Each map is a shallow snapshot. Endpoints and their ordering must remain
 * stable. Queries are thread-safe when the endpoints and comparator can be
 * shared across threads.
 *
 * @implNote The ordered range index supports logarithmic point queries.
 * @param <K> the point type
 * @param <V> the mapped value type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class RangeMap<K, V> {
    private final Map<Range<K>, V> entries;
    private final List<Range<K>> ranges;

    private RangeMap(LinkedHashMap<Range<K>, V> entries) {
        this.entries = Collections.unmodifiableMap(entries);
        ranges = List.copyOf(entries.keySet());
    }

    /**
     * Starts a reusable builder for disjoint mappings.
     *
     * @param <K> the point type
     * @param <V> the mapped value type
     * @return an empty builder
     */
    public static <K, V> Builder<K, V> builder() {
        return new Builder<>();
    }

    /**
     * Takes a shallow snapshot of an existing map in lower-bound order.
     *
     * @param source the mappings to copy
     * @param <K>    the point type
     * @param <V>    the mapped value type
     * @return the ordered range map
     * @throws IllegalArgumentException if ranges overlap, are empty or use different orderings
     */
    public static <K, V> RangeMap<K, V> copyOf(Map<Range<K>, ? extends V> source) {
        var builder = RangeMap.<K, V>builder();
        source.forEach(builder::put);
        return builder.build();
    }

    /**
     * Looks up the value associated with a point.
     *
     * @param key the point to find
     * @return its value, or null for a null or unmapped point
     */
    public V get(K key) {
        return entries.get(Range.containing(ranges, key));
    }

    /**
     * Locates the entire interval and value associated with a point.
     *
     * @param key the point to find
     * @return an immutable entry, or null for a null or unmapped point
     */
    public Map.Entry<Range<K>, V> getEntry(K key) {
        Range<K> range = Range.containing(ranges, key);
        return range == null ? null : Map.entry(range, entries.get(range));
    }

    /**
     * Clips each mapping to its intersection with the supplied interval.
     * Mappings with an empty intersection are discarded.
     *
     * @param bounds the interval to keep
     * @return a map containing the clipped entries
     * @throws IllegalArgumentException if the orderings differ
     */
    public RangeMap<K, V> subRangeMap(Range<K> bounds) {
        requireNonNull(bounds, "bounds");
        var clipped = new LinkedHashMap<Range<K>, V>();
        entries.forEach((range, value) -> {
            var part = range.intersection(bounds);
            if (!part.isEmpty()) clipped.put(part, value);
        });
        return new RangeMap<>(clipped);
    }

    /**
     * Returns the stored intervals together with their values.
     *
     * @return an unmodifiable map in lower-bound order
     */
    public Map<Range<K>, V> asMapOfRanges() {
        return entries;
    }

    /**
     * Compares range keys and associated values using map equality.
     *
     * @param other the object to compare
     * @return true if both maps store the same range-to-value mappings
     */
    @Override
    public boolean equals(Object other) {
        return other instanceof RangeMap<?, ?> map && entries.equals(map.entries);
    }

    /**
     * Computes the hash of the stored range-to-value mappings.
     *
     * @return the hash code
     */
    @Override
    public int hashCode() {
        return entries.hashCode();
    }

    /**
     * Formats the range-to-value mappings in lower-bound order.
     *
     * @return the ordered map as text
     */
    @Override
    public String toString() {
        return entries.toString();
    }

    /**
     * Collects range mappings in any order. Each call to {@link #build()}
     * validates overlaps and produces an independent snapshot.
     *
     * @param <K> the point type
     * @param <V> the mapped value type
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder<K, V> {
        private final List<Map.Entry<Range<K>, V>> pending = new ArrayList<>();
        private Range<K> ordering;

        private Builder() {
        }

        /**
         * Registers a mapping without replacing previously registered entries.
         *
         * @param range the nonempty range
         * @param value the non-null value
         * @return this builder
         * @throws IllegalArgumentException if the range is empty or the ordering is incompatible
         */
        public Builder<K, V> put(Range<K> range, V value) {
            if (range.isEmpty()) throw new IllegalArgumentException("Cannot map an empty range");
            if (ordering != null) ordering.requireCompatible(range);
            pending.add(Map.entry(range, value));
            if (ordering == null && !range.isAll()) ordering = range;
            return this;
        }

        /**
         * Orders the pending mappings and verifies that each point maps at most once.
         *
         * @return the immutable mapping
         * @throws IllegalArgumentException if any two ranges overlap
         */
        public RangeMap<K, V> build() {
            var sorted = new ArrayList<>(pending);
            if (sorted.size() > 1 && sorted.getFirst().getKey().isAll()) {
                throw new IllegalArgumentException("The universal range overlaps every nonempty range");
            }
            sorted.sort((a, b) -> a.getKey().compareLower(b.getKey()));
            var result = LinkedHashMap.<Range<K>, V>newLinkedHashMap(sorted.size());
            Range<K> previous = null;
            for (var entry : sorted) {
                var range = entry.getKey();
                if (previous != null && previous.overlaps(range)) {
                    throw new IllegalArgumentException("Overlapping ranges");
                }
                result.put(range, entry.getValue());
                previous = range;
            }
            return new RangeMap<>(result);
        }
    }
}
