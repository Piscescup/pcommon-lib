package io.github.piscescup.pcommon.diff.group;

import io.github.piscescup.pcommon.diff.change.Creation;

import java.util.Collection;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Creations in encounter order of the new state.
 *
 * @param <I> the identifier type
 * @param <T> the item type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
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
