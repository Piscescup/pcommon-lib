package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Represents an operation that accepts two input arguments and returns no
 * result.  This is the two-arity specialization of {@link Consumer}.
 * Unlike most other functional interfaces, {@code BinConsumer} is expected
 * to operate via side-effects.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(Object, Object)}.
 *
 * <p>Null handling: {@link #accept(Object, Object)} imposes no null checks of
 * its own, so argument nullability is defined by each implementation. By
 * contrast, partial application via {@link #accept(Object)} rejects a
 * {@code null} bound argument with {@link NullPointerException}, and
 * composition/utility methods ({@link #composeX1(Function)},
 * {@link #composeX2(Function)}, {@link #narrow(BinConsumer)}, and
 * {@link #schedule(Collection)}) reject {@code null} function arguments or
 * collection elements.
 *
 * <pre>{@code
 * BinConsumer<String, Integer> record =
 *     (name, count) -> map.put(name, count);
 *
 * Consumer<Integer> recordApples = record.accept("apples");
 * recordApples.accept(3);
 *
 * BinConsumer<String, Integer> pipeline =
 *     BinConsumer.schedule(List.of(record, (k, v) -> log(k + "=" + v)));
 * pipeline.accept("pears", 5);
 * }</pre>
 *
 * @apiNote {@link #andThen(BiConsumer)} is inherited from {@link BiConsumer}
 * and returns a {@link BiConsumer}, not a {@code BinConsumer}. Use
 * {@link #schedule(Collection)} to combine multiple {@code BinConsumer}
 * instances into a single {@code BinConsumer} backed by a snapshot of the
 * collection taken in iteration order.
 * @param <X1> the type of the first argument to the operation
 * @param <X2> the type of the second argument to the operation
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see BiConsumer
 * @see io.github.piscescup.pcommon.function.failable.FailableBinConsumer
 * @since 1.0.0
 */
@FunctionalInterface
public interface BinConsumer<X1, X2> extends BiConsumer<X1, X2> {

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> BinConsumer<V, X2> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> accept(before.apply(x1), x2);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> BinConsumer<X1, V> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> accept(x1, before.apply(x2));
    }

    /**
     * Creates a new {@code Consumer} that partially applies this {@code BinConsumer} to the given first argument.
     *
     * @param x1 the first input argument, must not be null
     * @return a new {@code Consumer} which accepts the second argument and performs the operation
     * @throws NullPointerException if the provided first argument is null
     */
    default Consumer<X2> accept(X1 x1) {
        NullValidation.requireNonNull(x1);
        return x2 -> this.accept(x1, x2);
    }

    /**
     * Returns a new {@code BinConsumer} with the argument order of this consumer reversed.
     *
     * @return a new {@code BinConsumer} with the argument order reversed
     */
    default BinConsumer<X2, X1> reversed() {
        return (x2, x1) -> accept(x1, x2);
    }

    /**
     * Returns a curried version of this {@code BinConsumer} as a function.
     *
     * @return a function that takes the first argument and returns a consumer
     * which accepts the second argument to perform the operation
     */
    default Function<X1, Consumer<X2>> curried() {
        return x1 -> x2 -> this.accept(x1, x2);
    }

    /**
     * Returns a {@code BinConsumer} that performs no operation.
     *
     * @param <X1> the type of the first argument to the operation
     * @param <X2> the type of the second argument to the operation
     * @return a {@code BinConsumer} that does nothing when its {@link #accept(Object, Object)} method is called
     */
    static <X1, X2> BinConsumer<X1, X2> empty() {
        return (x1, x2) -> {
        };
    }

    /**
     * Narrows the given {@code BinConsumer} with wildcard type parameters to a specific
     * type.
     *
     * @param <X1>        the type of the first argument to the operation
     * @param <X2>        the type of the second argument to the operation
     * @param binConsumer the consumer to be narrowwed, must not be {@code null}
     * @return a narrowed version of the input {@code BinConsumer}
     * @throws NullPointerException if the provided {@code binConsumer} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2> BinConsumer<X1, X2> narrow(BinConsumer<? super X1, ? super X2> binConsumer) {
        NullValidation.requireNonNull(binConsumer);
        return (BinConsumer<X1, X2>) binConsumer;
    }

    /**
     * Takes a snapshot of the consumers in iteration order. Each invocation
     * calls the same consumer instances, even if the original collection changes.
     *
     * @param <X1>      the type of the first argument to the operation
     * @param <X2>      the type of the second argument to the operation
     * @param consumers a collection of {@code BinConsumer} instances that will be scheduled, must not be null
     * @return a consumer that executes the snapshot in sequence
     * @throws NullPointerException if the provided collection or any of its elements is null
     */
    static <X1, X2> @NotNull BinConsumer<X1, X2> schedule(final Collection<? extends BinConsumer<? super X1, ? super X2>> consumers) {
        var snapshot = List.copyOf(consumers);
        if (snapshot.isEmpty()) return empty();

        return (x1, x2) -> {
            for (var consumer : snapshot) {
                consumer.accept(x1, x2);
            }
        };
    }
}
