package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.util.functions.TriFunction;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a function that accepts three arguments and produces a {@code char}-valued result.
 *
 * <p>This is the {@code char}-producing primitive specialization for {@link TriFunction}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #applyAsChar(Object, Object, Object)}.
 *
 * @param <X1> the type of the first argument
 * @param <X2> the type of the second argument
 * @param <X3> the type of the third argument
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ToCharTriFunction<X1, X2, X3> {

    /**
     * Applies this function to the given arguments.
     *
     * @param x1 the first argument
     * @param x2 the second argument
     * @param x3 the third argument
     * @return the function result
     */
    char applyAsChar(X1 x1, X2 x2, X3 x3);

    /**
     * Applies this function to the given arguments and returns the result as a {@link Character} object.
     *
     * @param x1 the first argument
     * @param x2 the second argument
     * @param x3 the third argument
     * @return the function result as a {@link Character} object
     * @throws NullPointerException if {@code x1}, {@code x2} or {@code x3} is {@code null}
     */
    default Character boxedApply(X1 x1, X2 x2, X3 x3) {
        NullValidation.requireNonNull(x1);
        NullValidation.requireNonNull(x2);
        NullValidation.requireNonNull(x3);
        return applyAsChar(x1, x2, x3);
    }
}