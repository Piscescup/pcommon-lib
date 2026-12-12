package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.util.functions.QuadFunction;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a function that accepts four double-valued arguments and produces a
 * result. This is the {@code double}-consuming primitive specialization for
 * {@link QuadFunction}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(double, double, double, double)}.
 *
 * @param <R> the type of the result of the function
 *
 * @see QuadFunction
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface DoubleQuadFunction<R> {

    /**
     * Applies this function to the given arguments.
     *
     * @param value1 the first function argument
     * @param value2 the second function argument
     * @param value3 the third function argument
     * @param value4 the fourth function argument
     * @return the function result
     */
    R apply(double value1, double value2, double value3, double value4);

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the operator to apply to the first argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default DoubleQuadFunction<R> composeX1(DoubleUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> apply(before.applyAsDouble(x1), x2, x3, x4);
    }

    /**
     * Transforms the second argument before invoking this function.
     *
     * @param before the operator to apply to the second argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default DoubleQuadFunction<R> composeX2(DoubleUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> apply(x1, before.applyAsDouble(x2), x3, x4);
    }

    /**
     * Transforms the third argument before invoking this function.
     *
     * @param before the operator to apply to the third argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default DoubleQuadFunction<R> composeX3(DoubleUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> apply(x1, x2, before.applyAsDouble(x3), x4);
    }

    /**
     * Transforms the fourth argument before invoking this function.
     *
     * @param before the operator to apply to the fourth argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default DoubleQuadFunction<R> composeX4(DoubleUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> apply(x1, x2, x3, before.applyAsDouble(x4));
    }
}
