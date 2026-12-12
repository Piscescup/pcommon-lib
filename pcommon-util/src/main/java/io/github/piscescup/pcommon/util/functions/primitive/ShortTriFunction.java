package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.util.functions.TriFunction;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a function that accepts three short-valued arguments and produces a
 * result. This is the {@code short}-consuming primitive specialization for
 * {@link TriFunction}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(short, short, short)}.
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
public interface ShortTriFunction<R> {

    /**
     * Applies this function to the given arguments.
     *
     * @param value1 the first function argument
     * @param value2 the second function argument
     * @param value3 the third function argument
     * @return the function result
     */
    R apply(short value1, short value2, short value3);

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the operator to apply to the first argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ShortTriFunction<R> composeX1(ShortUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> apply(before.applyAsShort(x1), x2, x3);
    }

    /**
     * Transforms the second argument before invoking this function.
     *
     * @param before the operator to apply to the second argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ShortTriFunction<R> composeX2(ShortUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> apply(x1, before.applyAsShort(x2), x3);
    }

    /**
     * Transforms the third argument before invoking this function.
     *
     * @param before the operator to apply to the third argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ShortTriFunction<R> composeX3(ShortUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> apply(x1, x2, before.applyAsShort(x3));
    }
}
