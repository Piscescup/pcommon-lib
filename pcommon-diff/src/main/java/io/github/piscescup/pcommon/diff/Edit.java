package io.github.piscescup.pcommon.diff;

import java.util.Objects;

/**
 * A single step in a {@link ListDiff} edit script. The zero-based indices
 * identify the cursors in both sequences immediately before the step.
 *
 * <p>A keep advances both cursors, an insertion only the target cursor,
 * and a deletion only the source cursor. The cursor on a side that does
 * not advance may point one past the end of that sequence.
 *
 * <pre>{@code
 * var step = new Edit<>(Edit.Kind.INSERT, 0, 0, "first");
 * step.reverse(); // delete "first" at the same position
 * }</pre>
 *
 * @param <T>         the element type
 * @param kind        the operation to perform
 * @param beforeIndex the source cursor
 * @param afterIndex  the target cursor
 * @param value       the source element for keeps and deletions, or the inserted element
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record Edit<T>(Kind kind, int beforeIndex, int afterIndex, T value) {
    /**
     * The three operations of a shortest insert/delete script.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public enum Kind {
        /**
         * Consume matching elements in both lists.
         */
        KEEP,
        /**
         * Copy a new element from the target.
         */
        INSERT,
        /**
         * Remove an element from the source.
         */
        DELETE
    }

    /**
     * Creates an edit with non-negative cursors. Values may be null.
     *
     * @param kind        the operation to perform
     * @param beforeIndex the source cursor before the operation
     * @param afterIndex  the target cursor before the operation
     * @param value       the element kept, inserted or deleted
     * @throws NullPointerException if the kind is null
     * @throws IllegalArgumentException if either cursor is negative
     */
    public Edit {
        Objects.requireNonNull(kind, "kind");
        if (beforeIndex < 0 || afterIndex < 0) throw new IllegalArgumentException("Negative edit index");
    }

    /**
     * Exchanges the two cursors and inverts the operation.
     *
     * @return a step in the opposite direction
     */
    public Edit<T> reverse() {
        var inverse = switch (kind) {
            case KEEP -> Kind.KEEP;
            case INSERT -> Kind.DELETE;
            case DELETE -> Kind.INSERT;
        };
        return new Edit<>(inverse, afterIndex, beforeIndex, value);
    }
}
