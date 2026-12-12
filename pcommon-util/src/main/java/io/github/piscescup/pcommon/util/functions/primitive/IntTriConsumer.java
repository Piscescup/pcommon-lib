package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents an operation that accepts three {@code int}-valued arguments and returns no result.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(int, int, int)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface IntTriConsumer {

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     */
    void accept(int x1, int x2, int x3);

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the operator to apply to the first argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default IntTriConsumer composeX1(IntUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(before.applyAsInt(x1), x2, x3);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the operator to apply to the second argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default IntTriConsumer composeX2(IntUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(x1, before.applyAsInt(x2), x3);
    }

    /**
     * Transforms the third argument before invoking this consumer.
     *
     * @param before the operator to apply to the third argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default IntTriConsumer composeX3(IntUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(x1, x2, before.applyAsInt(x3));
    }

    /**
     * Returns a composed {@code IntTriConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code IntTriConsumer}
     * @throws NullPointerException if {@code after} is null
     */
    default IntTriConsumer andThen(IntTriConsumer after) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3) -> {
            accept(x1, x2, x3);
            after.accept(x1, x2, x3);
        };
    }

}