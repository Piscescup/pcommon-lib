package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents an operation that accepts two {@code byte}-valued arguments and returns no result.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(byte, byte)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ByteBinConsumer {

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     */
    void accept(byte x1, byte x2);

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the operator to apply to the first argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteBinConsumer composeX1(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> accept(before.applyAsByte(x1), x2);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the operator to apply to the second argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteBinConsumer composeX2(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> accept(x1, before.applyAsByte(x2));
    }

    /**
     * Returns a composed {@code ByteBinConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code ByteBinConsumer}
     * @throws NullPointerException if {@code after} is null
     */
    default ByteBinConsumer andThen(ByteBinConsumer after) {
        NullValidation.requireNonNull(after);
        return (x1, x2) -> {
            accept(x1, x2);
            after.accept(x1, x2);
        };
    }

}