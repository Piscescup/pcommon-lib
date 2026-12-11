package io.github.piscescup.pcommon.util.functions.failable;

import io.github.piscescup.pcommon.util.functions.QuadConsumer;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;


/**
 * Represents an operation that accepts four input arguments and returns no result,
 * potentially throwing an exception.
 * <p>
 * This is a {@link FunctionalInterface} whose functional method is
 * {@link #acceptOrThrow(Object, Object, Object, Object)}.
 *
 * @param <X1> the type of the first argument to the operation
 * @param <X2> the type of the second argument to the operation
 * @param <X3> the type of the third argument to the operation
 * @param <X4> the type of the fourth argument to the operation
 * @param <E>  the type of exception that may be thrown by this operation
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableQuadConsumer<X1, X2, X3, X4, E extends Throwable> {

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @param x4 the fourth input argument
     * @throws E if an error occurs during operation execution
     */
    void acceptOrThrow(X1 x1, X2 x2, X3 x3, X4 x4) throws E;

    /**
     * Returns a composed {@code FailableQuadConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     * <p>
     * If this operation throws an exception, the {@code after} operation is not
     * performed.
     * <p>
     * If either operation throws an exception, it is relayed to the caller of
     * the composed operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code FailableQuadConsumer} that performs in sequence
     *         this operation followed by the {@code after} operation
     * @throws NullPointerException if {@code after} is {@code null}
     */
    default FailableQuadConsumer<X1, X2, X3, X4, E> andThen(
        FailableQuadConsumer<? super X1, ? super X2, ? super X3, ? super X4, E> after
    ) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3, x4) -> {
            acceptOrThrow(x1, x2, x3, x4);
            after.acceptOrThrow(x1, x2, x3, x4);
        };
    }

    /**
     * Returns a composed {@code FailableQuadConsumer} that performs, in sequence,
     * this operation followed by the {@code after} operation.
     * <p>
     * If this operation throws an exception, the {@code after} operation is not
     * performed.
     * <p>
     * If this operation throws an exception, it is relayed to the caller of
     * the composed operation.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code FailableQuadConsumer} that performs in sequence
     *         this operation followed by the {@code after} operation
     * @throws NullPointerException if {@code after} is {@code null}
     */
    default FailableQuadConsumer<X1, X2, X3, X4, E> andThen(
        QuadConsumer<? super X1, ? super X2, ? super X3, ? super X4> after
    ) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3, x4) -> {
            acceptOrThrow(x1, x2, x3, x4);
            after.accept(x1, x2, x3, x4);
        };
    }

    /**
     * Returns a {@code FailableQuadConsumer} that performs no operation.
     *
     * @param <X1> the type of the first argument
     * @param <X2> the type of the second argument
     * @param <X3> the type of the third argument
     * @param <X4> the type of the fourth argument
     * @param <E>  the type of exception that may be thrown by the operation
     * @return a consumer that performs no operation
     */
    @Contract(pure = true)
    static <X1, X2, X3, X4, E extends Throwable> @NotNull FailableQuadConsumer<X1, X2, X3, X4, E> empty() {
        return (x1, x2, x3, x4) -> {};
    }

    /**
     * Narrows a {@code FailableQuadConsumer} with broader generic bounds to a more
     * specific type.
     * <p>
     * This method performs an unchecked cast and is intended for use in situations
     * where the type safety is guaranteed by the caller.
     *
     * @param consumer the consumer to be narrowed
     * @param <X1> the type of the first argument
     * @param <X2> the type of the second argument
     * @param <X3> the type of the third argument
     * @param <X4> the type of the fourth argument
     * @param <E>  the type of exception that may be thrown by the operation
     * @return the given consumer, narrowed to the desired generic type
     * @throws NullPointerException if {@code consumer} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, X3, X4, E extends Throwable> FailableQuadConsumer<X1, X2, X3, X4, E> narrow(
        FailableQuadConsumer<? super X1, ? super X2, ? super X3, ? super X4, ? super E> consumer
    ) {
        NullValidation.requireNonNull(consumer);
        return (FailableQuadConsumer<X1, X2, X3, X4, E>) consumer;
    }
}
