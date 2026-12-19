package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.entry.QuinEntry;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Represents a function that accepts five arguments and produces a result.
 * This is the five-arity specialization of {@link Function}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(Object, Object, Object, Object, Object)}.
 *
 * <p>Provides per-argument preprocessing ({@link #composeX1(Function)} through
 * {@link #composeX5(Function)}), post-composition ({@link #andThen(Function)}),
 * partial application ({@link #apply(Object)}, {@link #apply(Object, Object)},
 * {@link #apply(Object, Object, Object)}, and
 * {@link #apply(Object, Object, Object, Object)}), currying
 * ({@link #curried()}), argument reversal ({@link #reversed()}), factories
 * ({@link #constant(Object)}, {@link #of(QuinFunction)},
 * {@link #narrow(QuinFunction)}), and thread-safe memoization
 * ({@link #memorized()}).
 *
 * <p>Null handling: {@link #apply(Object, Object, Object, Object, Object)}
 * imposes no null checks of its own. All partial-application overloads reject
 * any {@code null} bound argument, {@link #constant(Object)} rejects a
 * {@code null} value, and composition/factory methods reject {@code null}
 * function arguments with {@link NullPointerException}.
 *
 * <p>Memoization: calling {@link #memorized()} wraps this function in a
 * {@link Memorized} instance backed by an unbounded {@link ConcurrentHashMap}
 * keyed by {@link QuinEntry}. Null reference arguments are supported as keys,
 * non-null results are cached, and {@code null} results or thrown exceptions
 * leave the key uncached so later calls can retry. Recursive calls to the same
 * memoized instance are unsupported. Calling {@link #memorized()} on an
 * already memoized instance returns {@code this}.
 *
 * <pre>{@code
 * QuinFunction<Integer, Integer, Integer, Integer, Integer, Integer> sum5 =
 *     (a, b, c, d, e) -> a + b + c + d + e;
 *
 * BinFunction<Integer, Integer, Integer> tail = sum5.apply(1, 2, 3);
 * int result = tail.apply(4, 5); // 15
 *
 * QuinFunction<Integer, Integer, Integer, Integer, Integer, Integer> cached =
 *     sum5.memorized();
 * int same = cached.apply(1, 2, 3, 4, 5); // 15
 * }</pre>
 *
 * @apiNote Use {@link #tupled()} and {@link #fromTupled(Function)} to convert
 * between separate arguments and a single {@link QuinEntry}.
 * @param <X1> the type of the first argument to the function
 * @param <X2> the type of the second argument to the function
 * @param <X3> the type of the third argument to the function
 * @param <X4> the type of the fourth argument to the function
 * @param <X5> the type of the fifth argument to the function
 * @param <Y>  the type of the result of the function
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Function
 * @see Memorized
 * @see io.github.piscescup.pcommon.function.failable.FailableQuinFunction
 * @since 1.0.0
 */
@FunctionalInterface
public interface QuinFunction<X1, X2, X3, X4, X5, Y> {

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> QuinFunction<V, X2, X3, X4, X5, Y> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(before.apply(x1), x2, x3, x4, x5);
    }

    /**
     * Transforms the second argument before invoking this function.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> QuinFunction<X1, V, X3, X4, X5, Y> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(x1, before.apply(x2), x3, x4, x5);
    }

    /**
     * Transforms the third argument before invoking this function.
     *
     * @param before the transformation to apply to the third argument
     * @param <V>    the new third argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> QuinFunction<X1, X2, V, X4, X5, Y> composeX3(Function<? super V, ? extends X3> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(x1, x2, before.apply(x3), x4, x5);
    }

    /**
     * Transforms the fourth argument before invoking this function.
     *
     * @param before the transformation to apply to the fourth argument
     * @param <V>    the new fourth argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> QuinFunction<X1, X2, X3, V, X5, Y> composeX4(Function<? super V, ? extends X4> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(x1, x2, x3, before.apply(x4), x5);
    }

    /**
     * Transforms the fifth argument before invoking this function.
     *
     * @param before the transformation to apply to the fifth argument
     * @param <V>    the new fifth argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> QuinFunction<X1, X2, X3, X4, V, Y> composeX5(Function<? super V, ? extends X5> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> apply(x1, x2, x3, x4, before.apply(x5));
    }

    /**
     * Adapts this function to a unary function accepting a {@link QuinEntry}.
     * Each component is passed through unchanged, including null values.
     *
     * @return a function that unpacks the entry in declaration order
     * @since 1.0.0
     */
    default Function<QuinEntry<X1, X2, X3, X4, X5>, Y> tupled() {
        return entry -> apply(entry.x1(), entry.x2(), entry.x3(), entry.x4(), entry.x5());
    }

    /**
     * Adapts a function of a {@link QuinEntry} to separate arguments.
     * Each invocation passes a new entry to the supplied function.
     *
     * @param tupled the function accepting the entry
     * @param <X1>   the first argument type
     * @param <X2>   the second argument type
     * @param <X3>   the third argument type
     * @param <X4>   the fourth argument type
     * @param <X5>   the fifth argument type
     * @param <Y>    the result type
     * @return the adapted function
     * @throws NullPointerException if {@code tupled} is null
     * @since 1.0.0
     */
    static <X1, X2, X3, X4, X5, Y> QuinFunction<X1, X2, X3, X4, X5, Y> fromTupled(
        Function<? super QuinEntry<X1, X2, X3, X4, X5>, ? extends Y> tupled
    ) {
        NullValidation.requireNonNull(tupled);
        return (x1, x2, x3, x4, x5) -> tupled.apply(new QuinEntry<>(x1, x2, x3, x4, x5));
    }

    /**
     * Applies this function to the given arguments.
     *
     * @param x1 the first function argument
     * @param x2 the second function argument
     * @param x3 the third function argument
     * @param x4 the fourth function argument
     * @param x5 the fifth function argument
     * @return the function result
     */
    Y apply(X1 x1, X2 x2, X3 x3, X4 x4, X5 x5);

    /**
     * Partially applies this function by fixing the first argument.
     *
     * <p>The returned {@link QuadFunction} accepts the remaining four arguments
     * and produces the same result as invoking this function with all
     * five arguments.
     *
     * @param x1 the first argument to be fixed, must not be {@code null}
     * @return a {@link QuadFunction} accepting the remaining arguments
     * @throws NullPointerException if {@code x1} is {@code null}
     */
    default QuadFunction<X2, X3, X4, X5, Y> apply(X1 x1) {
        NullValidation.requireNonNull(x1);

        return (x2, x3, x4, x5) ->
            apply(x1, x2, x3, x4, x5);
    }

    /**
     * Partially applies this function by fixing the first two arguments.
     *
     * <p>The returned {@link TriFunction} accepts the remaining three arguments
     * and produces the same result as invoking this function with all
     * five arguments.
     *
     * @param x1 the first argument to be fixed, must not be {@code null}
     * @param x2 the second argument to be fixed, must not be {@code null}
     * @return a {@link TriFunction} accepting the remaining arguments
     * @throws NullPointerException if {@code x1} or {@code x2} is {@code null}
     */
    default TriFunction<X3, X4, X5, Y> apply(X1 x1, X2 x2) {
        NullValidation.requireNonNull(x1);
        NullValidation.requireNonNull(x2);

        return (x3, x4, x5) ->
            apply(x1, x2, x3, x4, x5);
    }

    /**
     * Partially applies this function by fixing the first three arguments.
     *
     * <p>The returned {@link BinFunction} accepts the remaining two arguments
     * and produces the same result as invoking this function with all
     * five arguments.
     *
     * @param x1 the first argument to be fixed, must not be {@code null}
     * @param x2 the second argument to be fixed, must not be {@code null}
     * @param x3 the third argument to be fixed, must not be {@code null}
     * @return a {@link BinFunction} accepting the remaining arguments
     * @throws NullPointerException if any argument is {@code null}
     */
    default BinFunction<X4, X5, Y> apply(X1 x1, X2 x2, X3 x3) {
        NullValidation.requireNonNull(x1);
        NullValidation.requireNonNull(x2);
        NullValidation.requireNonNull(x3);

        return (x4, x5) ->
            apply(x1, x2, x3, x4, x5);
    }

    /**
     * Partially applies this function by fixing the first four arguments.
     *
     * <p>The returned {@link Function} accepts the remaining argument
     * and produces the same result as invoking this function with all
     * five arguments.
     *
     * @param x1 the first argument to be fixed, must not be {@code null}
     * @param x2 the second argument to be fixed, must not be {@code null}
     * @param x3 the third argument to be fixed, must not be {@code null}
     * @param x4 the fourth argument to be fixed, must not be {@code null}
     * @return a {@link Function} accepting the remaining argument
     * @throws NullPointerException if any argument is {@code null}
     */
    default Function<X5, Y> apply(X1 x1, X2 x2, X3 x3, X4 x4) {
        NullValidation.requireNonNull(x1);
        NullValidation.requireNonNull(x2);
        NullValidation.requireNonNull(x3);
        NullValidation.requireNonNull(x4);

        return x5 ->
            apply(x1, x2, x3, x4, x5);
    }


    /**
     * Returns a composed function that first applies this function to
     * its input, and then applies the {@code after} function to the result.
     *
     * @param <V>   the type of output of the {@code after} function
     * @param after the function to apply after this function is applied
     * @return a composed function that first applies this function and then
     * applies the {@code after} function
     * @throws NullPointerException if {@code after} is {@code null}
     */
    default <V> QuinFunction<X1, X2, X3, X4, X5, V> andThen(Function<? super Y, ? extends V> after) {
        NullValidation.requireNonNull(after);
        return (X1 x1, X2 x2, X3 x3, X4 x4, X5 x5) -> after.apply(apply(x1, x2, x3, x4, x5));
    }

    /**
     * Transforms this multi-argument function into a sequence of single-argument functions.
     *
     * @return the curried version of this function
     */
    default Function<X1, Function<X2, Function<X3, Function<X4, Function<X5, Y>>>>> curried() {
        return x1 -> x2 -> x3 -> x4 -> x5 -> apply(x1, x2, x3, x4, x5);
    }

    /**
     * Checks if this function is an instance of the {@link Memorized} interface.
     *
     * @return {@code true} if this function is memorized, {@code false} otherwise
     */
    default boolean isMemorized() {
        return this instanceof Memorized;
    }

    /**
     * Caches non-null results by argument values, including null reference arguments.
     * Failed calls and null results can be retried. Recursive calls to the
     * same memoized function are unsupported.
     *
     * @return a memorized version of this {@code QuinFunction}
     * @see Memorized
     */
    default QuinFunction<X1, X2, X3, X4, X5, Y> memorized() {
        if (isMemorized()) return this;

        final Map<QuinEntry<X1, X2, X3, X4, X5>, Y> cache = new ConcurrentHashMap<>();

        return (QuinFunction<X1, X2, X3, X4, X5, Y> & Memorized) (x1, x2, x3, x4, x5) -> {
            QuinEntry<X1, X2, X3, X4, X5> entry = new QuinEntry<>(x1, x2, x3, x4, x5);
            return cache.computeIfAbsent(entry, e -> this.apply(e.x1(), e.x2(), e.x3(), e.x4(), e.x5()));
        };
    }

    /**
     * Returns a new {@code QuinFunction} where the order of the arguments is reversed.
     *
     * @return a new {@code QuinFunction} with reversed argument order
     */
    default QuinFunction<X5, X4, X3, X2, X1, Y> reversed() {
        return (X5 x5, X4 x4, X3 x3, X2 x2, X1 x1) -> apply(x1, x2, x3, x4, x5);
    }

    /**
     * Returns a {@code QuinFunction} that always returns the given constant value.
     *
     * @param constant the constant value to be returned
     * @param <X1>     the type of the first argument to the function
     * @param <X2>     the type of the second argument to the function
     * @param <X3>     the type of the third argument to the function
     * @param <X4>     the type of the fourth argument to the function
     * @param <X5>     the type of the fifth argument to the function
     * @param <Y>      the type of the result of the function
     * @return a {@code QuinFunction} that always returns the specified constant
     * @throws NullPointerException if {@code constant} is {@code null}
     */
    @Contract(pure = true)
    static <X1, X2, X3, X4, X5, Y> @NotNull QuinFunction<X1, X2, X3, X4, X5, Y> constant(Y constant) {
        NullValidation.requireNonNull(constant);
        return (x1, x2, x3, x4, x5) -> constant;
    }

    /**
     * Returns a {@code QuinFunction} that is a reference to the provided function.
     *
     * @param function the quin-function to be returned; must not be {@code null}
     * @param <X1>     the type of the first argument to the function
     * @param <X2>     the type of the second argument to the function
     * @param <X3>     the type of the third argument to the function
     * @param <X4>     the type of the fourth argument to the function
     * @param <X5>     the type of the fifth argument to the function
     * @param <Y>      the type of the result of the function
     * @return the non-null quin-function
     * @throws NullPointerException if the provided function is {@code null}
     */
    static <X1, X2, X3, X4, X5, Y> QuinFunction<X1, X2, X3, X4, X5, Y> of(QuinFunction<X1, X2, X3, X4, X5, Y> function) {
        NullValidation.requireNonNull(function);
        return function;
    }

    /**
     * Returns the same function with narrower input types and a wider result type.
     *
     * @param <X1>     the type of the first argument to the function
     * @param <X2>     the type of the second argument to the function
     * @param <X3>     the type of the third argument to the function
     * @param <X4>     the type of the fourth argument to the function
     * @param <X5>     the type of the fifth argument to the function
     * @param <Y>      the type of the result of the function
     * @param function the quin-function to narrow
     * @return the given function with the requested types
     * @throws NullPointerException if the provided function is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, X3, X4, X5, Y> QuinFunction<X1, X2, X3, X4, X5, Y> narrow(
        QuinFunction<? super X1, ? super X2, ? super X3, ? super X4, ? super X5, ? extends Y> function
    ) {
        NullValidation.requireNonNull(function);
        return (QuinFunction<X1, X2, X3, X4, X5, Y>) function;
    }
}
