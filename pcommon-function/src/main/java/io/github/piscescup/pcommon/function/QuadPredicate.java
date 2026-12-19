package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.entry.QuadEntry;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Represents a predicate (boolean-valued function) of four arguments.
 * This is the four-arity specialization of {@link Predicate}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #test(Object, Object, Object, Object)}.
 *
 * <p>Provides per-argument preprocessing ({@link #composeX1(Function)} through
 * {@link #composeX4(Function)}), partial application ({@link #test(Object)},
 * {@link #test(Object, Object)}, {@link #test(Object, Object, Object)}),
 * short-circuiting logical composition ({@link #and(QuadPredicate)},
 * {@link #or(QuadPredicate)}, {@link #negate()}), currying
 * ({@link #curried()}), argument reversal ({@link #reversed()}), constant
 * predicates ({@link #always()}, {@link #never()}), and thread-safe
 * memoization ({@link #memorized()}).
 *
 * <p>Null handling: {@link #test(Object, Object, Object, Object)} imposes no
 * null checks of its own. All partial-application overloads reject any
 * {@code null} bound argument, and composition/narrowing methods
 * ({@link #composeX1(Function)} through {@link #composeX4(Function)},
 * {@link #and(QuadPredicate)}, {@link #or(QuadPredicate)},
 * {@link #narrow(QuadPredicate)}) reject {@code null} arguments with
 * {@link NullPointerException}.
 *
 * <p>Short-circuiting: in {@code p.and(q)}, {@code q} is not evaluated when
 * {@code p} returns {@code false}; in {@code p.or(q)}, {@code q} is not
 * evaluated when {@code p} returns {@code true}. Any exception thrown during
 * evaluation propagates directly to the caller.
 *
 * <p>Memoization: calling {@link #memorized()} wraps this predicate in a
 * {@link Memorized} instance backed by an unbounded {@link ConcurrentHashMap}
 * keyed by {@link QuadEntry}. Null reference arguments are supported as keys.
 * Because {@code test} returns a primitive {@code boolean}, every normal
 * evaluation caches its boxed result; thrown exceptions leave the key uncached
 * so later calls can retry. Recursive calls to the same memoized instance are
 * unsupported. Calling {@link #memorized()} on an already memoized instance
 * returns {@code this}.
 *
 * <pre>{@code
 * QuadPredicate<Integer, Integer, Integer, Integer> inBox =
 *     (x, y, min, max) -> x >= min && x <= max && y >= min && y <= max;
 *
 * Predicate<Integer> ok = inBox.test(2, 3, 0);
 * boolean inside = ok.test(5); // true
 *
 * QuadPredicate<Integer, Integer, Integer, Integer> outside = inBox.negate();
 * boolean out = outside.test(2, 8, 0, 5); // true
 * }</pre>
 *
 * @param <X1> the type of the first argument to the predicate
 * @param <X2> the type of the second argument to the predicate
 * @param <X3> the type of the third argument to the predicate
 * @param <X4> the type of the fourth argument to the predicate
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Predicate
 * @see Memorized
 * @see io.github.piscescup.pcommon.function.failable.FailableQuadPredicate
 * @since 1.0.0
 */
@FunctionalInterface
public interface QuadPredicate<X1, X2, X3, X4> {

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> QuadPredicate<V, X2, X3, X4> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> test(before.apply(x1), x2, x3, x4);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> QuadPredicate<X1, V, X3, X4> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> test(x1, before.apply(x2), x3, x4);
    }

    /**
     * Transforms the third argument before invoking this predicate.
     *
     * @param before the transformation to apply to the third argument
     * @param <V>    the new third argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> QuadPredicate<X1, X2, V, X4> composeX3(Function<? super V, ? extends X3> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> test(x1, x2, before.apply(x3), x4);
    }

    /**
     * Transforms the fourth argument before invoking this predicate.
     *
     * @param before the transformation to apply to the fourth argument
     * @param <V>    the new fourth argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> QuadPredicate<X1, X2, X3, V> composeX4(Function<? super V, ? extends X4> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> test(x1, x2, x3, before.apply(x4));
    }

    /**
     * Evaluates this predicate on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @param x4 the fourth input argument
     * @return {@code true} if the input arguments match the predicate,
     * otherwise {@code false}
     */
    boolean test(X1 x1, X2 x2, X3 x3, X4 x4);

    /**
     * Partially applies the first argument to this predicate.
     *
     * <p>
     * The returned {@link TriPredicate} accepts the remaining three arguments and
     * evaluates this predicate using the bound first argument.
     *
     * @param x1 the first argument to bind
     * @return a tri-predicate of the remaining arguments
     * @throws NullPointerException if {@code x1} is {@code null}
     */
    default TriPredicate<X2, X3, X4> test(X1 x1) {
        NullValidation.requireNonNull(x1);
        return (x2, x3, x4) -> test(x1, x2, x3, x4);
    }

    /**
     * Partially applies the first and second arguments to this predicate.
     *
     * <p>
     * The returned {@link BinPredicate} accepts the remaining two arguments and
     * evaluates this predicate using the bound first and second arguments.
     *
     * @param x1 the first argument to bind
     * @param x2 the second argument to bind
     * @return a binary predicate of the remaining arguments
     * @throws NullPointerException if {@code x1} or {@code x2} is {@code null}
     */
    default BinPredicate<X3, X4> test(X1 x1, X2 x2) {
        NullValidation.requireNonNull(x1);
        NullValidation.requireNonNull(x2);
        return (x3, x4) -> test(x1, x2, x3, x4);
    }

    /**
     * Partially applies the first, second, and third arguments to this predicate.
     *
     * <p>
     * The returned {@link Predicate} accepts the remaining fourth argument and
     * evaluates this predicate using the bound first three arguments.
     *
     * @param x1 the first argument to bind
     * @param x2 the second argument to bind
     * @param x3 the third argument to bind
     * @return a predicate of the remaining argument
     * @throws NullPointerException if {@code x1}, {@code x2}, or {@code x3} is {@code null}
     */
    default Predicate<X4> test(X1 x1, X2 x2, X3 x3) {
        NullValidation.requireNonNull(x1);
        NullValidation.requireNonNull(x2);
        NullValidation.requireNonNull(x3);
        return x4 -> test(x1, x2, x3, x4);
    }


    /**
     * Returns a composed predicate that represents a short-circuiting logical
     * AND of this predicate and another.
     *
     * @param other a predicate that will be logically-ANDed with this predicate
     * @return a composed predicate that represents the short-circuiting logical
     * AND of this predicate and the {@code other} predicate
     * @throws NullPointerException if other is null
     */
    default QuadPredicate<X1, X2, X3, X4> and(QuadPredicate<? super X1, ? super X2, ? super X3, ? super X4> other) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4) -> test(x1, x2, x3, x4) && other.test(x1, x2, x3, x4);
    }

    /**
     * Returns a predicate that represents the logical negation of this predicate.
     *
     * @return a predicate that represents the logical negation of this predicate
     */
    default QuadPredicate<X1, X2, X3, X4> negate() {
        return (x1, x2, x3, x4) -> !test(x1, x2, x3, x4);
    }

    /**
     * Returns a composed predicate that represents a short-circuiting logical
     * OR of this predicate and another.
     *
     * @param other a predicate that will be logically-ORed with this predicate
     * @return a composed predicate that represents the short-circuiting logical
     * OR of this predicate and the {@code other} predicate
     * @throws NullPointerException if other is null
     */
    default QuadPredicate<X1, X2, X3, X4> or(QuadPredicate<? super X1, ? super X2, ? super X3, ? super X4> other) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4) -> test(x1, x2, x3, x4) || other.test(x1, x2, x3, x4);
    }

    /**
     * Transforms this multi-argument predicate into a sequence of single-argument functions.
     * The final function in the chain returns a standard {@link Predicate}.
     *
     * @return the curried version of this predicate
     */
    default Function<X1, Function<X2, Function<X3, Predicate<X4>>>> curried() {
        return x1 -> x2 -> x3 -> x4 -> test(x1, x2, x3, x4);
    }

    /**
     * Returns a new {@code QuadPredicate} that, when tested, will pass the arguments in reverse order to this predicate.
     *
     * @return a new {@code QuadPredicate} with reversed argument order.
     */
    default QuadPredicate<X4, X3, X2, X1> reversed() {
        return (x4, x3, x2, x1) -> test(x1, x2, x3, x4);
    }

    /**
     * Checks if this instance is memorized, meaning it implements the {@link Memorized} interface.
     *
     * @return {@code true} if this instance is an implementation of the {@link Memorized} interface, otherwise {@code false}
     */
    default boolean isMemorized() {
        return this instanceof Memorized;
    }

    /**
     * Returns a memorized version of this predicate. If the predicate is already
     * memorized, it returns the current instance. The returned predicate caches
     * the results of the {@link #test(Object, Object, Object, Object)} method,
     * avoiding redundant calculations for the same set of input arguments.
     *
     * @return a memorized version of this predicate
     */
    default QuadPredicate<X1, X2, X3, X4> memorized() {
        if (isMemorized()) return this;

        final Map<QuadEntry<X1, X2, X3, X4>, Boolean> cache = new ConcurrentHashMap<>();

        return (QuadPredicate<X1, X2, X3, X4> & Memorized) (x1, x2, x3, x4) -> {
            QuadEntry<X1, X2, X3, X4> entry = new QuadEntry<>(x1, x2, x3, x4);
            return cache.computeIfAbsent(entry, e -> this.test(e.x1(), e.x2(), e.x3(), e.x4()));
        };
    }

    /**
     * Returns a quad predicate that always evaluates to {@code true} regardless of the input arguments.
     *
     * @param <X1> the type of the first argument to the predicate
     * @param <X2> the type of the second argument to the predicate
     * @param <X3> the type of the third argument to the predicate
     * @param <X4> the type of the fourth argument to the predicate
     * @return a quad predicate that always returns {@code true}
     */
    @Contract(pure = true)
    static <X1, X2, X3, X4> @NotNull QuadPredicate<X1, X2, X3, X4> always() {
        return (x1, x2, x3, x4) -> true;
    }

    /**
     * Returns a quad predicate that always evaluates to {@code false} regardless of the input arguments.
     *
     * @param <X1> the type of the first argument to the predicate
     * @param <X2> the type of the second argument to the predicate
     * @param <X3> the type of the third argument to the predicate
     * @param <X4> the type of the fourth argument to the predicate
     * @return a quad predicate that always returns {@code false}
     */
    @Contract(pure = true)
    static <X1, X2, X3, X4> @NotNull QuadPredicate<X1, X2, X3, X4> never() {
        return (x1, x2, x3, x4) -> false;
    }

    /**
     * Narrows the given quad predicate to a specific type.
     *
     * @param <X1>          the type of the first argument to the predicate
     * @param <X2>          the type of the second argument to the predicate
     * @param <X3>          the type of the third argument to the predicate
     * @param <X4>          the type of the fourth argument to the predicate
     * @param quadPredicate the quad predicate to narrow
     * @return a quad predicate narrowed to the specified types
     * @throws NullPointerException if the provided quad predicate is null
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, X3, X4> QuadPredicate<X1, X2, X3, X4> narrow(QuadPredicate<? super X1, ? super X2, ? super X3, ? super X4> quadPredicate) {
        NullValidation.requireNonNull(quadPredicate);
        return (QuadPredicate<X1, X2, X3, X4>) quadPredicate;
    }
}
