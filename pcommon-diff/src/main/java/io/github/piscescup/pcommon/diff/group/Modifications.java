package io.github.piscescup.pcommon.diff.group;

import io.github.piscescup.pcommon.diff.change.Modification;

import java.util.Collection;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Modifications in encounter order of the new state. The original and new
 * item views follow the same identifier order, even when the input order
 * changed between states.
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
