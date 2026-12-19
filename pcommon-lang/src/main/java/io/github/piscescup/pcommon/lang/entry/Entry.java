package io.github.piscescup.pcommon.lang.entry;

import java.io.Serializable;
import java.util.List;

/**
 * A fixed-arity, ordered container holding heterogeneous elements.
 *
 * <p>An {@code Entry} exposes its element count via {@link #arity()} and a
 * positional snapshot via {@link #toList()}. Returned lists are unmodifiable,
 * follow declaration order, and preserve {@code null} components.
 *
 * <pre>{@code
 * Entry entry = new BinEntry<>("id", 42);
 * int size = entry.arity();        // 2
 * List<?> values = entry.toList(); // ["id", 42]
 * }</pre>
 *
 * <p>Immutability, {@code null} tolerance, thread safety, and serializability of
 * contained elements depend on the concrete implementation. Because this
 * interface extends {@link Serializable}, implementations should ensure their
 * state is serializable when serialization is required.
 *
 * @apiNote The standard record implementations in this package are
 * {@link BinEntry}, {@link TriEntry}, {@link QuadEntry}, and {@link QuinEntry}
 * for arities 2 through 5.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public interface Entry extends Serializable {

    /**
     * Returns the number of elements of this entry.
     *
     * @return the number of elements.
     */
    int arity();

    /**
     * Lists the components in declaration order, preserving null components.
     *
     * @return an unmodifiable list of the components
     */
    List<?> toList();
}
