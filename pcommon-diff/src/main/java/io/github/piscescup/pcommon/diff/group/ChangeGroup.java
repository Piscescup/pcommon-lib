package io.github.piscescup.pcommon.diff.group;

import io.github.piscescup.pcommon.diff.change.Change;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * An ordered, unmodifiable shallow snapshot of changes of one kind. Each
 * change is non-null and has a unique identifier. Identifiers and items may
 * be {@code null}. All collection and map views are unmodifiable and follow
 * the group's iteration order. Item views preserve duplicates.
 *
 * <p>Groups returned by {@link io.github.piscescup.pcommon.diff.MapDiff}
 * compare equal only to other built-in groups of the same kind with the
 * same changes by identifier. Equality and hashing ignore iteration order.
 * Keep identifiers and items stable while using a group as a hash key.
 * The string representation shows only the group kind and size, for
 * example {@code Creations[size=2]}.
 *
 * @param <I> the identifier type
 * @param <C> the type of change in this group
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public interface ChangeGroup<I, C extends Change<I, ?>> extends Collection<C> {
    /**
     * {@return the identifiers in iteration order}
     */
    Set<I> identifiers();

    /**
     * Looks up the change itself, so an item with a {@code null} value
     * still yields a present result.
     *
     * @param identifier the identifier to look up, possibly {@code null}
     * @return the change, or an empty optional if the identifier is absent
     */
    Optional<C> find(I identifier);

    /**
     * Checks membership by identifier.
     *
     * @param identifier the identifier to look up, possibly {@code null}
     * @return whether this group contains a change for the identifier
     */
    default boolean containsIdentifier(I identifier) {
        return identifiers().contains(identifier);
    }

    /**
     * {@return the inverse changes in this group's iteration order}
     */
    ChangeGroup<I, ?> reverse();

    /**
     * Retains matching changes in iteration order.
     *
     * @param predicate the condition tested once per change
     * @return the selected changes
     * @throws NullPointerException if the predicate is null
     */
    ChangeGroup<I, C> filter(Predicate<? super C> predicate);

    /**
     * Retains changes whose identifiers match, in iteration order.
     *
     * @param predicate the condition tested once per identifier, including null
     * @return the selected changes
     * @throws NullPointerException if the predicate is null
     */
    ChangeGroup<I, C> filterIdentifiers(Predicate<? super I> predicate);
}
