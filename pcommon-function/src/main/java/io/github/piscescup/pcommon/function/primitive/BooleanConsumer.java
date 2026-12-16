package io.github.piscescup.pcommon.function.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents an operation that accepts a single {@code boolean}-valued argument and returns no result.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(boolean)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface BooleanConsumer {

    /**
     * Performs the operation on the given {@code boolean}-valued argument.
     *
     * @param value the input argument
     */
    void accept(boolean value);

    /**
     * Transforms the input before invoking this consumer.
     *
     * @param before the operator to apply to the input
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default BooleanConsumer compose(BooleanUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return value -> accept(before.applyAsBoolean(value));
    }

    /**
     * Returns a composed {@code BooleanConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code BooleanConsumer}
     * @throws NullPointerException if {@code after} is null
     */
    default BooleanConsumer andThen(BooleanConsumer after) {
        NullValidation.requireNonNull(after);
        return (boolean t) -> {
            accept(t);
            after.accept(t);
        };
    }
}
