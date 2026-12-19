package io.github.piscescup.pcommon.diff.change;

/**
 * A {@link Change} recording an item whose identifier appears only in the
 * original state.
 *
 * <p>Both {@code identifier} and {@code item} may be {@code null} and are
 * retained by reference. Calling {@link #reverse()} produces a
 * {@link Creation} with the same identifier and item. When applied by a
 * {@link io.github.piscescup.pcommon.diff.patch.MapPatch}, a deletion expects
 * the key to be present and mapped to a value equal to {@code item} (via
 * {@link java.util.Objects#equals(Object, Object)}) under strict or skip
 * conflict policies.
 *
 * <p>Equality, hashing, and {@code toString()} follow standard record
 * semantics; keep referenced identifiers and items stable while storing
 * instances in hash-based collections.
 *
 * <pre>{@code
 * Deletion<String, Integer> removed = new Deletion<>("port", 8080);
 * Creation<String, Integer> restored = removed.reverse(); // Creation[identifier=port, item=8080]
 * }</pre>
 *
 * @param <I>        the identifier type
 * @param <T>        the item type
 * @param identifier the item's identifier, possibly {@code null}
 * @param item       the original item, possibly {@code null}
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see io.github.piscescup.pcommon.diff.group.Deletions
 * @since 1.0.0
 */
public record Deletion<I, T>(I identifier, T item) implements Change<I, T> {
    @Override
    public Creation<I, T> reverse() {
        return new Creation<>(identifier, item);
    }
}
