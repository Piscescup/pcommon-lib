package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents an operation that accepts four {@code float}-valued arguments and returns no result.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(float, float, float, float)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FloatQuadConsumer {

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @param x4 the fourth input argument
     */
    void accept(float x1, float x2, float x3, float x4);

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the operator to apply to the first argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatQuadConsumer composeX1(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> accept(before.applyAsFloat(x1), x2, x3, x4);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the operator to apply to the second argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatQuadConsumer composeX2(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> accept(x1, before.applyAsFloat(x2), x3, x4);
    }

    /**
     * Transforms the third argument before invoking this consumer.
     *
     * @param before the operator to apply to the third argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatQuadConsumer composeX3(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> accept(x1, x2, before.applyAsFloat(x3), x4);
    }

    /**
     * Transforms the fourth argument before invoking this consumer.
     *
     * @param before the operator to apply to the fourth argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatQuadConsumer composeX4(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> accept(x1, x2, x3, before.applyAsFloat(x4));
    }

    /**
     * Returns a composed {@code FloatQuadConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code FloatQuadConsumer}
     * @throws NullPointerException if {@code after} is null
     */
    default FloatQuadConsumer andThen(FloatQuadConsumer after) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3, x4) -> {
            accept(x1, x2, x3, x4);
            after.accept(x1, x2, x3, x4);
        };
    }

}
