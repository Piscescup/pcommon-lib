package io.github.piscescup.pcommon.util.entries;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * Represents a 2 element entry.
 *
 * @param x1 the first argument
 * @param x2 the second argument
 *
 * @param <X1> the type of the first argument to the predicate
 * @param <X2> the type of the second argument to the predicate
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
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
        return List.of(x1, x2);
    }
}
