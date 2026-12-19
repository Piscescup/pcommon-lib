package io.github.piscescup.pcommon.function.failable;

import io.github.piscescup.pcommon.function.QuadConsumer;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;


/**
 * Represents an operation that accepts four input arguments and returns no result,
 * potentially throwing a {@link Throwable} of type {@code E}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose
 * functional method is {@link #acceptOrThrow(Object, Object, Object, Object)}.
 *
 * <p>Provides per-argument preprocessing with standard {@link Function}
 * instances ({@link #composeX1(Function)} through {@link #composeX4(Function)}),
 * sequential chaining with either a failable consumer
 * ({@link #andThenTry(FailableQuadConsumer)}) or a non-failable
 * {@link QuadConsumer} ({@link #andThen(QuadConsumer)}), a no-op factory
 * ({@link #empty()}), and variance widening
 * ({@link #narrow(FailableQuadConsumer)}).
 *
 * <p>Exception and null handling:
 * {@link #acceptOrThrow(Object, Object, Object, Object)} imposes no null checks
 * of its own. Preprocessing functions, {@code after} consumers, and
 * {@link #narrow(FailableQuadConsumer)} reject {@code null} arguments with
 * {@link NullPointerException}. Any exception of type {@code E} (or any
 * unchecked exception) thrown by {@code this}, a preprocessing function, or
 * {@code after} propagates directly to the caller without wrapping; if the
 * first step throws, subsequent steps are not executed.
 *
 * <pre>{@code
 * FailableQuadConsumer<Path, String, Charset, OpenOption, IOException> write =
 *     (path, body, charset, opt) -> Files.writeString(path, body, charset, opt);
 *
 * FailableQuadConsumer<Path, String, Charset, OpenOption, IOException> logged =
 *     write.andThen((p, b, c, o) -> System.out.println("Wrote " + p));
 * logged.acceptOrThrow(Path.of("out.txt"), "ok", StandardCharsets.UTF_8, StandardOpenOption.CREATE);
 * }</pre>
 *
 * @apiNote {@link #andThenTry(FailableQuadConsumer)} requires the exact same
 * exception type {@code E}. Use {@link #narrow(FailableQuadConsumer)} to widen
 * a consumer with a more specific exception type before composing.
 * @param <X1> the type of the first argument to the operation
 * @param <X2> the type of the second argument to the operation
 * @param <X3> the type of the third argument to the operation
 * @param <X4> the type of the fourth argument to the operation
 * @param <E>  the type of exception that may be thrown by this operation
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see QuadConsumer
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableQuadConsumer<X1, X2, X3, X4, E extends Throwable> {

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuadConsumer<V, X2, X3, X4, E> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> acceptOrThrow(before.apply(x1), x2, x3, x4);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuadConsumer<X1, V, X3, X4, E> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> acceptOrThrow(x1, before.apply(x2), x3, x4);
    }

    /**
     * Transforms the third argument before invoking this consumer.
     *
     * @param before the transformation to apply to the third argument
     * @param <V>    the new third argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuadConsumer<X1, X2, V, X4, E> composeX3(Function<? super V, ? extends X3> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> acceptOrThrow(x1, x2, before.apply(x3), x4);
    }

    /**
     * Transforms the fourth argument before invoking this consumer.
     *
     * @param before the transformation to apply to the fourth argument
     * @param <V>    the new fourth argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuadConsumer<X1, X2, X3, V, E> composeX4(Function<? super V, ? extends X4> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> acceptOrThrow(x1, x2, x3, before.apply(x4));
    }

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
     * @param after an operation that may throw {@code E} when processing the same arguments
     * @return a composed {@code FailableQuadConsumer} that performs in sequence
     * this operation followed by the {@code after} operation
     * @throws NullPointerException if {@code after} is {@code null}
     * @see #andThen(QuadConsumer)
     */
    default FailableQuadConsumer<X1, X2, X3, X4, E> andThenTry(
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
     * @param after the operation to perform on the same arguments
     * @return a composed {@code FailableQuadConsumer} that performs in sequence
     * this operation followed by the {@code after} operation
     * @throws NullPointerException if {@code after} is {@code null}
     * @see #andThenTry(FailableQuadConsumer)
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
        return (x1, x2, x3, x4) -> {
        };
    }

    /**
     * Returns the same consumer with narrower input types and a wider exception type.
     *
     * @param consumer the consumer to be narrowed
     * @param <X1>     the type of the first argument
     * @param <X2>     the type of the second argument
     * @param <X3>     the type of the third argument
     * @param <X4>     the type of the fourth argument
     * @param <E>      the type of exception that may be thrown by the operation
     * @return the given consumer with the requested types
     * @throws NullPointerException if {@code consumer} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, X3, X4, E extends Throwable> FailableQuadConsumer<X1, X2, X3, X4, E> narrow(
        FailableQuadConsumer<? super X1, ? super X2, ? super X3, ? super X4, ? extends E> consumer
    ) {
        NullValidation.requireNonNull(consumer);
        return (FailableQuadConsumer<X1, X2, X3, X4, E>) consumer;
    }
}
