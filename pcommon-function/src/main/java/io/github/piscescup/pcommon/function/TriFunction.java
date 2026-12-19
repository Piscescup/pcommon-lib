package io.github.piscescup.pcommon.function;


import io.github.piscescup.pcommon.lang.entry.TriEntry;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;


/**
 * Represents a function that accepts three arguments and produces a result.
 * This is the three-arity specialization of {@link Function}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(Object, Object, Object)}.
 *
 * <p>Provides per-argument preprocessing ({@link #composeX1(Function)},
 * {@link #composeX2(Function)}, {@link #composeX3(Function)}), post-composition
 * ({@link #andThen(Function)}), partial application ({@link #apply(Object)},
 * {@link #apply(Object, Object)}), currying and uncurrying ({@link #curried()},
 * {@link #fromCurried(Function)}), {@link TriEntry} adaptation
 * ({@link #tupled()}, {@link #fromTupled(Function)}), argument reversal ({@link #reversed()}), factories
 * ({@link #constant(Object)}, {@link #of(TriFunction)},
 * {@link #narrow(TriFunction)}), and thread-safe memoization
 * ({@link #memorized()}).
 *
 * <p>Null handling: {@link #apply(Object, Object, Object)} imposes no null
 * checks of its own. Partial application via {@link #apply(Object)} and
 * {@link #apply(Object, Object)} rejects any {@code null} bound argument,
 * {@link #constant(Object)} rejects a {@code null} value, and
 * composition/factory methods reject {@code null} function arguments with
 * {@link NullPointerException}.
 *
 * <p>Memoization: calling {@link #memorized()} wraps this function in a
 * {@link Memorized} instance backed by an unbounded {@link ConcurrentHashMap}
 * keyed by {@link TriEntry}. Null reference arguments are supported as keys,
 * non-null results are cached, and {@code null} results or thrown exceptions
 * leave the key uncached so later calls can retry. Recursive calls to the same
 * memoized instance are unsupported. Calling {@link #memorized()} on an
 * already memoized instance returns {@code this}.
 *
 * <pre>{@code
 * TriFunction<String, String, String, String> format =
 *     (prefix, body, suffix) -> prefix + body + suffix;
 *
 * Function<TriEntry<String, String, String>, String> tupled = format.tupled();
 * String text = tupled.apply(new TriEntry<>("[", "ok", "]")); // "[ok]"
 *
 * BinFunction<String, String, String> bracket = format.apply("[");
 * String same = bracket.apply("ok", "]"); // "[ok]"
 * }</pre>
 *
 * @param <X1> the type of the first argument to the function
 * @param <X2> the type of the second argument to the function
 * @param <X3> the type of the third argument to the function
 * @param <Y>  the type of the result of the function
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Function
 * @see Memorized
 * @see io.github.piscescup.pcommon.function.failable.FailableTriFunction
 * @since 1.0.0
 */
@FunctionalInterface
public interface TriFunction<X1, X2, X3, Y> {

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> TriFunction<V, X2, X3, Y> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> apply(before.apply(x1), x2, x3);
    }

    /**
     * Transforms the second argument before invoking this function.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> TriFunction<X1, V, X3, Y> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> apply(x1, before.apply(x2), x3);
    }

    /**
     * Transforms the third argument before invoking this function.
     *
     * @param before the transformation to apply to the third argument
     * @param <V>    the new third argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> TriFunction<X1, X2, V, Y> composeX3(Function<? super V, ? extends X3> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> apply(x1, x2, before.apply(x3));
    }

    /**
     * Adapts this function to accept its arguments in a single {@link TriEntry}.
     *
     * @return a unary function that applies this function to the entry components in order
     */
    default Function<TriEntry<X1, X2, X3>, Y> tupled() {
        return entry -> apply(entry.x1(), entry.x2(), entry.x3());
    }

    /**
     * Adapts a function of a {@link TriEntry} to separate arguments.
     * Each invocation passes a new entry to the supplied function.
     *
     * @param tupled the function accepting the entry
     * @param <X1>   the first argument type
     * @param <X2>   the second argument type
     * @param <X3>   the third argument type
     * @param <Y>    the result type
     * @return the adapted function
     * @throws NullPointerException if {@code tupled} is null
     * @since 1.0.0
     */
    static <X1, X2, X3, Y> TriFunction<X1, X2, X3, Y> fromTupled(
        Function<? super TriEntry<X1, X2, X3>, ? extends Y> tupled
    ) {
        NullValidation.requireNonNull(tupled);
        return (x1, x2, x3) -> tupled.apply(new TriEntry<>(x1, x2, x3));
    }

    /**
     * Converts nested unary functions into a single ternary function.
     *
     * @param curried the curried function
     * @param <X1>    the first argument type
     * @param <X2>    the second argument type
     * @param <X3>    the third argument type
     * @param <Y>     the result type
     * @return the uncurried function
     */
    static <X1, X2, X3, Y> TriFunction<X1, X2, X3, Y> fromCurried(
        Function<? super X1, ? extends Function<? super X2, ? extends Function<? super X3, ? extends Y>>> curried) {
        NullValidation.requireNonNull(curried);
        return (x1, x2, x3) -> curried.apply(x1).apply(x2).apply(x3);
    }

    /**
     * Applies this function to the given arguments.
     *
     * @param x1 the first function argument
     * @param x2 the second function argument
     * @param x3 the third function argument
     * @return the function result
     */
    Y apply(X1 x1, X2 x2, X3 x3);

    /**
     * Applies this function partially to the first argument, returning a new {@code BiFunction} that takes the remaining two arguments.
     *
     * @param x1 the first function argument
     * @return a new {@code BiFunction} that takes the second and third arguments and applies them along with the first argument to this function
     */
    default BinFunction<X2, X3, Y> apply(X1 x1) {
        NullValidation.requireNonNull(x1);
        return (x2, x3) -> apply(x1, x2, x3);
    }

    /**
     * Applies this function partially to the first two arguments, returning a new {@code Function} that takes the remaining argument.
     *
     * @param x1 the first function argument
     * @param x2 the second function argument
     * @return a new {@code Function} that takes the third argument and applies it along with the first two arguments to this function
     */
    default Function<X3, Y> apply(X1 x1, X2 x2) {
        NullValidation.requireNonNull(x1);
        NullValidation.requireNonNull(x2);
        return (x3) -> apply(x1, x2, x3);
    }

    /**
     * Returns a composed function that first applies this function to
     * its input, and then applies the {@code after} function to the result.
     * If evaluation of either function throws an exception, it is relayed to
     * the caller of the composed function.
     *
     * @param <V>   the type of output of the {@code after} function, and of the
     *              composed function
     * @param after the function to apply after this function is applied
     * @return a composed function that first applies this function and then
     * applies the {@code after} function
     * @throws NullPointerException if {@code after} is {@code null}
     */
    default <V> TriFunction<X1, X2, X3, V> andThen(Function<? super Y, ? extends V> after) {
        NullValidation.requireNonNull(after);
        return (X1 x1, X2 x2, X3 x3) -> after.apply(apply(x1, x2, x3));
    }

    /**
     * Returns a curried version of this function. The returned function takes one argument and returns
     * another function that takes the next argument, and so on, until all arguments have been supplied,
     * at which point the result is computed.
     *
     * @return a function that accepts one argument and returns a function that accepts the next argument,
     * eventually returning the result of applying this function to its arguments
     */
    default Function<X1, Function<X2, Function<X3, Y>>> curried() {
        return (X1 x1) -> (X2 x2) -> (X3 x3) -> this.apply(x1, x2, x3);
    }

    /**
     * Checks if this function is an instance of the {@link Memorized} interface, indicating that
     * it has been memorized and can potentially return cached results for previously computed inputs.
     *
     * @return {@code true} if this function is an instance of {@link Memorized}, {@code false} otherwise
     */
    default boolean isMemorized() {
        return this instanceof Memorized;
    }

    /**
     * Caches non-null results by argument values, including null reference arguments.
     * Failed calls and null results can be retried. Recursive calls to the
     * same memoized function are unsupported.
     *
     * @return a memorized version of this function
     * @see Memorized
     */
    default TriFunction<X1, X2, X3, Y> memorized() {
        if (isMemorized()) return this;
        final Map<TriEntry<X1, X2, X3>, Y> cache = new ConcurrentHashMap<>();
        return (TriFunction<X1, X2, X3, Y> & Memorized) (X1 x1, X2 x2, X3 x3) -> {
            TriEntry<X1, X2, X3> triEntry = new TriEntry<>(x1, x2, x3);
            return cache.computeIfAbsent(triEntry, entry -> this.apply(entry.x1(), entry.x2(), entry.x3()));
        };
    }

    /**
     * Returns a new {@code TriFunction} with the order of the first and third arguments reversed.
     * The returned function will accept three arguments in the order (x3, x2, x1) and
     * apply them to this function as (x1, x2, x3).
     *
     * @return a new {@code TriFunction} with the argument order reversed
     */
    default TriFunction<X3, X2, X1, Y> reversed() {
        return (x3, x2, x1) -> this.apply(x1, x2, x3);
    }

    /**
     * Returns a function which always returns the given constant, regardless of the input arguments.
     *
     * @param <X1>     the type of the first argument to the function
     * @param <X2>     the type of the second argument to the function
     * @param <X3>     the type of the third argument to the function
     * @param <R>      the type of the result of the function
     * @param constant the value to be returned by the resulting function
     * @return a function that accepts three arguments and always returns the specified constant
     * @throws NullPointerException if {@code constant} is {@code null}
     */
    static <X1, X2, X3, R> @NotNull TriFunction<X1, X2, X3, R> constant(R constant) {
        NullValidation.requireNonNull(constant);
        return (X1 x1, X2 x2, X3 x3) -> constant;
    }

    /**
     * Returns the given tri-function directly.
     *
     * @param <X1>    the type of the first argument to the function
     * @param <X2>    the type of the second argument to the function
     * @param <X3>    the type of the third argument to the function
     * @param <R>     the result type of the function
     * @param triFunc the tri-function to return
     * @return the same tri-function that was passed in
     * @throws NullPointerException if {@code triFunc} is {@code null}
     */
    static <X1, X2, X3, R> TriFunction<X1, X2, X3, R> of(TriFunction<X1, X2, X3, R> triFunc) {
        NullValidation.requireNonNull(triFunc);
        return triFunc;
    }

    /**
     * Returns the same function with narrower input types and a wider result type.
     *
     * @param <X1>    the type of the first argument to the function
     * @param <X2>    the type of the second argument to the function
     * @param <X3>    the type of the third argument to the function
     * @param <R>     the result type of the function
     * @param triFunc the function to narrow
     * @return the given function with the requested types
     * @throws NullPointerException if {@code triFunc} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, X3, R> TriFunction<X1, X2, X3, R> narrow(
        TriFunction<? super X1, ? super X2, ? super X3, ? extends R> triFunc
    ) {
        NullValidation.requireNonNull(triFunc);
        return (TriFunction<X1, X2, X3, R>) triFunc;
    }


}
