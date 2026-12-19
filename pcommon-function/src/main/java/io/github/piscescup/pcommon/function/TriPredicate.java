package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.entry.TriEntry;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Represents a predicate (boolean-valued function) of three arguments.
 * This is the three-arity specialization of {@link Predicate}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #test(Object, Object, Object)}.
 *
 * <p>Provides per-argument preprocessing ({@link #composeX1(Function)},
 * {@link #composeX2(Function)}, {@link #composeX3(Function)}), partial
 * application ({@link #test(Object)}, {@link #test(Object, Object)}),
 * short-circuiting logical composition ({@link #and(TriPredicate)},
 * {@link #or(TriPredicate)}, {@link #negate()}), currying
 * ({@link #curried()}), argument reversal ({@link #reversed()}), constant and
 * helper factories ({@link #always()}, {@link #never()},
 * {@link #of(TriPredicate)}, {@link #narrow(TriPredicate)}), and thread-safe
 * memoization ({@link #memorized()}).
 *
 * <p>Null handling: {@link #test(Object, Object, Object)} imposes no null
 * checks of its own. Partial application via {@link #test(Object)} and
 * {@link #test(Object, Object)} rejects any {@code null} bound argument, and
 * composition/factory methods reject {@code null} arguments with
 * {@link NullPointerException}.
 *
 * <p>Short-circuiting: in {@code p.and(q)}, {@code q} is not evaluated when
 * {@code p} returns {@code false}; in {@code p.or(q)}, {@code q} is not
 * evaluated when {@code p} returns {@code true}. Any exception thrown during
 * evaluation propagates directly to the caller.
 *
 * <p>Memoization: calling {@link #memorized()} wraps this predicate in a
 * {@link Memorized} instance backed by an unbounded {@link ConcurrentHashMap}
 * keyed by {@link TriEntry}. Null reference arguments are supported as keys.
 * Because {@code test} returns a primitive {@code boolean}, every normal
 * evaluation caches its boxed result; thrown exceptions leave the key uncached
 * so later calls can retry. Recursive calls to the same memoized instance are
 * unsupported. Calling {@link #memorized()} on an already memoized instance
 * returns {@code this}.
 *
 * <pre>{@code
 * TriPredicate<Integer, Integer, Integer> inRange =
 *     (value, min, max) -> value >= min && value <= max;
 *
 * BinPredicate<Integer, Integer> fiveIn = inRange.test(5);
 * boolean ok = fiveIn.test(1, 10); // true
 *
 * TriPredicate<Integer, Integer, Integer> outOfRange = inRange.negate();
 * boolean out = outOfRange.memorized().test(12, 1, 10); // true
 * }</pre>
 *
 * @param <X1> the type of the first argument to the predicate
 * @param <X2> the type of the second argument to the predicate
 * @param <X3> the type of the third argument to the predicate
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Predicate
 * @see Memorized
 * @see io.github.piscescup.pcommon.function.failable.FailableTriPredicate
 * @since 1.0.0
 */
@FunctionalInterface
public interface TriPredicate<X1, X2, X3> {

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> TriPredicate<V, X2, X3> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> test(before.apply(x1), x2, x3);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> TriPredicate<X1, V, X3> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> test(x1, before.apply(x2), x3);
    }

    /**
     * Transforms the third argument before invoking this predicate.
     *
     * @param before the transformation to apply to the third argument
     * @param <V>    the new third argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> TriPredicate<X1, X2, V> composeX3(Function<? super V, ? extends X3> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> test(x1, x2, before.apply(x3));
    }

    /**
     * Evaluates this predicate on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @return {@code true} if the input arguments match the predicate,
     * otherwise {@code false}
     */
    boolean test(X1 x1, X2 x2, X3 x3);

    /**
     * Partially applies the first argument to this predicate.
     *
     * <p>
     * The returned {@link BinPredicate} accepts the remaining two arguments and
     * evaluates this predicate using the bound first argument.
     *
     * @param x1 the first argument to bind
     * @return a binary predicate of the remaining arguments
     * @throws NullPointerException if {@code x1} is {@code null}
     */
    default BinPredicate<X2, X3> test(X1 x1) {
        NullValidation.requireNonNull(x1);
        return (x2, x3) -> test(x1, x2, x3);
    }

    /**
     * Partially applies the first and second arguments to this predicate.
     *
     * <p>
     * The returned {@link Predicate} accepts the remaining third argument and
     * evaluates this predicate using the bound first and second arguments.
     *
     * @param x1 the first argument to bind
     * @param x2 the second argument to bind
     * @return a predicate of the remaining argument
     * @throws NullPointerException if {@code x1} or {@code x2} is {@code null}
     */
    default Predicate<X3> test(X1 x1, X2 x2) {
        NullValidation.requireNonNull(x1);
        NullValidation.requireNonNull(x2);
        return x3 -> test(x1, x2, x3);
    }


    /**
     * Returns a composed predicate that represents a short-circuiting logical
     * AND of this predicate and another.
     *
     * @param other a predicate that will be logically-ANDed with this predicate
     * @return a composed predicate that represents the short-circuiting logical
     * AND of this predicate and the {@code other} predicate
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default TriPredicate<X1, X2, X3> and(TriPredicate<? super X1, ? super X2, ? super X3> other) {
        NullValidation.requireNonNull(other);
        return (X1 x1, X2 x2, X3 x3) -> test(x1, x2, x3) && other.test(x1, x2, x3);
    }

    /**
     * Returns a predicate that represents the logical negation of this predicate.
     *
     * @return a predicate that represents the logical negation of this predicate
     */
    default TriPredicate<X1, X2, X3> negate() {
        return (X1 x1, X2 x2, X3 x3) -> !test(x1, x2, x3);
    }

    /**
     * Returns a composed predicate that represents a short-circuiting logical
     * OR of this predicate and another.
     *
     * @param other a predicate that will be logically-ORed with this predicate
     * @return a composed predicate that represents the short-circuiting logical
     * OR of this predicate and the {@code other} predicate
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default TriPredicate<X1, X2, X3> or(TriPredicate<? super X1, ? super X2, ? super X3> other) {
        NullValidation.requireNonNull(other);
        return (X1 x1, X2 x2, X3 x3) -> test(x1, x2, x3) || other.test(x1, x2, x3);
    }

    /**
     * Returns a curried version of this predicate. The returned function takes one argument and returns
     * another function that takes the second argument, which in turn returns a predicate that takes the
     * third argument.
     *
     * @return a function that represents a curried version of this predicate
     */
    default Function<X1, Function<X2, Predicate<X3>>> curried() {
        return x1 -> x2 -> x3 -> test(x1, x2, x3);
    }

    /**
     * Returns a predicate that tests the arguments in reverse order.
     *
     * @return a new {@code TriPredicate} that evaluates this predicate with the
     * arguments in reverse order, i.e., the first argument becomes the third,
     * the second becomes the second, and the third becomes the first.
     */
    default TriPredicate<X3, X2, X1> reversed() {
        return (x3, x2, x1) -> this.test(x1, x2, x3);
    }

    /**
     * Checks if this predicate is an instance of the {@link Memorized} interface.
     *
     * @return {@code true} if this predicate is memorized, otherwise {@code false}
     */
    default boolean isMemorized() {
        return this instanceof Memorized;
    }

    /**
     * Returns a memorized version of this predicate. If the predicate is already
     * memorized, it returns the current instance. Otherwise, it creates a new
     * memorized predicate that caches the results of the predicate's evaluation.
     *
     * @return a memorized version of this {@code TriPredicate}
     */
    default TriPredicate<X1, X2, X3> memorized() {
        if (isMemorized()) return this;
        final Map<TriEntry<X1, X2, X3>, Boolean> cache = new ConcurrentHashMap<>();
        return (TriPredicate<X1, X2, X3> & Memorized) (X1 x1, X2 x2, X3 x3) -> {
            TriEntry<X1, X2, X3> triEntry = new TriEntry<>(x1, x2, x3);
            return cache.computeIfAbsent(triEntry, entry -> this.test(entry.x1(), entry.x2(), entry.x3()));
        };
    }

    /**
     * Returns a {@code TriPredicate} that always evaluates to {@code true} regardless of the input arguments.
     *
     * @param <X1> the type of the first argument to the predicate
     * @param <X2> the type of the second argument to the predicate
     * @param <X3> the type of the third argument to the predicate
     * @return a {@code TriPredicate} that always returns {@code true}
     */
    @Contract(pure = true)
    static <X1, X2, X3> @NotNull TriPredicate<X1, X2, X3> always() {
        return (X1 x1, X2 x2, X3 x3) -> true;
    }

    /**
     * Returns a {@code TriPredicate} that always evaluates to {@code false} regardless of the input arguments.
     *
     * @param <X1> the type of the first argument to the predicate
     * @param <X2> the type of the second argument to the predicate
     * @param <X3> the type of the third argument to the predicate
     * @return a {@code TriPredicate} that always returns {@code false}
     */
    @Contract(pure = true)
    static <X1, X2, X3> @NotNull TriPredicate<X1, X2, X3> never() {
        return (X1 x1, X2 x2, X3 x3) -> false;
    }

    /**
     * Returns a {@code TriPredicate} that is ensured to be non-null.
     *
     * @param <X1>         the type of the first argument to the predicate
     * @param <X2>         the type of the second argument to the predicate
     * @param <X3>         the type of the third argument to the predicate
     * @param triPredicate the predicate to ensure non-null
     * @return the non-null {@code TriPredicate}
     * @throws NullPointerException if the provided {@code triPredicate} is {@code null}
     */
    static <X1, X2, X3> TriPredicate<X1, X2, X3> of(TriPredicate<X1, X2, X3> triPredicate) {
        NullValidation.requireNonNull(triPredicate);
        return triPredicate;
    }

    /**
     * Narrows the given tri-predicate to the specified type parameters.
     *
     * @param <X1>         the type of the first argument to the predicate
     * @param <X2>         the type of the second argument to the predicate
     * @param <X3>         the type of the third argument to the predicate
     * @param triPredicate the tri-predicate to narrow
     * @return a narrowed {@code TriPredicate} with the specified type parameters
     * @throws NullPointerException if the provided {@code triPredicate} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, X3> TriPredicate<X1, X2, X3> narrow(TriPredicate<? super X1, ? super X2, ? super X3> triPredicate) {
        NullValidation.requireNonNull(triPredicate);
        return (TriPredicate<X1, X2, X3>) triPredicate;
    }
}
