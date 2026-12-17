package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.collect.MapUtils;
import io.github.piscescup.pcommon.contract.diff.Diffable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;

import static java.util.Objects.requireNonNull;

/**
 * Items captured by unique identifier in encounter order. Capture visits
 * the source once. Later comparisons use the stored identifiers and items
 * without revisiting the source or invoking the capture functions.
 * Identifiers must retain stable equality and hash codes. Items are shared
 * by default. Supply a copier to preserve the state of mutable items.
 *
 * <p>Equality and hashing use the captured index regardless of encounter
 * order. Items must also retain stable equality and hash codes while this
 * snapshot is a key in a hash-based collection.
 *
 * <pre>{@code
 * record User(long id, String name) {}
 * var before = CollectionSnapshot.capture(List.of(new User(1, "Bob")), User::id);
 * var after = CollectionSnapshot.capture(List.of(new User(1, "Alice")), User::id);
 * before.diff(after).modified().find(1L).orElseThrow().after().name(); // "Alice"
 * }</pre>
 *
 * @param <I> the identifier type
 * @param <T> the captured item type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class CollectionSnapshot<I, T> implements Diffable<CollectionSnapshot<I, T>, MapDiff<I, T>> {
    private final Map<I, T> entries;

    private CollectionSnapshot(Map<I, T> entries) {
        this.entries = entries;
    }

    /**
     * Captures a shallow index using {@link LinkedHashMap} key equality.
     * The extractor receives each item once, including nulls.
     *
     * @param source     the items to capture
     * @param identifier extracts a unique identifier from each item
     * @param <I>        the identifier type
     * @param <T>        the item type
     * @return a snapshot in source order
     * @throws NullPointerException     if any argument is null
     * @throws IllegalArgumentException if an identifier occurs twice, including null
     */
    public static <I, T> CollectionSnapshot<I, T> capture(
        Iterable<? extends T> source, Function<? super T, ? extends I> identifier
    ) {
        return new CollectionSnapshot<>(MapUtils.indexBy(source, identifier));
    }

    /**
     * Extracts the identifier from each source item and then copies or
     * projects that item before advancing the iterator. Both functions
     * receive null items and may return null. Identifiers use
     * {@link LinkedHashMap} key equality.
     *
     * @param source     the items to capture
     * @param identifier extracts a unique identifier from each source item
     * @param copier     maps each source item to the value to retain
     * @param <I>        the identifier type
     * @param <S>        the source item type
     * @param <T>        the captured item type
     * @return a snapshot in source order
     * @throws NullPointerException     if any argument is null
     * @throws IllegalArgumentException if an identifier occurs twice, including null
     */
    public static <I, S, T> CollectionSnapshot<I, T> capture(
        Iterable<? extends S> source, Function<? super S, ? extends I> identifier,
        Function<? super S, ? extends T> copier
    ) {
        requireNonNull(source, "source");
        requireNonNull(identifier, "identifier");
        requireNonNull(copier, "copier");
        var entries = new LinkedHashMap<I, T>();
        for (S item : source) {
            I id = identifier.apply(item);
            if (entries.containsKey(id)) throw new IllegalArgumentException("Duplicate identifier " + id);
            entries.put(id, copier.apply(item));
        }
        return new CollectionSnapshot<>(Collections.unmodifiableMap(entries));
    }

    /**
     * {@return the unmodifiable index of captured items in source order}
     */
    public Map<I, T> entries() {
        return entries;
    }

    /**
     * Matches by captured identifier and compares items with {@link Objects#equals(Object, Object)}.
     *
     * @param after the new state
     * @return changes from this snapshot to the new state
     * @throws NullPointerException if the new state is null
     */
    @Override
    public MapDiff<I, T> diff(CollectionSnapshot<I, T> after) {
        return diff(after, Objects::equals);
    }

    /**
     * Compares captured items once per shared identifier in the new state's
     * order. The predicate receives the original and new items, including nulls.
     *
     * @param after    the new state
     * @param sameItem returns true if the captured items are equivalent
     * @return changes from this snapshot to the new state
     * @throws NullPointerException if the new state or predicate is null
     */
    public MapDiff<I, T> diff(CollectionSnapshot<I, T> after, BiPredicate<? super T, ? super T> sameItem) {
        requireNonNull(after, "after");
        return new MapDiff<>(entries, after.entries, requireNonNull(sameItem, "sameItem"));
    }

    /**
     * Compares captured indexes using {@link Map#equals(Object)}.
     *
     * @param obj the object to compare with this snapshot
     * @return true if it is a collection snapshot with the same identifiers and associated items
     */
    @Override
    public boolean equals(Object obj) {
        return this == obj || obj instanceof CollectionSnapshot<?, ?> other && entries.equals(other.entries);
    }

    /**
     * {@return the current hash code of the captured index}
     */
    @Override
    public int hashCode() {
        return entries.hashCode();
    }

    /**
     * {@return a size summary that omits identifiers and items}
     */
    @Override
    public String toString() {
        return "CollectionSnapshot[size=" + entries.size() + "]";
    }
}
