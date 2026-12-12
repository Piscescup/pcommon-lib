package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents an operation that accepts five {@code char}-valued arguments and returns no result.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(char, char, char, char, char)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface CharQuinConsumer {

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @param x4 the fourth input argument
     * @param x5 the fifth input argument
     */
    void accept(char x1, char x2, char x3, char x4, char x5);

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the operator to apply to the first argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default CharQuinConsumer composeX1(CharUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> accept(before.applyAsChar(x1), x2, x3, x4, x5);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the operator to apply to the second argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default CharQuinConsumer composeX2(CharUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> accept(x1, before.applyAsChar(x2), x3, x4, x5);
    }

    /**
     * Transforms the third argument before invoking this consumer.
     *
     * @param before the operator to apply to the third argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default CharQuinConsumer composeX3(CharUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> accept(x1, x2, before.applyAsChar(x3), x4, x5);
    }

    /**
     * Transforms the fourth argument before invoking this consumer.
     *
     * @param before the operator to apply to the fourth argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default CharQuinConsumer composeX4(CharUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> accept(x1, x2, x3, before.applyAsChar(x4), x5);
    }

    /**
     * Transforms the fifth argument before invoking this consumer.
     *
     * @param before the operator to apply to the fifth argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default CharQuinConsumer composeX5(CharUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> accept(x1, x2, x3, x4, before.applyAsChar(x5));
    }

    /**
     * Returns a composed {@code CharQuinConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code CharQuinConsumer}
     * @throws NullPointerException if {@code after} is null
     */
    default CharQuinConsumer andThen(CharQuinConsumer after) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3, x4, x5) -> {
            accept(x1, x2, x3, x4, x5);
            after.accept(x1, x2, x3, x4, x5);
        };
    }

}