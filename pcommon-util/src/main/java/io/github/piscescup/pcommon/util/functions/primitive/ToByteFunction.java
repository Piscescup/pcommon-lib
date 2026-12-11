package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a function that accepts one argument and produces a {@code byte}-valued result.
 *
 * <p>This is the {@code byte}-producing primitive specialization for {@link java.util.function.Function}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #applyAsByte(Object)}.
 *
 * @param <X> the type of the argument
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ToByteFunction<X> {

    /**
     * Applies this function to the given argument.
     *
     * @param x the argument
     * @return the function result
     */
    byte applyAsByte(X x);

    /**
     * Applies this function to the given argument and returns the result as a {@link Byte} object.
     *
     * @param x the argument
     * @return the function result as a {@link Byte} object
     * @throws NullPointerException if {@code x} is {@code null}
     */
    default Byte boxedApply(X x) {
        NullValidation.requireNonNull(x);
        return applyAsByte(x);
    }
}