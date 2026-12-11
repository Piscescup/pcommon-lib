package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.util.functions.BinFunction;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a function that accepts two arguments and produces a {@code double}-valued result.
 *
 * <p>This is the {@code double}-producing primitive specialization for {@link BinFunction}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #applyAsDouble(Object, Object)}.
 *
 * @param <X1> the type of the first argument
 * @param <X2> the type of the second argument
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ToDoubleBinFunction<X1, X2> {

    /**
     * Applies this function to the given arguments.
     *
     * @param x1 the first argument
     * @param x2 the second argument
     * @return the function result
     */
    double applyAsDouble(X1 x1, X2 x2);

    /**
     * Applies this function to the given arguments and returns the result as a {@link Double} object.
     *
     * @param x1 the first argument
     * @param x2 the second argument
     * @return the function result as a {@link Double} object
     * @throws NullPointerException if {@code x1} or {@code x2} is {@code null}
     */
    default Double boxedApply(X1 x1, X2 x2) {
        NullValidation.requireNonNull(x1);
        NullValidation.requireNonNull(x2);
        return applyAsDouble(x1, x2);
    }
}