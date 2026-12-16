package io.github.piscescup.pcommon.lang.entry;

import java.io.Serial;
import java.io.Serializable;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Represents a 2-element entry.
 *
 * @param x1 the first component
 * @param x2 the second component
 *
 * @param <X1> the type of the first component
 * @param <X2> the type of the second component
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
        return Collections.unmodifiableList(Arrays.asList(x1, x2));
    }
}
