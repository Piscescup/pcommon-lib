package io.github.piscescup.pcommon.contract.diff;

import java.util.Collection;

/**
 * Changes from an original state to a new state, grouped into additions, modifications,
 * and removals.
 *
 * <p>Implementations return non-null, read-only collections from {@link #created()},
 * {@link #modified()}, and {@link #deleted()}. Equal elements may occur more than once
 * within a group or in more than one group. Implementations may provide stronger
 * guarantees about element ordering, uniqueness, disjointness, and immutability.
 *
 * <pre>{@code
 * if (diff.hasChanges()) {
 *     long total = diff.size();
 *     diff.created().forEach(this::onCreated);
 *     diff.modified().forEach(this::onModified);
 *     diff.deleted().forEach(this::onDeleted);
 * }
 * }</pre>
 *
 * @apiNote This interface is commonly paired with {@link Diffable} as the result type.
 * Because {@link #size()} sums the three collection sizes as a {@code long}, it avoids
 * {@code int} overflow even when the individual collections are large, and it counts
 * duplicate occurrences separately.
 * @implSpec The default {@link #isEmpty()} returns {@code true} only when all three
 * collections are empty. The default {@link #hasChanges()} returns {@code !isEmpty()}.
 * The default {@link #size()} returns the {@code long} sum of the sizes of
 * {@link #created()}, {@link #modified()}, and {@link #deleted()}.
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
