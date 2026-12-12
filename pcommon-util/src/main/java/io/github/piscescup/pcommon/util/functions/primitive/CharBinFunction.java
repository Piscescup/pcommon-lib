package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.util.functions.BinFunction;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a function that accepts two char-valued arguments and produces a
 * result. This is the {@code char}-consuming primitive specialization for
 * {@link BinFunction}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(char, char)}.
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
public interface CharBinFunction<R> {

    /**
     * Applies this function to the given arguments.
     *
     * @param value1 the first function argument
     * @param value2 the second function argument
     * @return the function result
     */
    R apply(char value1, char value2);

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the operator to apply to the first argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default CharBinFunction<R> composeX1(CharUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> apply(before.applyAsChar(x1), x2);
    }

    /**
     * Transforms the second argument before invoking this function.
     *
     * @param before the operator to apply to the second argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default CharBinFunction<R> composeX2(CharUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> apply(x1, before.applyAsChar(x2));
    }
}
