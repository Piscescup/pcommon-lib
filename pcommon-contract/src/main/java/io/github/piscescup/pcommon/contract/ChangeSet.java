package io.github.piscescup.pcommon.contract;

import java.util.Set;

/**
 * Changes to uniquely keyed entries between two states. The sets are disjoint
 * and read-only. A key present in both states belongs to {@link #modified()}
 * only when its value changed under the comparison's equality policy.
 *
 * @param <K> the key type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public interface ChangeSet<K> {
    /**
     * {@return keys present only in the new state}
     */
    Set<K> created();

    /**
     * {@return keys present in both states whose values changed}
     */
    Set<K> modified();

    /**
     * {@return keys present only in the original state}
     */
    Set<K> deleted();

    /**
     * {@return whether there are no changes}
     */
    default boolean isEmpty() {
        return created().isEmpty() && modified().isEmpty() && deleted().isEmpty();
    }

    /**
     * {@return the total number of changed keys}
     */
    default long size() {
        return (long) created().size() + modified().size() + deleted().size();
    }
}
