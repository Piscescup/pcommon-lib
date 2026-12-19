package io.github.piscescup.pcommon.diff.group;

import io.github.piscescup.pcommon.diff.change.Deletion;

import java.util.Collection;
import java.util.Map;
import java.util.function.Predicate;

/**
 * A {@link ChangeGroup} containing {@link Deletion} changes in encounter order
 * of the original state.
 *
 * <p>All returned views are unmodifiable shallow snapshots aligned to this
 * group's iteration order: {@link #items()} preserves duplicate and
 * {@code null} items, and {@link #asMap()} indexes removed items by identifier
 * (supporting {@code null} keys and values). {@link #reverse()} produces a
 * {@link Creations} group with the same iteration order, and both
 * {@link #filter(Predicate)} and {@link #filterIdentifiers(Predicate)} preserve
 * the {@code Deletions} type and reject {@code null} predicates with
 * {@link NullPointerException}.
 *
 * <pre>{@code
 * Map<String, Integer> removedById = deletions.asMap();
 * Collection<Integer> removedItems = deletions.items();
 * Creations<String, Integer> restored = deletions.reverse();
 * }</pre>
 *
 * @param <I> the identifier type
 * @param <T> the item type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Creations
 * @since 1.0.0
 */
public interface Deletions<I, T> extends ChangeGroup<I, Deletion<I, T>> {
    @Override
    Creations<I, T> reverse();

    @Override
    Deletions<I, T> filter(Predicate<? super Deletion<I, T>> predicate);

    @Override
    Deletions<I, T> filterIdentifiers(Predicate<? super I> predicate);

    /**
     * {@return the removed items}
     */
    Collection<T> items();

    /**
     * {@return the removed items indexed by identifier}
     */
    Map<I, T> asMap();
}
