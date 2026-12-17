package io.github.piscescup.pcommon.function.primitive;

import io.github.piscescup.pcommon.function.BinFunction;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a function that accepts two arguments and produces a {@code short}-valued result.
 *
 * <p>This is the {@code short}-producing primitive specialization for {@link BinFunction}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #applyAsShort(Object, Object)}.
 *
 * @param <X1> the type of the first argument
 * @param <X2> the type of the second argument
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ToShortBinFunction<X1, X2> {

    /**
     * Applies this function to the given arguments.
     *
     * @param x1 the first argument
     * @param x2 the second argument
     * @return the primitive result
     */
    short applyAsShort(X1 x1, X2 x2);

    /**
     * Checks both arguments before calling {@link #applyAsShort(Object, Object)}.
     *
     * @param x1 the first argument
     * @param x2 the second argument
     * @return the result boxed as a {@link Short}
     * @throws NullPointerException if either argument is {@code null}
     */
    default Short boxedApply(X1 x1, X2 x2) {
        NullValidation.requireNonNull(x1);
        NullValidation.requireNonNull(x2);
        return applyAsShort(x1, x2);
    }
}
