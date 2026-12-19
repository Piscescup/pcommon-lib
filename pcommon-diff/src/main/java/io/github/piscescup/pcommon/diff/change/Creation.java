package io.github.piscescup.pcommon.diff.change;

/**
 * A {@link Change} recording an item whose identifier appears only in the new
 * state.
 *
 * <p>Both {@code identifier} and {@code item} may be {@code null} and are
 * retained by reference. Calling {@link #reverse()} produces a
 * {@link Deletion} with the same identifier and item. When applied by a
 * {@link io.github.piscescup.pcommon.diff.patch.MapPatch}, a creation expects
 * the key to be absent from the target map under strict or skip conflict
 * policies.
 *
 * <p>Equality, hashing, and {@code toString()} follow standard record
 * semantics; keep referenced identifiers and items stable while storing
 * instances in hash-based collections.
 *
 * <pre>{@code
 * Creation<String, Integer> added = new Creation<>("port", 8080);
 * Deletion<String, Integer> undone = added.reverse(); // Deletion[identifier=port, item=8080]
 * }</pre>
 *
 * @param <I>        the identifier type
 * @param <T>        the item type
 * @param identifier the item's identifier, possibly {@code null}
 * @param item       the new item, possibly {@code null}
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see io.github.piscescup.pcommon.diff.group.Creations
 * @since 1.0.0
 */
public record Creation<I, T>(I identifier, T item) implements Change<I, T> {
    @Override
    public Deletion<I, T> reverse() {
        return new Deletion<>(identifier, item);
    }
}
