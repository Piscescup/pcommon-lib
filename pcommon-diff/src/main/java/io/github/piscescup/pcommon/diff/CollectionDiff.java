package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.collect.CollectionUtils;
import io.github.piscescup.pcommon.collect.MapUtils;

import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;

import static java.util.Objects.requireNonNull;

/**
 * Compares iterables by unique identifier or occurrence count, ignoring
 * changes in position. Each input is traversed once. Null elements are
 * passed through to the supplied functions.
 *
 * <pre>{@code
 * record User(long id, String name) {}
 * var diff = CollectionDiff.byKey(List.of(new User(1, "Bob")),
 *         List.of(new User(1, "Alice")), User::id);
 * diff.modified().find(1L).orElseThrow().after().name(); // Alice
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class CollectionDiff {
    private CollectionDiff() {
    }

    /**
     * Matches items by identifier and compares them with {@link Objects#equals(Object, Object)}.
     *
     * @param before     the original items
     * @param after      the new items
     * @param identifier extracts a unique identifier per input
     * @param <I>        the identifier type
     * @param <T>        the item type
     * @return changes indexed by identifier
     * @throws NullPointerException     if any argument is null
     * @throws IllegalArgumentException if either input contains a duplicate identifier, including null
     */
    public static <I, T> MapDiff<I, T> byKey(
        Iterable<? extends T> before, Iterable<? extends T> after,
        Function<? super T, ? extends I> identifier
    ) {
        return byKey(before, after, identifier, Objects::equals);
    }

    /**
     * Indexes both inputs before comparing matched items. The predicate is
     * called once per shared identifier in the order of the new items.
     *
     * @param before     the original items
     * @param after      the new items
     * @param identifier extracts a unique identifier per input
     * @param sameItem   returns true if the original and new items are equivalent
     * @param <I>        the identifier type
     * @param <T>        the item type
     * @return changes indexed by identifier
     * @throws NullPointerException     if any argument is null
     * @throws IllegalArgumentException if either input contains a duplicate identifier, including null
     */
    public static <I, T> MapDiff<I, T> byKey(
        Iterable<? extends T> before, Iterable<? extends T> after,
        Function<? super T, ? extends I> identifier, BiPredicate<? super T, ? super T> sameItem
    ) {
        requireNonNull(before, "before");
        requireNonNull(after, "after");
        requireNonNull(identifier, "identifier");
        requireNonNull(sameItem, "sameItem");
        return new MapDiff<>(MapUtils.indexBy(before, identifier), MapUtils.indexBy(after, identifier), sameItem);
    }

    /**
     * Compares occurrence counts, including those of null. An element appearing
     * for the first time is created, one disappearing entirely is deleted, and
     * a change between two positive counts is a modification.
     *
     * @param before the original elements
     * @param after  the new elements
     * @param <T>    the element type
     * @return changes indexed by element, with counts as items
     * @throws NullPointerException if either input is null
     */
    public static <T> MapDiff<T, Long> byCount(Iterable<? extends T> before, Iterable<? extends T> after) {
        requireNonNull(before, "before");
        requireNonNull(after, "after");
        return new MapDiff<>(CollectionUtils.frequencyMap(before), CollectionUtils.frequencyMap(after), Objects::equals);
    }
}
