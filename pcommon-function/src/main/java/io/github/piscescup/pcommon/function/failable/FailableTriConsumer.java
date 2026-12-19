package io.github.piscescup.pcommon.function.failable;

import io.github.piscescup.pcommon.function.TriConsumer;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

import java.util.function.Function;


/**
 * Represents an operation that accepts three input arguments and returns no result,
 * potentially throwing a {@link Throwable} of type {@code E}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose
 * functional method is {@link #acceptOrThrow(Object, Object, Object)}.
 *
 * <p>Provides per-argument preprocessing with standard {@link Function}
 * instances ({@link #composeX1(Function)}, {@link #composeX2(Function)},
 * {@link #composeX3(Function)}), sequential chaining with either a failable
 * consumer ({@link #andThenTry(FailableTriConsumer)}) or a non-failable
 * {@link TriConsumer} ({@link #andThen(TriConsumer)}), a no-op factory
 * ({@link #empty()}), and variance widening
 * ({@link #narrow(FailableTriConsumer)}).
 *
 * <p>Exception and null handling:
 * {@link #acceptOrThrow(Object, Object, Object)} imposes no null checks of its
 * own. Preprocessing functions, {@code after} consumers, and
 * {@link #narrow(FailableTriConsumer)} reject {@code null} arguments with
 * {@link NullPointerException}. Any exception of type {@code E} (or any
 * unchecked exception) thrown by {@code this}, a preprocessing function, or
 * {@code after} propagates directly to the caller without wrapping; if the
 * first step throws, subsequent steps are not executed.
 *
 * <pre>{@code
 * FailableTriConsumer<Path, String, Charset, IOException> write =
 *     (path, text, charset) -> Files.writeString(path, text, charset);
 *
 * FailableTriConsumer<Path, String, Charset, IOException> writeAndLog =
 *     write.andThen((p, t, c) -> System.out.println("Wrote " + p));
 * writeAndLog.acceptOrThrow(Path.of("out.txt"), "hello", StandardCharsets.UTF_8);
 * }</pre>
 *
 * @apiNote {@link #andThenTry(FailableTriConsumer)} requires the exact same
 * exception type {@code E}. Use {@link #narrow(FailableTriConsumer)} to widen
 * a consumer with a more specific exception type before composing.
 * @param <X1> the type of the first argument to the operation
 * @param <X2> the type of the second argument to the operation
 * @param <X3> the type of the third argument to the operation
 * @param <E>  the type of exception that may be thrown by this operation
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see TriConsumer
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableTriConsumer<X1, X2, X3, E extends Throwable> {

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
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
     * @param <V>    the new second argument type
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
     * @param <V>    the new third argument type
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
     * @param after an operation that may throw {@code E} when processing the same arguments
     * @return a composed {@code FailableTriConsumer} that performs in sequence
     * this operation followed by the {@code after} operation
     * @throws NullPointerException if {@code after} is {@code null}
     * @see #andThen(TriConsumer)
     */
    default FailableTriConsumer<X1, X2, X3, E> andThenTry(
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
     * @param after the operation to perform on the same arguments
     * @return a composed {@code FailableTriConsumer} that performs in sequence
     * this operation followed by the {@code after} operation
     * @throws NullPointerException if {@code after} is {@code null}
     * @see #andThenTry(FailableTriConsumer)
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
        return (x1, x2, x3) -> {
        };
    }

    /**
     * Returns the same consumer with narrower input types and a wider exception type.
     *
     * @param consumer the consumer to be narrowed
     * @param <X1>     the type of the first argument to the operation
     * @param <X2>     the type of the second argument to the operation
     * @param <X3>     the type of the third argument to the operation
     * @param <E>      the type of exception that may be thrown by the operation
     * @return the given consumer with the requested types
     * @throws NullPointerException if {@code consumer} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, X3, E extends Throwable> FailableTriConsumer<X1, X2, X3, E> narrow(
        FailableTriConsumer<? super X1, ? super X2, ? super X3, ? extends E> consumer
    ) {
        NullValidation.requireNonNull(consumer);
        return (FailableTriConsumer<X1, X2, X3, E>) consumer;
    }
}
