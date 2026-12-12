package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.util.functions.QuadFunction;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a function that accepts four float-valued arguments and produces a
 * result. This is the {@code float}-consuming primitive specialization for
 * {@link QuadFunction}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(float, float, float, float)}.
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
public interface FloatQuadFunction<R> {

    /**
     * Applies this function to the given arguments.
     *
     * @param value1 the first function argument
     * @param value2 the second function argument
     * @param value3 the third function argument
     * @param value4 the fourth function argument
     * @return the function result
     */
    R apply(float value1, float value2, float value3, float value4);

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the operator to apply to the first argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatQuadFunction<R> composeX1(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> apply(before.applyAsFloat(x1), x2, x3, x4);
    }

    /**
     * Transforms the second argument before invoking this function.
     *
     * @param before the operator to apply to the second argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatQuadFunction<R> composeX2(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> apply(x1, before.applyAsFloat(x2), x3, x4);
    }

    /**
     * Transforms the third argument before invoking this function.
     *
     * @param before the operator to apply to the third argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatQuadFunction<R> composeX3(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> apply(x1, x2, before.applyAsFloat(x3), x4);
    }

    /**
     * Transforms the fourth argument before invoking this function.
     *
     * @param before the operator to apply to the fourth argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatQuadFunction<R> composeX4(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> apply(x1, x2, x3, before.applyAsFloat(x4));
    }
}
