package io.github.piscescup.pcommon.function.failable;

import io.github.piscescup.pcommon.function.QuinPredicate;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;


/**
 * Represents a predicate (boolean-valued function) of five arguments,
 * potentially throwing a {@link Throwable} of type {@code E}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose
 * functional method is {@link #testOrThrow(Object, Object, Object, Object, Object)}.
 *
 * <p>Use {@link #and(QuinPredicate)} and {@link #or(QuinPredicate)} for
 * ordinary predicates, or {@link #andTry(FailableQuinPredicate)} and
 * {@link #orTry(FailableQuinPredicate)} for predicates that may throw
 * {@code E}. Also provides per-argument preprocessing
 * ({@link #composeX1(Function)} through {@link #composeX5(Function)}),
 * negation ({@link #negate()}), constant predicates ({@link #always()},
 * {@link #never()}), and variance widening
 * ({@link #narrow(FailableQuinPredicate)}).
 *
 * <p>Short-circuiting, exceptions, and null handling:
 * {@link #testOrThrow(Object, Object, Object, Object, Object)} imposes no null
 * checks of its own. Composition and narrowing methods reject {@code null}
 * arguments with {@link NullPointerException}. In {@code and}/{@code andTry},
 * {@code other} is skipped when this predicate returns {@code false}; in
 * {@code or}/{@code orTry}, {@code other} is skipped when this predicate
 * returns {@code true}. Any exception of type {@code E} (or any unchecked
 * exception) thrown by preprocessing, this predicate, or {@code other}
 * propagates directly without wrapping.
 *
 * <pre>{@code
 * FailableQuinPredicate<Path, Long, Long, Boolean, Boolean, IOException> matches =
 *     (path, min, max, regularOnly, allowEmpty) -> {
 *         if (regularOnly && !Files.isRegularFile(path)) return false;
 *         long size = Files.size(path);
 *         return (allowEmpty && size == 0) || (size >= min && size <= max);
 *     };
 *
 * FailableQuinPredicate<Path, Long, Long, Boolean, Boolean, IOException> guarded =
 *     matches.and((p, min, max, r, e) -> Files.isReadable(p));
 * }</pre>
 *
 * @apiNote {@link #andTry(FailableQuinPredicate)} and
 * {@link #orTry(FailableQuinPredicate)} require the exact same exception type
 * {@code E}. Use {@link #narrow(FailableQuinPredicate)} to widen a predicate
 * with a more specific exception type before composing.
 * @param <X1> the type of the first argument to the predicate
 * @param <X2> the type of the second argument to the predicate
 * @param <X3> the type of the third argument to the predicate
 * @param <X4> the type of the fourth argument to the predicate
 * @param <X5> the type of the fifth argument to the predicate
 * @param <E>  the type of exception that may be thrown by this predicate
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see QuinPredicate
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableQuinPredicate<X1, X2, X3, X4, X5, E extends Throwable> {

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuinPredicate<V, X2, X3, X4, X5, E> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> testOrThrow(before.apply(x1), x2, x3, x4, x5);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuinPredicate<X1, V, X3, X4, X5, E> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> testOrThrow(x1, before.apply(x2), x3, x4, x5);
    }

    /**
     * Transforms the third argument before invoking this predicate.
     *
     * @param before the transformation to apply to the third argument
     * @param <V>    the new third argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuinPredicate<X1, X2, V, X4, X5, E> composeX3(Function<? super V, ? extends X3> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> testOrThrow(x1, x2, before.apply(x3), x4, x5);
    }

    /**
     * Transforms the fourth argument before invoking this predicate.
     *
     * @param before the transformation to apply to the fourth argument
     * @param <V>    the new fourth argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuinPredicate<X1, X2, X3, V, X5, E> composeX4(Function<? super V, ? extends X4> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> testOrThrow(x1, x2, x3, before.apply(x4), x5);
    }

    /**
     * Transforms the fifth argument before invoking this predicate.
     *
     * @param before the transformation to apply to the fifth argument
     * @param <V>    the new fifth argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuinPredicate<X1, X2, X3, X4, V, E> composeX5(Function<? super V, ? extends X5> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> testOrThrow(x1, x2, x3, x4, before.apply(x5));
    }

    /**
     * Evaluates this predicate on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @param x4 the fourth input argument
     * @param x5 the fifth input argument
     * @return {@code true} if the input arguments match the predicate,
     * otherwise {@code false}
     * @throws E if an error occurs during predicate evaluation
     */
    boolean testOrThrow(X1 x1, X2 x2, X3 x3, X4 x4, X5 x5) throws E;

    /**
     * Returns a composed {@code FailableQuinPredicate} that represents a
     * short-circuiting logical AND of this predicate and another.
     * <p>
     * When evaluating the composed predicate, if this predicate is {@code false},
     * then the {@code other} predicate is not evaluated.
     * <p>
     * If evaluation of either predicate throws an exception, it is relayed to
     * the caller of the composed predicate.
     *
     * @param other a predicate that will be logically ANDed with this predicate
     * @return a composed {@code FailableQuinPredicate} that represents the
     * short-circuiting logical AND of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableQuinPredicate<X1, X2, X3, X4, X5, E> andTry(
        FailableQuinPredicate<? super X1, ? super X2, ? super X3, ? super X4, ? super X5, E> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4, x5) ->
            this.testOrThrow(x1, x2, x3, x4, x5)
                && other.testOrThrow(x1, x2, x3, x4, x5);
    }

    /**
     * Combines this predicate with an ordinary predicate using logical AND.
     * If this predicate returns {@code false}, the other predicate is skipped.
     *
     * @param other the non-throwing predicate to evaluate second
     * @return the short-circuiting predicate
     * @throws NullPointerException if {@code other} is null
     * @see #andTry(FailableQuinPredicate)
     */
    default FailableQuinPredicate<X1, X2, X3, X4, X5, E> and(
        QuinPredicate<? super X1, ? super X2, ? super X3, ? super X4, ? super X5> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4, x5) ->
            this.testOrThrow(x1, x2, x3, x4, x5)
                && other.test(x1, x2, x3, x4, x5);
    }

    /**
     * Returns a composed {@code FailableQuinPredicate} that represents a
     * short-circuiting logical OR of this predicate and another.
     * <p>
     * When evaluating the composed predicate, if this predicate is {@code true},
     * then the {@code other} predicate is not evaluated.
     * <p>
     * If evaluation of either predicate throws an exception, it is relayed to
     * the caller of the composed predicate.
     *
     * @param other a predicate that will be logically ORed with this predicate
     * @return a composed {@code FailableQuinPredicate} that represents the
     * short-circuiting logical OR of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableQuinPredicate<X1, X2, X3, X4, X5, E> orTry(
        FailableQuinPredicate<? super X1, ? super X2, ? super X3, ? super X4, ? super X5, E> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4, x5) ->
            this.testOrThrow(x1, x2, x3, x4, x5)
                || other.testOrThrow(x1, x2, x3, x4, x5);
    }

    /**
     * Combines this predicate with an ordinary predicate using logical OR.
     * If this predicate returns {@code true}, the other predicate is skipped.
     *
     * @param other the non-throwing predicate to evaluate second
     * @return the short-circuiting predicate
     * @throws NullPointerException if {@code other} is null
     * @see #orTry(FailableQuinPredicate)
     */
    default FailableQuinPredicate<X1, X2, X3, X4, X5, E> or(
        QuinPredicate<? super X1, ? super X2, ? super X3, ? super X4, ? super X5> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4, x5) ->
            this.testOrThrow(x1, x2, x3, x4, x5)
                || other.test(x1, x2, x3, x4, x5);
    }

    /**
     * Returns a predicate that represents the logical negation of this predicate.
     * <p>
     * If evaluation of this predicate throws an exception, it is relayed to
     * the caller of the negated predicate.
     *
     * @return a predicate that represents the logical negation of this predicate
     */
    default FailableQuinPredicate<X1, X2, X3, X4, X5, E> negate() {
        return (x1, x2, x3, x4, x5) ->
            !testOrThrow(x1, x2, x3, x4, x5);
    }

    /**
     * Returns a {@code FailableQuinPredicate} that always evaluates to {@code true}.
     *
     * @param <X1> the type of the first argument
     * @param <X2> the type of the second argument
     * @param <X3> the type of the third argument
     * @param <X4> the type of the fourth argument
     * @param <X5> the type of the fifth argument
     * @param <E>  the type of exception that may be thrown by the predicate
     * @return a predicate that always returns {@code true}
     */
    @Contract(pure = true)
    static <X1, X2, X3, X4, X5, E extends Throwable>
    @NotNull FailableQuinPredicate<X1, X2, X3, X4, X5, E> always() {
        return (x1, x2, x3, x4, x5) -> true;
    }

    /**
     * Returns a {@code FailableQuinPredicate} that always evaluates to {@code false}.
     *
     * @param <X1> the type of the first argument
     * @param <X2> the type of the second argument
     * @param <X3> the type of the third argument
     * @param <X4> the type of the fourth argument
     * @param <X5> the type of the fifth argument
     * @param <E>  the type of exception that may be thrown by the predicate
     * @return a predicate that always returns {@code false}
     */
    @Contract(pure = true)
    static <X1, X2, X3, X4, X5, E extends Throwable>
    @NotNull FailableQuinPredicate<X1, X2, X3, X4, X5, E> never() {
        return (x1, x2, x3, x4, x5) -> false;
    }

    /**
     * Returns the same predicate with narrower input types and a wider exception type.
     *
     * @param predicate the predicate to be narrowed
     * @param <X1>      the type of the first argument
     * @param <X2>      the type of the second argument
     * @param <X3>      the type of the third argument
     * @param <X4>      the type of the fourth argument
     * @param <X5>      the type of the fifth argument
     * @param <E>       the type of exception that may be thrown by the predicate
     * @return the given predicate with the requested types
     * @throws NullPointerException if {@code predicate} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, X3, X4, X5, E extends Throwable>
    FailableQuinPredicate<X1, X2, X3, X4, X5, E> narrow(
        FailableQuinPredicate<? super X1, ? super X2, ? super X3, ? super X4, ? super X5, ? extends E> predicate
    ) {
        NullValidation.requireNonNull(predicate);
        return (FailableQuinPredicate<X1, X2, X3, X4, X5, E>) predicate;
    }
}
