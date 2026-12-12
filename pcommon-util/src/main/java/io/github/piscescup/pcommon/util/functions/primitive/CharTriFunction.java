package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.util.functions.TriFunction;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a function that accepts three char-valued arguments and produces a
 * result. This is the {@code char}-consuming primitive specialization for
 * {@link TriFunction}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(char, char, char)}.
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
public interface CharTriFunction<R> {

    /**
     * Applies this function to the given arguments.
     *
     * @param value1 the first function argument
     * @param value2 the second function argument
     * @param value3 the third function argument
     * @return the function result
     */
    R apply(char value1, char value2, char value3);

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the operator to apply to the first argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default CharTriFunction<R> composeX1(CharUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> apply(before.applyAsChar(x1), x2, x3);
    }

    /**
     * Transforms the second argument before invoking this function.
     *
     * @param before the operator to apply to the second argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default CharTriFunction<R> composeX2(CharUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> apply(x1, before.applyAsChar(x2), x3);
    }

    /**
     * Transforms the third argument before invoking this function.
     *
     * @param before the operator to apply to the third argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default CharTriFunction<R> composeX3(CharUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> apply(x1, x2, before.applyAsChar(x3));
    }
}
