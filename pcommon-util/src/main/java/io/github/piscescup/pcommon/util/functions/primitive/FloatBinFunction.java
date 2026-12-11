package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.util.functions.BinFunction;

/**
 * Represents a function that accepts two float-valued arguments and produces a
 * result. This is the {@code float}-consuming primitive specialization for
 * {@link BinFunction}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(float, float)}.
 *
 * @param <R> the type of the result of the function
 *
 * @see BinFunction
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FloatBinFunction<R> {

    /**
     * Applies this function to the given arguments.
     *
     * @param value1 the first function argument
     * @param value2 the second function argument
     * @return the function result
     */
    R apply(float value1, float value2);
}
