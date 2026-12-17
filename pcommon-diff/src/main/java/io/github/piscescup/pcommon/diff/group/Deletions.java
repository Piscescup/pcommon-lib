package io.github.piscescup.pcommon.diff.group;

import io.github.piscescup.pcommon.diff.change.Deletion;

import java.util.Collection;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Deletions in encounter order of the original state.
 *
 * @param <I> the identifier type
 * @param <T> the item type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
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
