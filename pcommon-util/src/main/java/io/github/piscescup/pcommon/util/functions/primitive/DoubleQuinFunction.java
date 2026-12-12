package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.util.functions.QuinFunction;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a function that accepts five double-valued arguments and produces a
 * result. This is the {@code double}-consuming primitive specialization for
 * {@link QuinFunction}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(double, double, double, double, double)}.
 *
 * @param <R> the type of the result of the function
 *
 * @see QuinFunction
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface DoubleQuinFunction<R> {

    /**
     * Applies this function to the given arguments.
     *
     * @param value1 the first function argument
     * @param value2 the second function argument
     * @param value3 the third function argument
     * @param value4 the fourth function argument
     * @param value5 the fifth function argument
     * @return the function result
     */
    R apply(double value1, double value2, double value3, double value4, double value5);

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the operator to apply to the first argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default DoubleQuinFunction<R> composeX1(DoubleUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(before.applyAsDouble(x1), x2, x3, x4, x5);
    }

    /**
     * Transforms the second argument before invoking this function.
     *
     * @param before the operator to apply to the second argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default DoubleQuinFunction<R> composeX2(DoubleUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(x1, before.applyAsDouble(x2), x3, x4, x5);
    }

    /**
     * Transforms the third argument before invoking this function.
     *
     * @param before the operator to apply to the third argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default DoubleQuinFunction<R> composeX3(DoubleUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(x1, x2, before.applyAsDouble(x3), x4, x5);
    }

    /**
     * Transforms the fourth argument before invoking this function.
     *
     * @param before the operator to apply to the fourth argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default DoubleQuinFunction<R> composeX4(DoubleUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(x1, x2, x3, before.applyAsDouble(x4), x5);
    }

    /**
     * Transforms the fifth argument before invoking this function.
     *
     * @param before the operator to apply to the fifth argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default DoubleQuinFunction<R> composeX5(DoubleUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(x1, x2, x3, x4, before.applyAsDouble(x5));
    }
}
