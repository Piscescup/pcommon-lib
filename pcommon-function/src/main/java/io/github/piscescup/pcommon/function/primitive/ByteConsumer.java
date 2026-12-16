package io.github.piscescup.pcommon.function.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

import java.util.function.Consumer;

/**
 * Represents an operation that accepts a single {@code byte}-valued argument and returns no result.
 * This is the {@code byte}-consuming primitive specialization of {@link Consumer}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose functional method is {@link #accept(byte)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ByteConsumer {

    /**
     * Performs the operation on the given {@code byte}-valued argument.
     *
     * @param value the input argument
     */
    void accept(byte value);

    /**
     * Transforms the input before invoking this consumer.
     *
     * @param before the operator to apply to the input
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteConsumer compose(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return value -> accept(before.applyAsByte(value));
    }

    /**
     * Returns a composed {@code ByteConsumer} that performs, in sequence, this
     * operation followed by the {@code after} operation. If performing either
     * operation throws an exception, it is relayed to the caller of the
     * composed operation.  If performing this operation throws an exception,
     * the {@code after} operation will not be performed.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code ByteConsumer} that performs in sequence this
     * operation followed by the {@code after} operation
     * @throws NullPointerException if {@code after} is null
     */
    default ByteConsumer andThen(ByteConsumer after) {
        NullValidation.requireNonNull(after);
        return (byte t) -> {
            accept(t);
            after.accept(t);
        };
    }

}
