package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents an operation that accepts five {@code float}-valued arguments and returns no result.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(float, float, float, float, float)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FloatQuinConsumer {

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @param x4 the fourth input argument
     * @param x5 the fifth input argument
     */
    void accept(float x1, float x2, float x3, float x4, float x5);

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the operator to apply to the first argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatQuinConsumer composeX1(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> accept(before.applyAsFloat(x1), x2, x3, x4, x5);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the operator to apply to the second argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatQuinConsumer composeX2(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> accept(x1, before.applyAsFloat(x2), x3, x4, x5);
    }

    /**
     * Transforms the third argument before invoking this consumer.
     *
     * @param before the operator to apply to the third argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatQuinConsumer composeX3(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> accept(x1, x2, before.applyAsFloat(x3), x4, x5);
    }

    /**
     * Transforms the fourth argument before invoking this consumer.
     *
     * @param before the operator to apply to the fourth argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatQuinConsumer composeX4(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> accept(x1, x2, x3, before.applyAsFloat(x4), x5);
    }

    /**
     * Transforms the fifth argument before invoking this consumer.
     *
     * @param before the operator to apply to the fifth argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatQuinConsumer composeX5(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> accept(x1, x2, x3, x4, before.applyAsFloat(x5));
    }

    /**
     * Returns a composed {@code FloatQuinConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code FloatQuinConsumer}
     * @throws NullPointerException if {@code after} is null
     */
    default FloatQuinConsumer andThen(FloatQuinConsumer after) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3, x4, x5) -> {
            accept(x1, x2, x3, x4, x5);
            after.accept(x1, x2, x3, x4, x5);
        };
    }

}