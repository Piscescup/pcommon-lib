package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents an operation that accepts three {@code short}-valued arguments and returns no result.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(short, short, short)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ShortTriConsumer {

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     */
    void accept(short x1, short x2, short x3);

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the operator to apply to the first argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ShortTriConsumer composeX1(ShortUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(before.applyAsShort(x1), x2, x3);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the operator to apply to the second argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ShortTriConsumer composeX2(ShortUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(x1, before.applyAsShort(x2), x3);
    }

    /**
     * Transforms the third argument before invoking this consumer.
     *
     * @param before the operator to apply to the third argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ShortTriConsumer composeX3(ShortUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(x1, x2, before.applyAsShort(x3));
    }

    /**
     * Returns a composed {@code ShortTriConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code ShortTriConsumer}
     * @throws NullPointerException if {@code after} is null
     */
    default ShortTriConsumer andThen(ShortTriConsumer after) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3) -> {
            accept(x1, x2, x3);
            after.accept(x1, x2, x3);
        };
    }

}