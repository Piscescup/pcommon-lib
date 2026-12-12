package io.github.piscescup.pcommon.util.functions.failable;

import io.github.piscescup.pcommon.util.functions.BinConsumer;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

import java.util.function.Function;


/**
 * Represents an operation that accepts two input arguments and returns no result,
 * potentially throwing an exception.
 * <p>
 * This is a {@link FunctionalInterface} whose functional method is
 * {@link #acceptOrThrow(Object, Object)}.
 *
 * @param <X1> the type of the first argument to the operation
 * @param <X2> the type of the second argument to the operation
 * @param <E>  the type of exception that may be thrown by this operation
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableBinConsumer<X1, X2, E extends Throwable> {

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the transformation to apply to the first argument
     * @param <V> the new first argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableBinConsumer<V, X2, E> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> acceptOrThrow(before.apply(x1), x2);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the transformation to apply to the second argument
     * @param <V> the new second argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableBinConsumer<X1, V, E> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> acceptOrThrow(x1, before.apply(x2));
    }

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @throws E if an error occurs during operation execution
     */
    void acceptOrThrow(X1 x1, X2 x2) throws E;

    /**
     * Returns a composed {@code FailableBinConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     * <p>
     * If this operation throws an exception, the {@code after} operation is not
     * performed.
     * <p>
     * If either operation throws an exception, it is relayed to the caller of
     * the composed operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code FailableBinConsumer} that performs in sequence
     *         this operation followed by the {@code after} operation
     * @throws NullPointerException if {@code after} is {@code null}
     */
    default FailableBinConsumer<X1, X2, E> andThen(
        FailableBinConsumer<? super X1, ? super X2, E> after
    ) {
        NullValidation.requireNonNull(after);
        return (x1, x2) -> {
            this.acceptOrThrow(x1, x2);
            after.acceptOrThrow(x1, x2);
        };
    }

    /**
     * Returns a composed {@code FailableBinConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     * <p>
     * If this operation throws an exception, the {@code after} operation is not
     * performed.
     * <p>
     * If this operation throws an exception, it is relayed to the caller of
     * the composed operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code FailableBinConsumer} that performs in sequence
     *         this operation followed by the {@code after} operation
     * @throws NullPointerException if {@code after} is {@code null}
     */
    default FailableBinConsumer<X1, X2, E> andThen(
        BinConsumer<? super X1, ? super X2> after
    ) {
        NullValidation.requireNonNull(after);
        return (x1, x2) -> {
            this.acceptOrThrow(x1, x2);
            after.accept(x1, x2);
        };
    }

    /**
     * Returns a {@code FailableBinConsumer} that performs no operation.
     *
     * @param <X1> the type of the first argument
     * @param <X2> the type of the second argument
     * @param <E>  the type of exception that may be thrown by the operation
     * @return a consumer that performs no operation
     */
    static <X1, X2, E extends Throwable> FailableBinConsumer<X1, X2, E> empty() {
        return (x1, x2) -> {};
    }

    /**
     * Narrows a {@code FailableBinConsumer} with broader generic bounds to a more
     * specific type.
     * <p>
     * This method performs an unchecked cast and is intended for use in situations
     * where the type safety is guaranteed by the caller.
     *
     * @param failableBinConsumer the consumer to be narrowed
     * @param <X1> the type of the first argument
     * @param <X2> the type of the second argument
     * @param <E>  the type of exception that may be thrown by the operation
     * @return the given consumer, narrowed to the desired generic type
     * @throws NullPointerException if {@code failableBinConsumer} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, E extends Throwable> FailableBinConsumer<X1, X2, E> narrow(
        FailableBinConsumer<? super X1, ? super X2, ? super E> failableBinConsumer
    ) {
        NullValidation.requireNonNull(failableBinConsumer);
        return (FailableBinConsumer<X1, X2, E>) failableBinConsumer;
    }
}
