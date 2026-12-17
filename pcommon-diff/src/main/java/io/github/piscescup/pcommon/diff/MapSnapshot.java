package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.collect.MapUtils;
import io.github.piscescup.pcommon.contract.diff.Diffable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;

import static java.util.Objects.requireNonNull;

/**
 * A map captured in encounter order for later comparisons. Changes to the
 * source map do not change the captured associations. Keys are shared and
 * must retain stable equality and hash codes. Values are shared by default.
 * Supply a copier to preserve the state of mutable values.
 *
 * <p>Equality and hashing use the captured mappings regardless of encounter
 * order. Values must also retain stable equality and hash codes while this
 * snapshot is a key in a hash-based collection.
 *
 * <pre>{@code
 * var config = new LinkedHashMap<String, StringBuilder>();
 * config.put("mode", new StringBuilder("dev"));
 * var before = MapSnapshot.capture(config, StringBuilder::toString);
 * config.get("mode").append("-local");
 * var after = MapSnapshot.capture(config, StringBuilder::toString);
 * before.diff(after).modified().find("mode").orElseThrow().before(); // "dev"
 * }</pre>
 *
 * @param <I> the key type
 * @param <T> the captured value type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class MapSnapshot<I, T> implements Diffable<MapSnapshot<I, T>, MapDiff<I, T>> {
    private final Map<I, T> entries;

    private MapSnapshot(Map<I, T> entries) {
        this.entries = entries;
    }

    /**
     * Captures a shallow copy using {@link LinkedHashMap} key equality.
     * Keys and values may be null.
     *
     * @param source the map to capture
     * @param <I>    the key type
     * @param <T>    the value type
     * @return a snapshot in source order
     * @throws NullPointerException     if the source is null
     * @throws IllegalArgumentException if two source keys are equal in the snapshot
     */
    public static <I, T> MapSnapshot<I, T> capture(Map<? extends I, ? extends T> source) {
        return capture(source, Function.identity());
    }

    /**
     * Captures each key with a copy or projection of its value. The copier
     * receives each value once, including nulls, and may return null.
     * Keys use {@link LinkedHashMap} equality and may be null. A duplicate
     * key is rejected before its value is copied.
     *
     * @param source the map to capture
     * @param copier maps each source value to the value to retain
     * @param <I>    the key type
     * @param <S>    the source value type
     * @param <T>    the captured value type
     * @return a snapshot in source order
     * @throws NullPointerException     if the source or copier is null
     * @throws IllegalArgumentException if two source keys are equal in the snapshot
     */
    public static <I, S, T> MapSnapshot<I, T> capture(
        Map<? extends I, ? extends S> source, Function<? super S, ? extends T> copier
    ) {
        requireNonNull(source, "source");
        requireNonNull(copier, "copier");
        return new MapSnapshot<>(MapUtils.mapValues(source, copier));
    }

    /**
     * {@return the unmodifiable map of captured values in source order}
     */
    public Map<I, T> entries() {
        return entries;
    }

    /**
     * Compares captured values using {@link Objects#equals(Object, Object)}.
     *
     * @param after the new state
     * @return changes from this snapshot to the new state
     * @throws NullPointerException if the new state is null
     */
    @Override
    public MapDiff<I, T> diff(MapSnapshot<I, T> after) {
        return diff(after, Objects::equals);
    }

    /**
     * Compares captured values once per shared key in the new state's order.
     * The predicate receives the original and new values, including nulls.
     *
     * @param after    the new state
     * @param sameItem returns true if the captured values are equivalent
     * @return changes from this snapshot to the new state
     * @throws NullPointerException if the new state or predicate is null
     */
    public MapDiff<I, T> diff(MapSnapshot<I, T> after, BiPredicate<? super T, ? super T> sameItem) {
        requireNonNull(after, "after");
        return new MapDiff<>(entries, after.entries, requireNonNull(sameItem, "sameItem"));
    }

    /**
     * Compares captured mappings using {@link Map#equals(Object)}.
     *
     * @param obj the object to compare with this snapshot
     * @return true if it is a map snapshot with the same keys and associated values
     */
    @Override
    public boolean equals(Object obj) {
        return this == obj || obj instanceof MapSnapshot<?, ?> other && entries.equals(other.entries);
    }

    /**
     * {@return the current hash code of the captured mappings}
     */
    @Override
    public int hashCode() {
        return entries.hashCode();
    }

    /**
     * {@return a size summary that omits keys and values}
     */
    @Override
    public String toString() {
        return "MapSnapshot[size=" + entries.size() + "]";
    }
}
