package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.util.functions.BinFunction;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a function that accepts two char-valued arguments and produces a
 * result. This is the {@code char}-consuming primitive specialization for
 * {@link BinFunction}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #applyAsLong}.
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
public interface LongBinFunction<R> {

    /**
     * Applies this function to the given arguments.
     *
     * @param x1 the first argument
     * @param x2 the second argument
     * @return the result of the function
     */
    R applyAsLong(long x1, long x2);

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the operator to apply to the first argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default LongBinFunction<R> composeX1(LongUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> applyAsLong(before.applyAsLong(x1), x2);
    }

    /**
     * Transforms the second argument before invoking this function.
     *
     * @param before the operator to apply to the second argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default LongBinFunction<R> composeX2(LongUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> applyAsLong(x1, before.applyAsLong(x2));
    }
}
