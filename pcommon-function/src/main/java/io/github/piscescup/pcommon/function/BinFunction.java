package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.entry.BinEntry;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Represents a function that accepts two arguments and produces a result.
 * This is the two-arity specialization of {@link Function}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(Object, Object)}.
 *
 * <p>This interface extends {@link BiFunction} with per-argument
 * preprocessing ({@link #composeX1(Function)}, {@link #composeX2(Function)}),
 * partial application ({@link #apply(Object)}), argument reversal
 * ({@link #reversed()}), currying and uncurrying ({@link #curried()},
 * {@link #fromCurried(Function)}), {@link BinEntry} adaptation
 * ({@link #tupled()}, {@link #fromTupled(Function)}), and thread-safe memoization ({@link #memorized()}).
 *
 * <p>Null handling: {@link #apply(Object, Object)} imposes no null checks of
 * its own. Partial application via {@link #apply(Object)} rejects a
 * {@code null} bound argument, {@link #constant(Object)} rejects a
 * {@code null} return value, and composition/factory methods
 * ({@link #composeX1(Function)}, {@link #composeX2(Function)},
 * {@link #andThen(Function)}, {@link #fromCurried(Function)},
 * {@link #of(BinFunction)}, {@link #narrow(BinFunction)}) reject {@code null}
 * function arguments with {@link NullPointerException}.
 *
 * <p>Memoization: calling {@link #memorized()} wraps this function in a
 * {@link Memorized} instance backed by an unbounded {@link ConcurrentHashMap}
 * keyed by {@link BinEntry}. Null reference arguments are supported as keys,
 * non-null results are cached, and {@code null} results or thrown exceptions
 * leave the key uncached so later calls can retry. Recursive calls to the same
 * memoized instance are unsupported. Calling {@link #memorized()} on an
 * already memoized instance returns {@code this}.
 *
 * <pre>{@code
 * BinFunction<String, Integer, String> repeat = String::repeat;
 * Function<BinEntry<String, Integer>, String> tupled = repeat.tupled();
 * String text = tupled.apply(new BinEntry<>("ab", 3)); // "ababab"
 *
 * BinFunction<String, Integer, String> cached = repeat.memorized();
 * String same = cached.apply("ab").apply(3); // "ababab"
 * }</pre>
 *
 * @apiNote {@link #andThen(Function)} is overridden to return a
 * {@code BinFunction} rather than a {@link BiFunction}.
 * @param <X1> the type of the first argument to the function
 * @param <X2> the type of the second argument to the function
 * @param <Y>  the type of the result of the function
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see BiFunction
 * @see Memorized
 * @see io.github.piscescup.pcommon.function.failable.FailableBinFunction
 * @since 1.0.0
 */
@FunctionalInterface
public interface BinFunction<X1, X2, Y> extends BiFunction<X1, X2, Y> {

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> BinFunction<V, X2, Y> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> apply(before.apply(x1), x2);
    }

    /**
     * Transforms the second argument before invoking this function.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> BinFunction<X1, V, Y> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> apply(x1, before.apply(x2));
    }

    /**
     * Adapts this function to accept its arguments in a single {@link BinEntry}.
     *
     * @return a unary function that applies this function to the entry components in order
     */
    default Function<BinEntry<X1, X2>, Y> tupled() {
        return entry -> apply(entry.x1(), entry.x2());
    }

    /**
     * Adapts a function of a {@link BinEntry} to separate arguments.
     * Each invocation passes a new entry to the supplied function.
     *
     * @param tupled the function accepting the entry
     * @param <X1>   the first argument type
     * @param <X2>   the second argument type
     * @param <Y>    the result type
     * @return the adapted function
     * @throws NullPointerException if {@code tupled} is null
     * @since 1.0.0
     */
    static <X1, X2, Y> BinFunction<X1, X2, Y> fromTupled(
        Function<? super BinEntry<X1, X2>, ? extends Y> tupled
    ) {
        NullValidation.requireNonNull(tupled);
        return (x1, x2) -> tupled.apply(new BinEntry<>(x1, x2));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    default <V> BinFunction<X1, X2, V> andThen(Function<? super Y, ? extends V> after) {
        NullValidation.requireNonNull(after);
        return (x1, x2) -> after.apply(apply(x1, x2));
    }

    /**
     * Converts nested unary functions into a single binary function.
     *
     * @param curried the curried function
     * @param <X1>    the first argument type
     * @param <X2>    the second argument type
     * @param <Y>     the result type
     * @return the uncurried function
     */
    static <X1, X2, Y> BinFunction<X1, X2, Y> fromCurried(
        Function<? super X1, ? extends Function<? super X2, ? extends Y>> curried) {
        NullValidation.requireNonNull(curried);
        return (x1, x2) -> curried.apply(x1).apply(x2);
    }

    /**
     * Partially applies the first argument to this function.
     *
     * <p>
     * The returned {@link Function} accepts the second argument and produces
     * the final result.
     *
     * @param x1 the first argument to bind
     * @return a function of one argument producing the result
     * @throws NullPointerException if {@code x1} is {@code null}
     */
    default Function<X2, Y> apply(X1 x1) {
        NullValidation.requireNonNull(x1);
        return x2 -> apply(x1, x2);
    }

    /**
     * Returns a new {@code BinFunction} with its argument order reversed.
     *
     * <p>
     * The returned function applies {@code (x2, x1)} to this function
     * as {@code apply(x1, x2)}.
     *
     * @return a reversed-argument binary function
     */
    default BinFunction<X2, X1, Y> reversed() {
        return (x2, x1) -> apply(x1, x2);
    }

    /**
     * Returns the curried form of this binary function.
     *
     * <p>
     * The returned function first accepts {@code X1}, then returns another
     * function that accepts {@code X2} and produces the result.
     *
     * @return a curried representation of this function
     */
    default Function<X1, Function<X2, Y>> curried() {
        return x1 -> x2 -> apply(x1, x2);
    }

    /**
     * Indicates whether this function is memoized.
     *
     * <p>
     * A memoized function caches computation results based on input arguments.
     *
     * @return {@code true} if this function is memoized; {@code false} otherwise
     */
    default boolean isMemorized() {
        return this instanceof Memorized;
    }

    /**
     * Caches non-null results by argument values, including null reference arguments.
     * Failed calls and null results can be retried. Recursive calls to the
     * same memoized function are unsupported.
     *
     * @return a memoized binary function
     * @see Memorized
     */
    default BinFunction<X1, X2, Y> memorized() {
        if (isMemorized()) return this;

        final Map<BinEntry<X1, X2>, Y> cache = new ConcurrentHashMap<>();
        return (BinFunction<X1, X2, Y> & Memorized) (x1, x2) -> {
            final BinEntry<X1, X2> entry = new BinEntry<>(x1, x2);
            return cache.computeIfAbsent(entry, e -> apply(e.x1(), e.x2()));
        };
    }

    /**
     * Returns a binary function that always returns the given constant value.
     *
     * <p>
     * The input arguments are ignored.
     *
     * @param constant the constant value to return
     * @param <X1>     the type of the first argument
     * @param <X2>     the type of the second argument
     * @param <Y>      the type of the result
     * @return a constant binary function
     * @throws NullPointerException if {@code constant} is {@code null}
     */
    static <X1, X2, Y> BinFunction<X1, X2, Y> constant(Y constant) {
        NullValidation.requireNonNull(constant);
        return (x1, x2) -> constant;
    }

    /**
     * Returns the given {@code BinFunction} instance.
     *
     * <p>
     * This method is primarily intended for API symmetry and readability.
     *
     * @param binFunc the binary function
     * @param <X1>    the type of the first argument
     * @param <X2>    the type of the second argument
     * @param <Y>     the type of the result
     * @return the given function
     * @throws NullPointerException if {@code binFunc} is {@code null}
     */
    static <X1, X2, Y> BinFunction<X1, X2, Y> of(BinFunction<X1, X2, Y> binFunc) {
        NullValidation.requireNonNull(binFunc);
        return binFunc;
    }

    /**
     * Returns the same function with narrower input types and a wider result type.
     *
     * @param binFunc the binary function to narrow
     * @param <X1>    the target first argument type
     * @param <X2>    the target second argument type
     * @param <Y>     the target result type
     * @return the given function with the requested types
     * @throws NullPointerException if {@code binFunc} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, Y> BinFunction<X1, X2, Y> narrow(
        BinFunction<? super X1, ? super X2, ? extends Y> binFunc
    ) {
        NullValidation.requireNonNull(binFunc);
        return (BinFunction<X1, X2, Y>) binFunc;
    }
}
