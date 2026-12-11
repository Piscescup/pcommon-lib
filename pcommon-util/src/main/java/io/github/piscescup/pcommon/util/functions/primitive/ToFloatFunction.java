package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

import java.util.function.Function;

/**
 * Represents a function that produces a float-valued result.
 * This is the {@code float}-producing primitive specialization for {@link Function}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #applyAsFloat(Object)}.
 *
 * @param <T> the type of the input to the function
 *
 * @see Function
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ToFloatFunction<T> {

    /**
     * Applies this function to the given argument.
     *
     * @param value the function argument
     * @return the function result
     */
    float applyAsFloat(T value);

    /**
     * Applies this function to the given argument and returns the result as a {@link Float} object.
     *
     * @param value the function argument
     * @return the function result as a {@link Float} object
     * @throws NullPointerException if {@code value} is {@code null}
     */
    default Float boxedApply(T value) {
        NullValidation.requireNonNull(value);
        return applyAsFloat(value);
    }
}
