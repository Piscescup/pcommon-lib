package io.github.piscescup.pcommon.contract.diff;

import java.util.Collection;

/**
 * Changes from an original state to a new state, grouped by kind.
 * Implementations return non-null, read-only collections. Equal elements may
 * occur more than once or in more than one group. Implementations can give
 * stronger guarantees about ordering, uniqueness and disjointness.
 *
 * @param <T> the common type of changes reported by the three groups
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public interface Difference<T> {
    /**
     * {@return changes describing additions to the new state}
     */
    Collection<? extends T> created();

    /**
     * {@return changes describing modifications under the comparison policy}
     */
    Collection<? extends T> modified();

    /**
     * {@return changes describing removals from the original state}
     */
    Collection<? extends T> deleted();

    /**
     * {@return whether there are no changes}
     */
    default boolean isEmpty() {
        return created().isEmpty() && modified().isEmpty() && deleted().isEmpty();
    }

    /**
     * {@return whether any changes were reported}
     */
    default boolean hasChanges() {
        return !isEmpty();
    }

    /**
     * {@return the sum of the three collection sizes, counting repeated elements separately}
     */
    default long size() {
        return (long) created().size() + modified().size() + deleted().size();
    }
}
