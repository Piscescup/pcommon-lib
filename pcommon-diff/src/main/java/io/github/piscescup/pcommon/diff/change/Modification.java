package io.github.piscescup.pcommon.diff.change;

/**
 * An item whose identifier occurs in both states and whose value changed
 * under the comparison policy.
 *
 * @param <I>        the identifier type
 * @param <T>        the item type
 * @param identifier the item's identifier, possibly {@code null}
 * @param before     the original item, possibly {@code null}
 * @param after      the new item, possibly {@code null}
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record Modification<I, T>(I identifier, T before, T after) implements Change<I, T> {
    @Override
    public Modification<I, T> reverse() {
        return new Modification<>(identifier, after, before);
    }
}
