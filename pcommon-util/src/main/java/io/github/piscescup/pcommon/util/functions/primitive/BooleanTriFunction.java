package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.util.functions.TriFunction;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a function that accepts three boolean-valued arguments and produces a
 * result. This is the {@code boolean}-consuming primitive specialization for
 * {@link TriFunction}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(boolean, boolean, boolean)}.
 *
 * @param <R> the type of the result of the function
 *
 * @see TriFunction
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface BooleanTriFunction<R> {

    /**
     * Applies this function to the given arguments.
     *
     * @param value1 the first function argument
     * @param value2 the second function argument
     * @param value3 the third function argument
     * @return the function result
     */
    R apply(boolean value1, boolean value2, boolean value3);

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the operator to apply to the first argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default BooleanTriFunction<R> composeX1(BooleanUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> apply(before.applyAsBoolean(x1), x2, x3);
    }

    /**
     * Transforms the second argument before invoking this function.
     *
     * @param before the operator to apply to the second argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default BooleanTriFunction<R> composeX2(BooleanUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> apply(x1, before.applyAsBoolean(x2), x3);
    }

    /**
     * Transforms the third argument before invoking this function.
     *
     * @param before the operator to apply to the third argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default BooleanTriFunction<R> composeX3(BooleanUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> apply(x1, x2, before.applyAsBoolean(x3));
    }
}
