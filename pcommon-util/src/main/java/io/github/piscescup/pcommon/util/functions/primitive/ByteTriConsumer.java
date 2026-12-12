package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents an operation that accepts three {@code byte}-valued arguments and returns no result.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(byte, byte, byte)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ByteTriConsumer {

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     */
    void accept(byte x1, byte x2, byte x3);

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the operator to apply to the first argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteTriConsumer composeX1(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(before.applyAsByte(x1), x2, x3);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the operator to apply to the second argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteTriConsumer composeX2(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(x1, before.applyAsByte(x2), x3);
    }

    /**
     * Transforms the third argument before invoking this consumer.
     *
     * @param before the operator to apply to the third argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteTriConsumer composeX3(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(x1, x2, before.applyAsByte(x3));
    }

    /**
     * Returns a composed {@code ByteTriConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code ByteTriConsumer}
     * @throws NullPointerException if {@code after} is {@code null}
     */
    default ByteTriConsumer andThen(ByteTriConsumer after) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3) -> {
            accept(x1, x2, x3);
            after.accept(x1, x2, x3);
        };
    }

}