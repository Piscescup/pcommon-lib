package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents an operation that accepts two {@code float}-valued arguments and returns no result.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(float, float)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FloatBinConsumer {

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     */
    void accept(float x1, float x2);

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the operator to apply to the first argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatBinConsumer composeX1(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> accept(before.applyAsFloat(x1), x2);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the operator to apply to the second argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatBinConsumer composeX2(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> accept(x1, before.applyAsFloat(x2));
    }

    /**
     * Returns a composed {@code FloatBinConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code FloatBinConsumer}
     * @throws NullPointerException if {@code after} is null
     */
    default FloatBinConsumer andThen(FloatBinConsumer after) {
        NullValidation.requireNonNull(after);
        return (x1, x2) -> {
            accept(x1, x2);
            after.accept(x1, x2);
        };
    }

}