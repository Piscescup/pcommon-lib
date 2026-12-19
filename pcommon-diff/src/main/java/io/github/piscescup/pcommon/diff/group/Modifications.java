package io.github.piscescup.pcommon.diff.group;

import io.github.piscescup.pcommon.diff.change.Modification;

import java.util.Collection;
import java.util.Map;
import java.util.function.Predicate;

/**
 * A {@link ChangeGroup} containing {@link Modification} changes in encounter
 * order of the new state.
 *
 * <p>All returned views—{@link #beforeItems()}, {@link #afterItems()},
 * {@link #beforeMap()}, and {@link #afterMap()}—are unmodifiable shallow
 * snapshots aligned to the same identifier iteration order, even when input
 * order changed between states. Item views preserve duplicates and {@code null}
 * values; map views support {@code null} keys and values.
 *
 * <p>{@link #reverse()} returns a {@code Modifications} group with the same
 * iteration order and swapped before/after views. Both
 * {@link #filter(Predicate)} and {@link #filterIdentifiers(Predicate)} preserve
 * the {@code Modifications} type and reject {@code null} predicates with
 * {@link NullPointerException}.
 *
 * <pre>{@code
 * Map<String, Integer> before = modifications.beforeMap();
 * Map<String, Integer> after = modifications.afterMap();
 * Modifications<String, Integer> undone = modifications.reverse();
 * }</pre>
 *
 * @param <I> the identifier type
 * @param <T> the item type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public interface Modifications<I, T> extends ChangeGroup<I, Modification<I, T>> {
    @Override
    Modifications<I, T> reverse();

    @Override
    Modifications<I, T> filter(Predicate<? super Modification<I, T>> predicate);

    @Override
    Modifications<I, T> filterIdentifiers(Predicate<? super I> predicate);

    /**
     * {@return the items before modification}
     */
    Collection<T> beforeItems();

    /**
     * {@return the items after modification}
     */
    Collection<T> afterItems();

    /**
     * {@return the original items indexed by identifier}
     */
    Map<I, T> beforeMap();

    /**
     * {@return the new items indexed by identifier}
     */
    Map<I, T> afterMap();
}
