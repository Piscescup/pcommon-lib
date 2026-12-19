package io.github.piscescup.pcommon.lang.entry;

import java.io.Serial;
import java.io.Serializable;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * An immutable 2-element {@link Entry} record holding components in declaration order.
 *
 * <p>{@code null} values are permitted for any component. As a record, this type
 * is shallowly immutable (component references cannot be reassigned, though the
 * referenced objects may themselves be mutable) and is thread-safe when all
 * component values are immutable or effectively immutable. Value-based
 * {@code equals}, {@code hashCode}, and {@code toString} are derived from both
 * components.
 *
 * <p>{@link #arity()} always returns {@code 2}, and {@link #toList()} returns an
 * unmodifiable {@link List} containing {@code [x1, x2]} with {@code null} values
 * preserved. Instances are {@link Serializable} when all component values are
 * serializable.
 *
 * <pre>{@code
 * BinEntry<String, Integer> entry = new BinEntry<>("port", 8080);
 * String name = entry.x1();        // "port"
 * int port = entry.x2();           // 8080
 * List<?> values = entry.toList(); // ["port", 8080]
 * }</pre>
 *
 * @param x1   the first component
 * @param x2   the second component
 * @param <X1> the type of the first component
 * @param <X2> the type of the second component
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Entry
 * @see TriEntry
 * @since 1.0.0
 */
public record BinEntry<X1, X2>(X1 x1, X2 x2) implements Entry, Serializable {

    @Serial
    private static final long serialVersionUID = 164674L;

    @Override
    public int arity() {
        return 2;
    }

    @Override
    public List<?> toList() {
        return Collections.unmodifiableList(Arrays.asList(x1, x2));
    }
}
