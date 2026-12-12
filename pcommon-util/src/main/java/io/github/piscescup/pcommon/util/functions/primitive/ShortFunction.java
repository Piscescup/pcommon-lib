package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

import java.util.function.Function;

/**
 * Represents a function that accepts a short-valued argument and produces a
 * result. This is the {@code short}-consuming primitive specialization for
 * {@link Function}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(short)}.
 *
 * @param <R> the type of the result of the function
 *
 * @see Function
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ShortFunction<R> {

    /**
     * Applies this function to the given argument.
     *
     * @param value the function argument
     * @return the function result
     */
    R apply(short value);

    /**
     * Transforms the input before invoking this function.
     *
     * @param before the operator to apply to the input
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ShortFunction<R> compose(ShortUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return value -> apply(before.applyAsShort(value));
    }
}
