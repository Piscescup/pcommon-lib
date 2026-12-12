package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents an operation that accepts four {@code long}-valued arguments and returns no result.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(long, long, long, long)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface LongQuadConsumer {

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @param x4 the fourth input argument
     */
    void accept(long x1, long x2, long x3, long x4);

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the operator to apply to the first argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default LongQuadConsumer composeX1(LongUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> accept(before.applyAsLong(x1), x2, x3, x4);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the operator to apply to the second argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default LongQuadConsumer composeX2(LongUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> accept(x1, before.applyAsLong(x2), x3, x4);
    }

    /**
     * Transforms the third argument before invoking this consumer.
     *
     * @param before the operator to apply to the third argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default LongQuadConsumer composeX3(LongUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> accept(x1, x2, before.applyAsLong(x3), x4);
    }

    /**
     * Transforms the fourth argument before invoking this consumer.
     *
     * @param before the operator to apply to the fourth argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default LongQuadConsumer composeX4(LongUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> accept(x1, x2, x3, before.applyAsLong(x4));
    }

    /**
     * Returns a composed {@code LongQuadConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code LongQuadConsumer}
     * @throws NullPointerException if {@code after} is null
     */
    default LongQuadConsumer andThen(LongQuadConsumer after) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3, x4) -> {
            accept(x1, x2, x3, x4);
            after.accept(x1, x2, x3, x4);
        };
    }

}
