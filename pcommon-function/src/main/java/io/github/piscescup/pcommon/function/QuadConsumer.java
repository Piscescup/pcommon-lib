package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Represents an operation that accepts four input arguments and returns no result.
 * This is the four-arity specialization of {@link Consumer}.
 * Unlike most other functional interfaces, {@code QuadConsumer} is expected
 * to operate via side-effects.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(Object, Object, Object, Object)}.
 *
 * <p>Null handling: {@link #accept(Object, Object, Object, Object)} imposes
 * no null checks of its own. The partial-application overloads
 * ({@link #accept(Object)}, {@link #accept(Object, Object)}, and
 * {@link #accept(Object, Object, Object)}) reject any {@code null} bound
 * argument with {@link NullPointerException}. The composition and utility
 * methods ({@link #composeX1(Function)} through {@link #composeX4(Function)},
 * {@link #andThen(QuadConsumer)}, {@link #narrow(QuadConsumer)}, and
 * {@link #schedule(Collection)}) reject {@code null} function arguments or
 * collection elements.
 *
 * <p>Sequential execution: {@link #andThen(QuadConsumer)} and
 * {@link #schedule(Collection)} invoke consumers in order and propagate any
 * thrown exception immediately, skipping remaining consumers.
 * {@link #schedule(Collection)} takes an immutable snapshot of the input
 * collection in iteration order, returning {@link #empty()} if empty.
 *
 * <pre>{@code
 * QuadConsumer<String, Integer, Integer, String> log =
 *     (host, port, code, path) -> System.out.printf("%s:%d %d %s%n", host, port, code, path);
 *
 * BinConsumer<Integer, String> local = log.accept("localhost", 8080);
 * local.accept(200, "/health");
 *
 * QuadConsumer<String, Integer, Integer, String> all =
 *     QuadConsumer.schedule(List.of(log));
 * all.accept("example.com", 443, 204, "/ping");
 * }</pre>
 *
 * @param <X1> the type of the first argument to the operation
 * @param <X2> the type of the second argument to the operation
 * @param <X3> the type of the third argument to the operation
 * @param <X4> the type of the fourth argument to the operation
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Consumer
 * @see io.github.piscescup.pcommon.function.failable.FailableQuadConsumer
 * @since 1.0.0
 */
@FunctionalInterface
public interface QuadConsumer<X1, X2, X3, X4> {

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> QuadConsumer<V, X2, X3, X4> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> accept(before.apply(x1), x2, x3, x4);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> QuadConsumer<X1, V, X3, X4> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> accept(x1, before.apply(x2), x3, x4);
    }

    /**
     * Transforms the third argument before invoking this consumer.
     *
     * @param before the transformation to apply to the third argument
     * @param <V>    the new third argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> QuadConsumer<X1, X2, V, X4> composeX3(Function<? super V, ? extends X3> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> accept(x1, x2, before.apply(x3), x4);
    }

    /**
     * Transforms the fourth argument before invoking this consumer.
     *
     * @param before the transformation to apply to the fourth argument
     * @param <V>    the new fourth argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> QuadConsumer<X1, X2, X3, V> composeX4(Function<? super V, ? extends X4> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> accept(x1, x2, x3, before.apply(x4));
    }

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @param x4 the fourth input argument
     */
    void accept(X1 x1, X2 x2, X3 x3, X4 x4);

    /**
     * Partially applies the first argument to this consumer.
     *
     * <p>
     * The returned {@link TriConsumer} accepts the remaining three arguments and
     * performs this consumer using the bound first argument.
     *
     * @param x1 the first argument to bind
     * @return a tri-consumer of the remaining arguments
     * @throws NullPointerException if {@code x1} is {@code null}
     */
    default TriConsumer<X2, X3, X4> accept(X1 x1) {
        NullValidation.requireNonNull(x1);
        return (x2, x3, x4) -> accept(x1, x2, x3, x4);
    }

    /**
     * Partially applies the first and second arguments to this consumer.
     *
     * <p>
     * The returned {@link BinConsumer} accepts the remaining two arguments and
     * performs this consumer using the bound first and second arguments.
     *
     * @param x1 the first argument to bind
     * @param x2 the second argument to bind
     * @return a binary consumer of the remaining arguments
     * @throws NullPointerException if {@code x1} or {@code x2} is {@code null}
     */
    default BinConsumer<X3, X4> accept(X1 x1, X2 x2) {
        NullValidation.requireNonNull(x1);
        NullValidation.requireNonNull(x2);
        return (x3, x4) -> accept(x1, x2, x3, x4);
    }

    /**
     * Partially applies the first, second, and third arguments to this consumer.
     *
     * <p>
     * The returned {@link Consumer} accepts the remaining fourth argument and
     * performs this consumer using the bound first three arguments.
     *
     * @param x1 the first argument to bind
     * @param x2 the second argument to bind
     * @param x3 the third argument to bind
     * @return a consumer of the remaining argument
     * @throws NullPointerException if {@code x1}, {@code x2}, or {@code x3} is {@code null}
     */
    default Consumer<X4> accept(X1 x1, X2 x2, X3 x3) {
        NullValidation.requireNonNull(x1);
        NullValidation.requireNonNull(x2);
        NullValidation.requireNonNull(x3);
        return x4 -> accept(x1, x2, x3, x4);
    }


    /**
     * Returns a composed {@code QuadConsumer} that performs, in sequence, this
     * operation followed by the {@code after} operation. If performing either
     * operation throws an exception, it is relayed to the caller of the
     * composed operation. If performing this operation throws an exception,
     * the {@code after} operation will not be performed.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code QuadConsumer} that performs in sequence this
     * operation followed by the {@code after} operation
     * @throws NullPointerException if {@code after} is {@code null}
     */
    default QuadConsumer<X1, X2, X3, X4> andThen(QuadConsumer<? super X1, ? super X2, ? super X3, ? super X4> after) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3, x4) -> {
            accept(x1, x2, x3, x4);
            after.accept(x1, x2, x3, x4);
        };
    }

    /**
     * Returns a curried version of this {@code QuadConsumer} as a function that
     * accepts one argument at a time, returning functions that accept the next
     * arguments until all arguments are provided and the operation is performed.
     *
     * @return a function that takes the first argument and returns a function
     * which takes the second argument and returns a function that takes
     * the third argument and finally returns a consumer that accepts the
     * fourth argument to perform the operation
     */
    default Function<X1, Function<X2, Function<X3, Consumer<X4>>>> curried() {
        return x1 -> x2 -> x3 -> x4 -> this.accept(x1, x2, x3, x4);
    }

    /**
     * Returns a new {@code QuadConsumer} whose parameters are in reverse order compared to this one.
     * The returned consumer will accept its arguments in the order (x1, x2, x3, x4) and pass them
     * to the original consumer in the reversed order (x4, x3, x2, x1).
     *
     * @return a new {@code QuadConsumer} with reversed parameter order
     */
    default QuadConsumer<X4, X3, X2, X1> reversed() {
        return (x1, x2, x3, x4) -> accept(x4, x3, x2, x1);
    }

    /**
     * Returns a {@code QuadConsumer} that performs no operation.
     *
     * @param <X1> the type of the first argument to the operation
     * @param <X2> the type of the second argument to the operation
     * @param <X3> the type of the third argument to the operation
     * @param <X4> the type of the fourth argument to the operation
     * @return a {@code QuadConsumer} that does nothing when its {@link #accept(Object, Object, Object, Object)} method is called
     */
    @Contract(pure = true)
    static <X1, X2, X3, X4> @NotNull QuadConsumer<X1, X2, X3, X4> empty() {
        return (x1, x2, x3, x4) -> {
        };
    }

    /**
     * Narrows the given {@code QuadConsumer} to a specific type, ensuring that
     * the provided consumer is not null.
     *
     * @param <X1>         the type of the first argument to the operation
     * @param <X2>         the type of the second argument to the operation
     * @param <X3>         the type of the third argument to the operation
     * @param <X4>         the type of the fourth argument to the operation
     * @param quadConsumer the consumer to narrow, must not be {@code null}
     * @return a narrowed {@code QuadConsumer} of the specified types
     * @throws NullPointerException if the provided consumer is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, X3, X4> QuadConsumer<X1, X2, X3, X4> narrow(QuadConsumer<? super X1, ? super X2, ? super X3, ? super X4> quadConsumer) {
        NullValidation.requireNonNull(quadConsumer);
        return (QuadConsumer<X1, X2, X3, X4>) quadConsumer;
    }

    /**
     * Takes a snapshot of the consumers in iteration order. Each invocation
     * calls the same consumer instances, even if the original collection changes.
     *
     * @param <X1>      the type of the first argument to the operation
     * @param <X2>      the type of the second argument to the operation
     * @param <X3>      the type of the third argument to the operation
     * @param <X4>      the type of the fourth argument to the operation
     * @param consumers a collection of {@code QuadConsumer} instances to be scheduled
     * @return a new {@code QuadConsumer} that, when accepted, will execute all the provided consumers in sequence
     * @throws NullPointerException if any of the provided consumers or the collection is {@code null}
     */
    static <X1, X2, X3, X4> @NotNull QuadConsumer<X1, X2, X3, X4> schedule(final Collection<? extends QuadConsumer<? super X1, ? super X2, ? super X3, ? super X4>> consumers) {
        var snapshot = List.copyOf(consumers);
        if (snapshot.isEmpty()) return empty();

        return (x1, x2, x3, x4) -> {
            for (var consumer : snapshot) {
                consumer.accept(x1, x2, x3, x4);
            }
        };
    }
}
