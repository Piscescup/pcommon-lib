package io.github.piscescup.pcommon.util.functions.failable;

import io.github.piscescup.pcommon.util.functions.TriConsumer;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

import java.util.function.Function;


/**
 * Represents an operation that accepts three input arguments and returns no result,
 * potentially throwing an exception.
 * <p>
 * This is a {@link FunctionalInterface} whose functional method is
 * {@link #acceptOrThrow(Object, Object, Object)}.
 *
 * @param <X1> the type of the first argument to the operation
 * @param <X2> the type of the second argument to the operation
 * @param <X3> the type of the third argument to the operation
 * @param <E>  the type of exception that may be thrown by this operation
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableTriConsumer<X1, X2, X3, E extends Throwable> {

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the transformation to apply to the first argument
     * @param <V> the new first argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableTriConsumer<V, X2, X3, E> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> acceptOrThrow(before.apply(x1), x2, x3);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the transformation to apply to the second argument
     * @param <V> the new second argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableTriConsumer<X1, V, X3, E> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> acceptOrThrow(x1, before.apply(x2), x3);
    }

    /**
     * Transforms the third argument before invoking this consumer.
     *
     * @param before the transformation to apply to the third argument
     * @param <V> the new third argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableTriConsumer<X1, X2, V, E> composeX3(Function<? super V, ? extends X3> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> acceptOrThrow(x1, x2, before.apply(x3));
    }

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @throws E if an error occurs during operation execution
     */
    void acceptOrThrow(X1 x1, X2 x2, X3 x3) throws E;

    /**
     * Returns a composed {@code FailableTriConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     * <p>
     * If this operation throws an exception, the {@code after} operation is not
     * performed.
     * <p>
     * If either operation throws an exception, it is relayed to the caller of
     * the composed operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code FailableTriConsumer} that performs in sequence
     *         this operation followed by the {@code after} operation
     * @throws NullPointerException if {@code after} is {@code null}
     */
    default FailableTriConsumer<X1, X2, X3, E> andThen(
        FailableTriConsumer<? super X1, ? super X2, ? super X3, E> after
    ) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3) -> {
            this.acceptOrThrow(x1, x2, x3);
            after.acceptOrThrow(x1, x2, x3);
        };
    }

    /**
     * Returns a composed {@code FailableTriConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     * <p>
     * If this operation throws an exception, the {@code after} operation is not
     * performed.
     * <p>
     * If this operation throws an exception, it is relayed to the caller of
     * the composed operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code FailableTriConsumer} that performs in sequence
     *         this operation followed by the {@code after} operation
     * @throws NullPointerException if {@code after} is {@code null}
     */
    default FailableTriConsumer<X1, X2, X3, E> andThen(
        TriConsumer<? super X1, ? super X2, ? super X3> after
    ) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3) -> {
            this.acceptOrThrow(x1, x2, x3);
            after.accept(x1, x2, x3);
        };
    }

    /**
     * Returns a {@code FailableTriConsumer} that performs no operation.
     *
     * @param <X1> the type of the first argument
     * @param <X2> the type of the second argument
     * @param <X3> the type of the third argument
     * @param <E>  the type of exception that may be thrown by the operation
     * @return a consumer that performs no operation
     */
    static <X1, X2, X3, E extends Throwable> FailableTriConsumer<X1, X2, X3, E> empty() {
        return (x1, x2, x3) -> {};
    }

    /**
     * Narrows a {@code FailableTriConsumer} with broader generic bounds to a more
     * specific type.
     * <p>
     * This method performs an unchecked cast and is intended for use in situations
     * where the type safety is guaranteed by the caller.
     *
     * @param consumer the consumer to be narrowed
     * @param <X1> the type of the first argument to the operation
     * @param <X2> the type of the second argument to the operation
     * @param <X3> the type of the third argument to the operation
     * @param <E>  the type of exception that may be thrown by the operation
     * @return the given consumer, narrowed to the desired generic type
     * @throws NullPointerException if {@code consumer} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, X3, E extends Throwable> FailableTriConsumer<X1, X2, X3, E> narrow(
        FailableTriConsumer<? super X1, ? super X2, ? super X3, ? super E> consumer
    ) {
        NullValidation.requireNonNull(consumer);
        return (FailableTriConsumer<X1, X2, X3, E>) consumer;
    }
}
