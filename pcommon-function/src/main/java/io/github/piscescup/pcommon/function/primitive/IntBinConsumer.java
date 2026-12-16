package io.github.piscescup.pcommon.function.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents an operation that accepts two {@code int}-valued arguments and returns no result.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(int, int)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface IntBinConsumer {

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     */
    void accept(int x1, int x2);

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the operator to apply to the first argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default IntBinConsumer composeX1(IntUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> accept(before.applyAsInt(x1), x2);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the operator to apply to the second argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default IntBinConsumer composeX2(IntUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> accept(x1, before.applyAsInt(x2));
    }

    /**
     * Returns a composed {@code IntBinConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation. If the first
     * operation fails, the second is skipped.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code IntBinConsumer}
     * @throws NullPointerException if {@code after} is null
     */
    default IntBinConsumer andThen(IntBinConsumer after) {
        NullValidation.requireNonNull(after);
        return (x1, x2) -> {
            accept(x1, x2);
            after.accept(x1, x2);
        };
    }
}
