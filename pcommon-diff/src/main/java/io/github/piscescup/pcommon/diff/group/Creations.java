package io.github.piscescup.pcommon.diff.group;

import io.github.piscescup.pcommon.diff.change.Creation;

import java.util.Collection;
import java.util.Map;
import java.util.function.Predicate;

/**
 * A {@link ChangeGroup} containing {@link Creation} changes in encounter order
 * of the new state.
 *
 * <p>All returned views are unmodifiable shallow snapshots aligned to this
 * group's iteration order: {@link #items()} preserves duplicate and
 * {@code null} items, and {@link #asMap()} indexes newly introduced items by
 * identifier (supporting {@code null} keys and values). {@link #reverse()}
 * produces a {@link Deletions} group with the same iteration order, and both
 * {@link #filter(Predicate)} and {@link #filterIdentifiers(Predicate)} preserve
 * the {@code Creations} type and reject {@code null} predicates with
 * {@link NullPointerException}.
 *
 * <pre>{@code
 * Map<String, Integer> addedById = creations.asMap();
 * Collection<Integer> addedItems = creations.items();
 * Deletions<String, Integer> undone = creations.reverse();
 * }</pre>
 *
 * @param <I> the identifier type
 * @param <T> the item type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Deletions
 * @since 1.0.0
 */
public interface Creations<I, T> extends ChangeGroup<I, Creation<I, T>> {
    @Override
    Deletions<I, T> reverse();

    @Override
    Creations<I, T> filter(Predicate<? super Creation<I, T>> predicate);

    @Override
    Creations<I, T> filterIdentifiers(Predicate<? super I> predicate);

    /**
     * {@return the newly introduced items}
     */
    Collection<T> items();

    /**
     * {@return the new items indexed by identifier}
     */
    Map<I, T> asMap();
}
