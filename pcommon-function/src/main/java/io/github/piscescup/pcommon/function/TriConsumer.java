package io.github.piscescup.pcommon.function;


import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Represents an operation that accepts three input arguments and returns no result.
 * This is the three-arity specialization of {@link Consumer}.
 * Unlike most other functional interfaces, {@code TriConsumer} is expected
 * to operate via side-effects.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(Object, Object, Object)}.
 *
 * <p>Null handling: {@link #accept(Object, Object, Object)} imposes no null
 * checks of its own. The partial-application overloads
 * ({@link #accept(Object)} and {@link #accept(Object, Object)}) reject any
 * {@code null} bound argument with {@link NullPointerException}, and
 * {@link #composeX1(Function)}, {@link #composeX2(Function)},
 * {@link #composeX3(Function)}, {@link #andThen(TriConsumer)}, and
 * {@link #narrow(TriConsumer)} reject {@code null} function arguments.
 *
 * <p>Sequential execution: {@link #andThen(TriConsumer)} performs this
 * operation followed by {@code after}. If either throws an exception, it is
 * relayed to the caller; if this operation throws, {@code after} is not
 * performed.
 *
 * <pre>{@code
 * TriConsumer<String, String, Integer> put =
 *     (section, key, value) -> System.out.printf("[%s] %s=%d%n", section, key, value);
 *
 * Consumer<Integer> putTimeout = put.accept("http", "timeoutMs");
 * putTimeout.accept(3000);
 *
 * TriConsumer<String, String, Integer> both =
 *     put.andThen((s, k, v) -> metrics.record(s, k, v));
 * both.accept("http", "retries", 2);
 * }</pre>
 *
 * @apiNote Unlike {@link BinConsumer}, {@link QuadConsumer}, and
 * {@link QuinConsumer}, this interface does not define {@code reversed()} or
 * {@code schedule(...)}.
 * @param <X1> the type of the first argument to the operation
 * @param <X2> the type of the second argument to the operation
 * @param <X3> the type of the third argument to the operation
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Consumer
 * @see io.github.piscescup.pcommon.function.failable.FailableTriConsumer
 * @since 1.0.0
 */
@FunctionalInterface
public interface TriConsumer<X1, X2, X3> {

    /**
     * Transforms the first argument before invoking this consumer.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> TriConsumer<V, X2, X3> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(before.apply(x1), x2, x3);
    }

    /**
     * Transforms the second argument before invoking this consumer.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> TriConsumer<X1, V, X3> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(x1, before.apply(x2), x3);
    }

    /**
     * Transforms the third argument before invoking this consumer.
     *
     * @param before the transformation to apply to the third argument
     * @param <V>    the new third argument type
     * @return the composed consumer
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> TriConsumer<X1, X2, V> composeX3(Function<? super V, ? extends X3> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> accept(x1, x2, before.apply(x3));
    }

    /**
     * Performs this operation on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     */
    void accept(X1 x1, X2 x2, X3 x3);

    /**
     * Returns a {@code BinConsumer} that partially applies the first argument to this
     * {@code TriConsumer}. The returned consumer will accept the remaining two arguments
     * and perform the operation with the previously provided first argument.
     *
     * @param x1 the first input argument to be partially applied
     * @return a {@code BinConsumer} that accepts the second and third arguments to perform the operation
     * @throws NullPointerException if the provided argument is null
     */
    default BinConsumer<X2, X3> accept(X1 x1) {
        NullValidation.requireNonNull(x1);
        return (X2 x2, X3 x3) -> accept(x1, x2, x3);
    }

    /**
     * Returns a {@code Consumer} that partially applies the first two arguments to this
     * {@code TriConsumer}. The returned consumer will accept the third argument
     * and perform the operation with the previously provided first and second arguments.
     *
     * @param x1 the first input argument to be partially applied
     * @param x2 the second input argument to be partially applied
     * @return a {@code Consumer} that accepts the third argument to perform the operation
     * @throws NullPointerException if any of the provided arguments is null
     */
    default Consumer<X3> accept(X1 x1, X2 x2) {
        NullValidation.requireNonNull(x1);
        NullValidation.requireNonNull(x2);
        return (x3) -> accept(x1, x2, x3);
    }

    /**
     * Returns a composed {@code TriConsumer} that performs, in sequence, this
     * operation followed by the {@code after} operation. If performing either
     * operation throws an exception, it is relayed to the caller of the
     * composed operation. If performing this operation throws an exception,
     * the {@code after} operation will not be performed.
     *
     * @param after the operation to perform after this operation
     * @return a composed {@code TriConsumer} that performs in sequence this
     * operation followed by the {@code after} operation
     * @throws NullPointerException if {@code after} is null
     */
    default TriConsumer<X1, X2, X3> andThen(TriConsumer<? super X1, ? super X2, ? super X3> after) {
        NullValidation.requireNonNull(after);
        return (X1 x1, X2 x2, X3 x3) -> {
            accept(x1, x2, x3);
            after.accept(x1, x2, x3);
        };
    }

    /**
     * Returns a curried version of this {@code TriConsumer} as a function that
     * accepts one argument at a time, returning functions that accept the next
     * arguments until all arguments are provided and the operation is performed.
     *
     * @return a function that takes the first argument and returns a function
     * which takes the second argument and returns a consumer that finally
     * accepts the third argument to perform the operation
     */
    default Function<X1, Function<X2, Consumer<X3>>> curried() {
        return x1 -> x2 -> x3 -> accept(x1, x2, x3);
    }

    /**
     * Returns a {@code TriConsumer} that performs no operation.
     *
     * @param <X1> the type of the first argument to the operation
     * @param <X2> the type of the second argument to the operation
     * @param <X3> the type of the third argument to the operation
     * @return a {@code TriConsumer} that does nothing when its {@link #accept(Object, Object, Object)} method is called
     */
    @Contract(pure = true)
    static <X1, X2, X3> @NotNull TriConsumer<X1, X2, X3> empty() {
        return (X1, X2, X3) -> {
        };
    }

    /**
     * Narrows the type of the given TriConsumer to the specified generic types.
     *
     * @param <X1>        the type of the first argument to the operation
     * @param <X2>        the type of the second argument to the operation
     * @param <X3>        the type of the third argument to the operation
     * @param triConsumer the TriConsumer to be narrowed, must not be {@code null}
     * @return a TriConsumer whose type parameters are narrowed to {@code X1}, {@code X2}, and {@code X3}
     * @throws NullPointerException if the provided TriConsumer is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, X3> TriConsumer<X1, X2, X3> narrow(TriConsumer<? super X1, ? super X2, ? super X3> triConsumer) {
        NullValidation.requireNonNull(triConsumer);
        return (TriConsumer<X1, X2, X3>) triConsumer;
    }
}
