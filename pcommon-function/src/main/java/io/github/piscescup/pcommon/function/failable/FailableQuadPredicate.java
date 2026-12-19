package io.github.piscescup.pcommon.function.failable;

import io.github.piscescup.pcommon.function.QuadPredicate;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;

/**
 * Represents a four-argument predicate (boolean-valued function) that may
 * throw a {@link Throwable} of type {@code E}.
 * Its non-throwing counterpart is {@link QuadPredicate}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #testOrThrow(Object, Object, Object, Object)}.
 *
 * <p>Use {@link #and(QuadPredicate)} and {@link #or(QuadPredicate)} for
 * ordinary predicates, or {@link #andTry(FailableQuadPredicate)} and
 * {@link #orTry(FailableQuadPredicate)} for predicates that may throw
 * {@code E}. Also provides per-argument preprocessing
 * ({@link #composeX1(Function)} through {@link #composeX4(Function)}),
 * negation ({@link #negate()}), constant predicates ({@link #always()},
 * {@link #never()}), and variance widening
 * ({@link #narrow(FailableQuadPredicate)}).
 *
 * <p>Short-circuiting, exceptions, and null handling:
 * {@link #testOrThrow(Object, Object, Object, Object)} imposes no null checks
 * of its own. Composition and narrowing methods reject {@code null} arguments
 * with {@link NullPointerException}. In {@code and}/{@code andTry},
 * {@code other} is skipped when this predicate returns {@code false}; in
 * {@code or}/{@code orTry}, {@code other} is skipped when this predicate
 * returns {@code true}. Any exception of type {@code E} (or any unchecked
 * exception) thrown by preprocessing, this predicate, or {@code other}
 * propagates directly without wrapping.
 *
 * <pre>{@code
 * FailableQuadPredicate<Path, Long, Long, Boolean, IOException> withinSize =
 *     (path, min, max, allowMissing) -> {
 *         if (!Files.exists(path)) return allowMissing;
 *         long size = Files.size(path);
 *         return size >= min && size <= max;
 *     };
 *
 * boolean ok = withinSize.testOrThrow(Path.of("app.jar"), 1L, 1_000_000L, false);
 * }</pre>
 *
 * @apiNote {@link #andTry(FailableQuadPredicate)} and
 * {@link #orTry(FailableQuadPredicate)} require the exact same exception type
 * {@code E}. Use {@link #narrow(FailableQuadPredicate)} to widen a predicate
 * with a more specific exception type before composing.
 * @param <X1> the type of the first argument to the predicate
 * @param <X2> the type of the second argument to the predicate
 * @param <X3> the type of the third argument to the predicate
 * @param <X4> the type of the fourth argument to the predicate
 * @param <E>  the throwable type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see QuadPredicate
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableQuadPredicate<X1, X2, X3, X4, E extends Throwable> {

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuadPredicate<V, X2, X3, X4, E> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> testOrThrow(before.apply(x1), x2, x3, x4);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuadPredicate<X1, V, X3, X4, E> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> testOrThrow(x1, before.apply(x2), x3, x4);
    }

    /**
     * Transforms the third argument before invoking this predicate.
     *
     * @param before the transformation to apply to the third argument
     * @param <V>    the new third argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuadPredicate<X1, X2, V, X4, E> composeX3(Function<? super V, ? extends X3> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> testOrThrow(x1, x2, before.apply(x3), x4);
    }

    /**
     * Transforms the fourth argument before invoking this predicate.
     *
     * @param before the transformation to apply to the fourth argument
     * @param <V>    the new fourth argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuadPredicate<X1, X2, X3, V, E> composeX4(Function<? super V, ? extends X4> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> testOrThrow(x1, x2, x3, before.apply(x4));
    }

    /**
     * Evaluates this predicate on the given arguments, possibly throwing an exception.
     *
     * @param x1 the first input
     * @param x2 the second input
     * @param x3 the third input
     * @param x4 the fourth input
     * @return {@code true} if the inputs match the predicate, otherwise {@code false}
     * @throws E if the predicate evaluation fails
     */
    boolean testOrThrow(X1 x1, X2 x2, X3 x3, X4 x4) throws E;

    /**
     * Returns a composed {@code FailableQuadPredicate} that represents a short-circuiting logical AND
     * of this predicate and the {@code other} predicate.
     *
     * <p>If this predicate evaluates to {@code false}, {@code other} is not evaluated.
     *
     * @param other the other failable predicate to combine with
     * @return a composed predicate that represents {@code this && other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableQuadPredicate<X1, X2, X3, X4, E> andTry(
        FailableQuadPredicate<? super X1, ? super X2, ? super X3, ? super X4, E> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4) -> this.testOrThrow(x1, x2, x3, x4) && other.testOrThrow(x1, x2, x3, x4);
    }

    /**
     * Returns a composed {@code FailableQuadPredicate} that represents a short-circuiting logical AND
     * of this predicate and the {@code other} non-throwing predicate.
     *
     * <p>If this predicate evaluates to {@code false}, {@code other} is not evaluated.
     *
     * @param other the other predicate to combine with
     * @return a composed predicate that represents {@code this && other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableQuadPredicate<X1, X2, X3, X4, E> and(
        QuadPredicate<? super X1, ? super X2, ? super X3, ? super X4> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4) -> this.testOrThrow(x1, x2, x3, x4) && other.test(x1, x2, x3, x4);
    }

    /**
     * Returns a composed {@code FailableQuadPredicate} that represents a short-circuiting logical OR
     * of this predicate and the {@code other} predicate.
     *
     * <p>If this predicate evaluates to {@code true}, {@code other} is not evaluated.
     *
     * @param other the other failable predicate to combine with
     * @return a composed predicate that represents {@code this || other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableQuadPredicate<X1, X2, X3, X4, E> orTry(
        FailableQuadPredicate<? super X1, ? super X2, ? super X3, ? super X4, E> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4) -> this.testOrThrow(x1, x2, x3, x4) || other.testOrThrow(x1, x2, x3, x4);
    }

    /**
     * Returns a composed {@code FailableQuadPredicate} that represents a short-circuiting logical OR
     * of this predicate and the {@code other} non-throwing predicate.
     *
     * <p>If this predicate evaluates to {@code true}, {@code other} is not evaluated.
     *
     * @param other the other predicate to combine with
     * @return a composed predicate that represents {@code this || other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableQuadPredicate<X1, X2, X3, X4, E> or(
        QuadPredicate<? super X1, ? super X2, ? super X3, ? super X4> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4) -> this.testOrThrow(x1, x2, x3, x4) || other.test(x1, x2, x3, x4);
    }

    /**
     * Returns a predicate that represents the logical negation of this predicate.
     *
     * @return a predicate that represents {@code !this}
     */
    default FailableQuadPredicate<X1, X2, X3, X4, E> negate() {
        return (x1, x2, x3, x4) -> !testOrThrow(x1, x2, x3, x4);
    }

    /**
     * Returns a predicate that always evaluates to {@code true}.
     *
     * @param <X1> the type of the first argument
     * @param <X2> the type of the second argument
     * @param <X3> the type of the third argument
     * @param <X4> the type of the fourth argument
     * @param <E>  the throwable type
     * @return a predicate that always returns {@code true}
     */
    @Contract(pure = true)
    static <X1, X2, X3, X4, E extends Throwable> @NotNull FailableQuadPredicate<X1, X2, X3, X4, E> always() {
        return (x1, x2, x3, x4) -> true;
    }

    /**
     * Returns a predicate that always evaluates to {@code false}.
     *
     * @param <X1> the type of the first argument
     * @param <X2> the type of the second argument
     * @param <X3> the type of the third argument
     * @param <X4> the type of the fourth argument
     * @param <E>  the throwable type
     * @return a predicate that always returns {@code false}
     */
    @Contract(pure = true)
    static <X1, X2, X3, X4, E extends Throwable> @NotNull FailableQuadPredicate<X1, X2, X3, X4, E> never() {
        return (x1, x2, x3, x4) -> false;
    }

    /**
     * Returns the same predicate with narrower input types and a wider exception type.
     *
     * @param predicate the predicate to narrow
     * @param <X1>      the type of the first argument
     * @param <X2>      the type of the second argument
     * @param <X3>      the type of the third argument
     * @param <X4>      the type of the fourth argument
     * @param <E>       the throwable type
     * @return the given predicate with the requested types
     * @throws NullPointerException if {@code predicate} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, X3, X4, E extends Throwable> FailableQuadPredicate<X1, X2, X3, X4, E> narrow(
        FailableQuadPredicate<? super X1, ? super X2, ? super X3, ? super X4, ? extends E> predicate
    ) {
        NullValidation.requireNonNull(predicate);
        return (FailableQuadPredicate<X1, X2, X3, X4, E>) predicate;
    }
}
