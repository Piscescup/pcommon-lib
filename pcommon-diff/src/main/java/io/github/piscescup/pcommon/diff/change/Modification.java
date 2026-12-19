package io.github.piscescup.pcommon.diff.change;

/**
 * A {@link Change} recording an item whose identifier appears in both states
 * and whose value differed under the comparison policy.
 *
 * <p>{@code identifier}, {@code before}, and {@code after} may all be
 * {@code null} and are retained by reference, so a transition to or from
 * {@code null} remains distinct from {@link Creation} or {@link Deletion}.
 * Calling {@link #reverse()} produces a {@code Modification} with the same
 * identifier and swapped {@code before} and {@code after} values. When applied
 * by a {@link io.github.piscescup.pcommon.diff.patch.MapPatch}, a modification
 * expects the key to be present and mapped to a value equal to {@code before}
 * (via {@link java.util.Objects#equals(Object, Object)}) under strict or skip
 * conflict policies.
 *
 * <p>Equality, hashing, and {@code toString()} follow standard record
 * semantics; keep referenced identifiers and items stable while storing
 * instances in hash-based collections.
 *
 * <pre>{@code
 * Modification<String, Integer> edit = new Modification<>("port", 8080, 9090);
 * Modification<String, Integer> undone = edit.reverse(); // Modification[identifier=port, before=9090, after=8080]
 * }</pre>
 *
 * @param <I>        the identifier type
 * @param <T>        the item type
 * @param identifier the item's identifier, possibly {@code null}
 * @param before     the original item, possibly {@code null}
 * @param after      the new item, possibly {@code null}
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see io.github.piscescup.pcommon.diff.group.Modifications
 * @since 1.0.0
 */
public record Modification<I, T>(I identifier, T before, T after) implements Change<I, T> {
    @Override
    public Modification<I, T> reverse() {
        return new Modification<>(identifier, after, before);
    }
}
