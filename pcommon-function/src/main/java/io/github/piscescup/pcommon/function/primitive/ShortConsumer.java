package io.github.piscescup.pcommon.function.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

import java.util.function.Consumer;

/**
 * Represents an operation that accepts a single {@code short}-valued argument and returns no result.
 * This is the {@code short}-consuming primitive specialization of {@link Consumer}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(short)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ShortConsumer {

    /**
     * Performs the operation on the given {@code short}-valued argument.
     *
     * @param value the input argument
     */
    void accept(short value);

    /**
     * Transforms the input before invoking this consumer.
     *
     * @param before the operator to apply to the input
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ShortConsumer compose(ShortUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return value -> accept(before.applyAsShort(value));
    }

    /**
     * Returns a composed {@code ShortConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code ShortConsumer}
     * @throws NullPointerException if {@code after} is null
     */
    default ShortConsumer andThen(ShortConsumer after) {
        NullValidation.requireNonNull(after);
        return (short t) -> {
            accept(t);
            after.accept(t);
        };
    }
}
