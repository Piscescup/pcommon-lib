package io.github.piscescup.pcommon.diff.change;

/**
 * An item whose identifier occurs only in the original state.
 *
 * @param <I>        the identifier type
 * @param <T>        the item type
 * @param identifier the item's identifier, possibly {@code null}
 * @param item       the original item, possibly {@code null}
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record Deletion<I, T>(I identifier, T item) implements Change<I, T> {
    @Override
    public Creation<I, T> reverse() {
        return new Creation<>(identifier, item);
    }
}
