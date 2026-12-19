package io.github.piscescup.pcommon.lang.entry;

import java.io.Serial;
import java.io.Serializable;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * An immutable 3-element {@link Entry} record holding components in declaration order.
 *
 * <p>{@code null} values are permitted for any component. As a record, this type
 * is shallowly immutable (component references cannot be reassigned, though the
 * referenced objects may themselves be mutable) and is thread-safe when all
 * component values are immutable or effectively immutable. Value-based
 * {@code equals}, {@code hashCode}, and {@code toString} are derived from all
 * three components.
 *
 * <p>{@link #arity()} always returns {@code 3}, and {@link #toList()} returns an
 * unmodifiable {@link List} containing {@code [x1, x2, x3]} with {@code null}
 * values preserved. Instances are {@link Serializable} when all component values
 * are serializable.
 *
 * <pre>{@code
 * TriEntry<String, Integer, Boolean> entry = new TriEntry<>("host", 443, true);
 * boolean tls = entry.x3();        // true
 * List<?> values = entry.toList(); // ["host", 443, true]
 * }</pre>
 *
 * @param x1   the first component
 * @param x2   the second component
 * @param x3   the third component
 * @param <X1> the type of the first component
 * @param <X2> the type of the second component
 * @param <X3> the type of the third component
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Entry
 * @see BinEntry
 * @see QuadEntry
 * @since 1.0.0
 */
public record TriEntry<X1, X2, X3>(X1 x1, X2 x2, X3 x3) implements Entry, Serializable {
    @Serial
    private static final long serialVersionUID = 154487L;

    @Override
    public int arity() {
        return 3;
    }

    @Override
    public List<?> toList() {
        return Collections.unmodifiableList(Arrays.asList(x1, x2, x3));
    }
}
