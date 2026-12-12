package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.util.functions.QuinFunction;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a function that accepts five byte-valued arguments and produces a
 * result. This is the {@code byte}-consuming primitive specialization for
 * {@link QuinFunction}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(byte, byte, byte, byte, byte)}.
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
public interface ByteQuinFunction<R> {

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
    R apply(byte value1, byte value2, byte value3, byte value4, byte value5);

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the operator to apply to the first argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteQuinFunction<R> composeX1(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(before.applyAsByte(x1), x2, x3, x4, x5);
    }

    /**
     * Transforms the second argument before invoking this function.
     *
     * @param before the operator to apply to the second argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteQuinFunction<R> composeX2(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(x1, before.applyAsByte(x2), x3, x4, x5);
    }

    /**
     * Transforms the third argument before invoking this function.
     *
     * @param before the operator to apply to the third argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteQuinFunction<R> composeX3(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(x1, x2, before.applyAsByte(x3), x4, x5);
    }

    /**
     * Transforms the fourth argument before invoking this function.
     *
     * @param before the operator to apply to the fourth argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteQuinFunction<R> composeX4(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(x1, x2, x3, before.applyAsByte(x4), x5);
    }

    /**
     * Transforms the fifth argument before invoking this function.
     *
     * @param before the operator to apply to the fifth argument
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteQuinFunction<R> composeX5(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(x1, x2, x3, x4, before.applyAsByte(x5));
    }
}