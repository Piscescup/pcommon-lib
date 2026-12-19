package io.github.piscescup.pcommon.lang.entry;

import java.io.Serial;
import java.io.Serializable;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * An immutable 5-element {@link Entry} record holding components in declaration order.
 *
 * <p>{@code null} values are permitted for any component. As a record, this type
 * is shallowly immutable (component references cannot be reassigned, though the
 * referenced objects may themselves be mutable) and is thread-safe when all
 * component values are immutable or effectively immutable. Value-based
 * {@code equals}, {@code hashCode}, and {@code toString} are derived from all
 * five components.
 *
 * <p>{@link #arity()} always returns {@code 5}, and {@link #toList()} returns an
 * unmodifiable {@link List} containing {@code [x1, x2, x3, x4, x5]} with
 * {@code null} values preserved. Instances are {@link Serializable} when all
 * component values are serializable.
 *
 * <pre>{@code
 * QuinEntry<String, String, Integer, String, Boolean> entry =
 *     new QuinEntry<>("GET", "/items", 200, "ok", true);
 * int status = entry.x3();         // 200
 * List<?> values = entry.toList(); // ["GET", "/items", 200, "ok", true]
 * }</pre>
 *
 * @param x1   the first component
 * @param x2   the second component
 * @param x3   the third component
 * @param x4   the fourth component
 * @param x5   the fifth component
 * @param <X1> the type of the first component
 * @param <X2> the type of the second component
 * @param <X3> the type of the third component
 * @param <X4> the type of the fourth component
 * @param <X5> the type of the fifth component
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Entry
 * @see QuadEntry
 * @since 1.0.0
 */
public record QuinEntry<X1, X2, X3, X4, X5>(X1 x1, X2 x2, X3 x3, X4 x4, X5 x5) implements Entry, Serializable {
    @Serial
    private static final long serialVersionUID = 7861L;

    @Override
    public int arity() {
        return 5;
    }

    @Override
    public List<?> toList() {
        return Collections.unmodifiableList(Arrays.asList(x1, x2, x3, x4, x5));
    }
}
