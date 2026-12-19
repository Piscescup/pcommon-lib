package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.entry.BinEntry;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Represents a predicate (boolean-valued function) of two arguments.  This is
 * the two-arity specialization of {@link Predicate}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #test(Object, Object)}.
 *
 * <p>This interface extends {@link BiPredicate} with per-argument
 * preprocessing ({@link #composeX1(Function)}, {@link #composeX2(Function)}),
 * partial application ({@link #test(Object)}), argument reversal
 * ({@link #reversed()}), currying ({@link #curried()}), constant predicates
 * ({@link #always()}, {@link #never()}), and thread-safe memoization
 * ({@link #memorized()}).
 *
 * <p>Null handling: {@link #test(Object, Object)} imposes no null checks of
 * its own. Partial application via {@link #test(Object)} rejects a
 * {@code null} bound argument, and {@link #composeX1(Function)},
 * {@link #composeX2(Function)}, and {@link #narrow(BinPredicate)} reject
 * {@code null} function arguments with {@link NullPointerException}.
 *
 * <p>Memoization: calling {@link #memorized()} wraps this predicate in a
 * {@link Memorized} instance backed by an unbounded {@link ConcurrentHashMap}
 * keyed by {@link BinEntry}. Null reference arguments are supported as keys.
 * Because {@code test} returns a primitive {@code boolean}, every normal
 * evaluation caches its boxed result; thrown exceptions leave the key uncached
 * so later calls can retry. Recursive calls to the same memoized instance are
 * unsupported. Calling {@link #memorized()} on an already memoized instance
 * returns {@code this}.
 *
 * <pre>{@code
 * BinPredicate<String, Integer> longerThan = (s, n) -> s.length() > n;
 * Predicate<Integer> helloLongerThan = longerThan.test("hello");
 * boolean ok = helloLongerThan.test(3); // true
 *
 * BinPredicate<Integer, String> swapped = longerThan.reversed();
 * boolean same = swapped.memorized().test(3, "hello"); // true
 * }</pre>
 *
 * @apiNote {@link #and(BiPredicate)}, {@link #or(BiPredicate)}, and
 * {@link #negate()} are inherited from {@link BiPredicate} and return
 * {@link BiPredicate}, not {@code BinPredicate}.
 * @param <X1> the type of the first argument to the predicate
 * @param <X2> the type of the second argument the predicate
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see BiPredicate
 * @see Memorized
 * @see io.github.piscescup.pcommon.function.failable.FailableBinPredicate
 * @since 1.0.0
 */
@FunctionalInterface
public interface BinPredicate<X1, X2> extends BiPredicate<X1, X2> {

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> BinPredicate<V, X2> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> test(before.apply(x1), x2);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> BinPredicate<X1, V> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> test(x1, before.apply(x2));
    }

    /**
     * Partially applies the first argument to this predicate.
     *
     * <p>
     * The returned {@link Predicate} accepts the second argument and evaluates
     * this predicate using the bound first argument.
     *
     * @param x1 the first argument to bind
     * @return a predicate of one argument
     * @throws NullPointerException if {@code x1} is {@code null}
     */
    default Predicate<X2> test(X1 x1) {
        NullValidation.requireNonNull(x1);
        return x2 -> test(x1, x2);
    }

    /**
     * Returns a new {@code BinPredicate} with its argument order reversed.
     *
     * <p>
     * The returned predicate evaluates {@code test(x1, x2)} as
     * {@code test(x2, x1)}.
     *
     * @return a predicate with reversed argument order
     */
    default BinPredicate<X2, X1> reversed() {
        return (x2, x1) -> test(x1, x2);
    }

    /**
     * Returns the curried form of this predicate.
     *
     * <p>
     * The returned function first accepts the first argument and then returns
     * a {@link Predicate} that accepts the second argument.
     *
     * @return a curried representation of this predicate
     */
    default Function<X1, Predicate<X2>> curried() {
        return x1 -> x2 -> test(x1, x2);
    }

    /**
     * Indicates whether this predicate is memoized.
     *
     * @return {@code true} if this predicate is memoized; {@code false} otherwise
     */
    default boolean isMemorized() {
        return this instanceof Memorized;
    }

    /**
     * Returns a memoized version of this predicate.
     *
     * @return a memoized binary predicate
     */
    default BinPredicate<X1, X2> memorized() {
        if (isMemorized()) return this;

        final Map<BinEntry<X1, X2>, Boolean> cache = new ConcurrentHashMap<>();

        return (BinPredicate<X1, X2> & Memorized) (x1, x2) -> {
            final BinEntry<X1, X2> entry = new BinEntry<>(x1, x2);
            return cache.computeIfAbsent(entry, e -> test(e.x1(), e.x2()));
        };
    }

    /**
     * Returns a predicate that always evaluates to {@code true}.
     *
     * @param <X1> the type of the first argument
     * @param <X2> the type of the second argument
     * @return a predicate that always returns {@code true}
     */
    static <X1, X2> BinPredicate<X1, X2> always() {
        return (x1, x2) -> true;
    }

    /**
     * Returns a predicate that always evaluates to {@code false}.
     *
     * @param <X1> the type of the first argument
     * @param <X2> the type of the second argument
     * @return a predicate that always returns {@code false}
     */
    static <X1, X2> BinPredicate<X1, X2> never() {
        return (x1, x2) -> false;
    }

    /**
     * Narrows the given binary predicate to a specific type.
     *
     * @param <X1>         the type of the first argument
     * @param <X2>         the type of the second argument
     * @param binPredicate the binary predicate to narrow, must not be {@code null}
     * @return a narrowed version of the binary predicate
     * @throws NullPointerException if the provided binary predicate is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2> BinPredicate<X1, X2> narrow(BinPredicate<? super X1, ? super X2> binPredicate) {
        NullValidation.requireNonNull(binPredicate);
        return (BinPredicate<X1, X2>) binPredicate;
    }
}
