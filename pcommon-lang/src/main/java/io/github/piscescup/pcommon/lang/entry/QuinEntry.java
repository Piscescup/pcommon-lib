package io.github.piscescup.pcommon.lang.entry;

import java.io.Serial;
import java.io.Serializable;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Represents a 5-element entry.
 *
 * @param x1 the first component
 * @param x2 the second component
 * @param x3 the third component
 * @param x4 the fourth component
 * @param x5 the fifth component
 *
 * @param <X1> the type of the first component
 * @param <X2> the type of the second component
 * @param <X3> the type of the third component
 * @param <X4> the type of the fourth component
 * @param <X5> the type of the fifth component
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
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
