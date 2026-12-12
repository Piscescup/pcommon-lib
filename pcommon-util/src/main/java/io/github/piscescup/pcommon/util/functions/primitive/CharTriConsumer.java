package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents an operation that accepts three {@code char}-valued arguments and returns no result.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(char, char, char)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface CharTriConsumer {

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     */
    void accept(char x1, char x2, char x3);

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the operator to apply to the first argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default CharTriConsumer composeX1(CharUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(before.applyAsChar(x1), x2, x3);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the operator to apply to the second argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default CharTriConsumer composeX2(CharUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(x1, before.applyAsChar(x2), x3);
    }

    /**
     * Transforms the third argument before invoking this consumer.
     *
     * @param before the operator to apply to the third argument
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default CharTriConsumer composeX3(CharUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(x1, x2, before.applyAsChar(x3));
    }

    /**
     * Returns a composed {@code CharTriConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code CharTriConsumer}
     * @throws NullPointerException if {@code after} is null
     */
    default CharTriConsumer andThen(CharTriConsumer after) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3) -> {
            accept(x1, x2, x3);
            after.accept(x1, x2, x3);
        };
    }

}
