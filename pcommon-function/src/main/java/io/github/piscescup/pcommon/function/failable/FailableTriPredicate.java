package io.github.piscescup.pcommon.function.failable;

import io.github.piscescup.pcommon.function.TriPredicate;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;


/**
 * Represents a predicate (boolean-valued function) of three arguments,
 * potentially throwing a {@link Throwable} of type {@code E}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose
 * functional method is {@link #testOrThrow(Object, Object, Object)}.
 *
 * <p>Use {@link #and(TriPredicate)} and {@link #or(TriPredicate)} for ordinary
 * predicates, or {@link #andTry(FailableTriPredicate)} and
 * {@link #orTry(FailableTriPredicate)} for predicates that may throw
 * {@code E}. Also provides per-argument preprocessing
 * ({@link #composeX1(Function)}, {@link #composeX2(Function)},
 * {@link #composeX3(Function)}), negation ({@link #negate()}), constant
 * predicates ({@link #always()}, {@link #never()}), and variance widening
 * ({@link #narrow(FailableTriPredicate)}).
 *
 * <p>Short-circuiting, exceptions, and null handling:
 * {@link #testOrThrow(Object, Object, Object)} imposes no null checks of its
 * own. Composition and narrowing methods reject {@code null} arguments with
 * {@link NullPointerException}. In {@code and}/{@code andTry}, {@code other}
 * is skipped when this predicate returns {@code false}; in
 * {@code or}/{@code orTry}, {@code other} is skipped when this predicate
 * returns {@code true}. Any exception of type {@code E} (or any unchecked
 * exception) thrown by preprocessing, this predicate, or {@code other}
 * propagates directly without wrapping.
 *
 * <pre>{@code
 * FailableTriPredicate<Path, Long, Long, IOException> sizeInRange =
 *     (path, min, max) -> {
 *         long size = Files.size(path);
 *         return size >= min && size <= max;
 *     };
 *
 * FailableTriPredicate<Path, Long, Long, IOException> check =
 *     sizeInRange.and((path, min, max) -> Files.isRegularFile(path));
 * boolean ok = check.testOrThrow(Path.of("app.jar"), 1L, 1_000_000L);
 * }</pre>
 *
 * @apiNote {@link #andTry(FailableTriPredicate)} and
 * {@link #orTry(FailableTriPredicate)} require the exact same exception type
 * {@code E}. Use {@link #narrow(FailableTriPredicate)} to widen a predicate
 * with a more specific exception type before composing.
 * @param <X1> the type of the first argument to the predicate
 * @param <X2> the type of the second argument to the predicate
 * @param <X3> the type of the third argument to the predicate
 * @param <E>  the type of exception that may be thrown by this predicate
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see TriPredicate
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableTriPredicate<X1, X2, X3, E extends Throwable> {

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableTriPredicate<V, X2, X3, E> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> testOrThrow(before.apply(x1), x2, x3);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableTriPredicate<X1, V, X3, E> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> testOrThrow(x1, before.apply(x2), x3);
    }

    /**
     * Transforms the third argument before invoking this predicate.
     *
     * @param before the transformation to apply to the third argument
     * @param <V>    the new third argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableTriPredicate<X1, X2, V, E> composeX3(Function<? super V, ? extends X3> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> testOrThrow(x1, x2, before.apply(x3));
    }

    /**
     * Evaluates this predicate on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @return {@code true} if the input arguments match the predicate,
     * otherwise {@code false}
     * @throws E if an error occurs during predicate evaluation
     */
    boolean testOrThrow(X1 x1, X2 x2, X3 x3) throws E;

    /**
     * Returns a composed {@code FailableTriPredicate} that represents a short-circuiting
     * logical AND of this predicate and another.
     * <p>
     * When evaluating the composed predicate, if this predicate is {@code false},
     * then the {@code other} predicate is not evaluated.
     * <p>
     * If evaluation of either predicate throws an exception, it is relayed to
     * the caller of the composed predicate.
     *
     * @param other a predicate that will be logically ANDed with this predicate
     * @return a composed {@code FailableTriPredicate} that represents the
     * short-circuiting logical AND of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableTriPredicate<X1, X2, X3, E> andTry(
        FailableTriPredicate<? super X1, ? super X2, ? super X3, E> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3) -> this.testOrThrow(x1, x2, x3) && other.testOrThrow(x1, x2, x3);
    }

    /**
     * Returns a composed {@code FailableTriPredicate} that represents a short-circuiting
     * logical AND of this predicate and another.
     * <p>
     * When evaluating the composed predicate, if this predicate is {@code false},
     * then the {@code other} predicate is not evaluated.
     * <p>
     * If evaluation of this predicate throws an exception, it is relayed to
     * the caller of the composed predicate.
     *
     * @param other a predicate that will be logically ANDed with this predicate
     * @return a composed {@code FailableTriPredicate} that represents the
     * short-circuiting logical AND of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableTriPredicate<X1, X2, X3, E> and(
        TriPredicate<? super X1, ? super X2, ? super X3> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3) -> this.testOrThrow(x1, x2, x3) && other.test(x1, x2, x3);
    }

    /**
     * Returns a composed {@code FailableTriPredicate} that represents a short-circuiting
     * logical OR of this predicate and another.
     * <p>
     * When evaluating the composed predicate, if this predicate is {@code true},
     * then the {@code other} predicate is not evaluated.
     * <p>
     * If evaluation of either predicate throws an exception, it is relayed to
     * the caller of the composed predicate.
     *
     * @param other a predicate that will be logically ORed with this predicate
     * @return a composed {@code FailableTriPredicate} that represents the
     * short-circuiting logical OR of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableTriPredicate<X1, X2, X3, E> orTry(
        FailableTriPredicate<? super X1, ? super X2, ? super X3, E> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3) -> this.testOrThrow(x1, x2, x3) || other.testOrThrow(x1, x2, x3);
    }

    /**
     * Returns a composed {@code FailableTriPredicate} that represents a short-circuiting
     * logical OR of this predicate and another.
     * <p>
     * When evaluating the composed predicate, if this predicate is {@code true},
     * then the {@code other} predicate is not evaluated.
     * <p>
     * If evaluation of this predicate throws an exception, it is relayed to
     * the caller of the composed predicate.
     *
     * @param other a predicate that will be logically ORed with this predicate
     * @return a composed {@code FailableTriPredicate} that represents the
     * short-circuiting logical OR of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableTriPredicate<X1, X2, X3, E> or(
        TriPredicate<? super X1, ? super X2, ? super X3> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3) -> this.testOrThrow(x1, x2, x3) || other.test(x1, x2, x3);
    }

    /**
     * Returns a predicate that represents the logical negation of this predicate.
     * <p>
     * If evaluation of this predicate throws an exception, it is relayed to
     * the caller of the negated predicate.
     *
     * @return a predicate that represents the logical negation of this predicate
     */
    default FailableTriPredicate<X1, X2, X3, E> negate() {
        return (x1, x2, x3) -> !testOrThrow(x1, x2, x3);
    }

    /**
     * Returns a {@code FailableTriPredicate} that always evaluates to {@code true}.
     *
     * @param <X1> the type of the first argument to the predicate
     * @param <X2> the type of the second argument to the predicate
     * @param <X3> the type of the third argument to the predicate
     * @param <E>  the type of exception that may be thrown by the predicate
     * @return a predicate that always returns {@code true}
     */
    @Contract(pure = true)
    static <X1, X2, X3, E extends Throwable> @NotNull FailableTriPredicate<X1, X2, X3, E> always() {
        return (x1, x2, x3) -> true;
    }

    /**
     * Returns a {@code FailableTriPredicate} that always evaluates to {@code false}.
     *
     * @param <X1> the type of the first argument to the predicate
     * @param <X2> the type of the second argument to the predicate
     * @param <X3> the type of the third argument to the predicate
     * @param <E>  the type of exception that may be thrown by the predicate
     * @return a predicate that always returns {@code false}
     */
    @Contract(pure = true)
    static <X1, X2, X3, E extends Throwable> @NotNull FailableTriPredicate<X1, X2, X3, E> never() {
        return (x1, x2, x3) -> false;
    }

    /**
     * Returns the same predicate with narrower input types and a wider exception type.
     *
     * @param predicate the predicate to be narrowed
     * @param <X1>      the type of the first argument to the predicate
     * @param <X2>      the type of the second argument to the predicate
     * @param <X3>      the type of the third argument to the predicate
     * @param <E>       the type of exception that may be thrown by the predicate
     * @return the given predicate with the requested types
     * @throws NullPointerException if {@code predicate} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, X3, E extends Throwable> FailableTriPredicate<X1, X2, X3, E> narrow(
        FailableTriPredicate<? super X1, ? super X2, ? super X3, ? extends E> predicate
    ) {
        NullValidation.requireNonNull(predicate);
        return (FailableTriPredicate<X1, X2, X3, E>) predicate;
    }
}
