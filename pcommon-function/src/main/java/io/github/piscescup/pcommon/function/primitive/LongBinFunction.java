package io.github.piscescup.pcommon.function.primitive;

import io.github.piscescup.pcommon.function.BinFunction;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a function that accepts two long-valued arguments and produces a
 * result. This is the {@code long}-consuming primitive specialization for
 * {@link BinFunction}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(long, long)}.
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
    R apply(long x1, long x2);

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the operator to apply to the first argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default LongBinFunction<R> composeX1(LongUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> apply(before.applyAsLong(x1), x2);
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
        return (x1, x2) -> apply(x1, before.applyAsLong(x2));
    }
}
