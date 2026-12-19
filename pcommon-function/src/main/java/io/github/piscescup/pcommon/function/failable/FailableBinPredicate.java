package io.github.piscescup.pcommon.function.failable;

import io.github.piscescup.pcommon.function.BinPredicate;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;


/**
 * Represents a predicate (boolean-valued function) of two arguments,
 * potentially throwing a {@link Throwable} of type {@code E}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose
 * functional method is {@link #testOrThrow(Object, Object)}.
 *
 * <p>This interface is similar to {@link java.util.function.BiPredicate} and
 * {@link BinPredicate}, but allows evaluation to throw a specified exception
 * type. Use {@link #and(BinPredicate)} and {@link #or(BinPredicate)} for
 * non-failable predicates, or {@link #andTry(FailableBinPredicate)} and
 * {@link #orTry(FailableBinPredicate)} for predicates that may throw {@code E}.
 *
 * <p>Short-circuiting, exceptions, and null handling:
 * {@link #testOrThrow(Object, Object)} imposes no null checks of its own.
 * Composition and narrowing methods reject {@code null} arguments with
 * {@link NullPointerException}. In {@code and}/{@code andTry}, {@code other}
 * is skipped when this predicate returns {@code false}; in {@code or}/{@code orTry},
 * {@code other} is skipped when this predicate returns {@code true}. Any
 * exception of type {@code E} (or any unchecked exception) thrown by
 * preprocessing, this predicate, or {@code other} propagates directly without
 * wrapping.
 *
 * <pre>{@code
 * FailableBinPredicate<Path, Long, IOException> largerThan =
 *     (path, minBytes) -> Files.size(path) > minBytes;
 *
 * FailableBinPredicate<Path, Long, IOException> check =
 *     largerThan.and((path, min) -> Files.isRegularFile(path));
 * boolean matches = check.testOrThrow(Path.of("app.jar"), 1024L);
 * }</pre>
 *
 * @apiNote {@link #andTry(FailableBinPredicate)} and
 * {@link #orTry(FailableBinPredicate)} require the exact same exception type
 * {@code E}. Use {@link #narrow(FailableBinPredicate)} to widen a predicate
 * with a more specific exception type before composing.
 * @param <X1> the type of the first argument to the predicate
 * @param <X2> the type of the second argument to the predicate
 * @param <E>  the type of exception that may be thrown by this predicate
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see BinPredicate
 * @see java.util.function.BiPredicate
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableBinPredicate<X1, X2, E extends Throwable> {

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableBinPredicate<V, X2, E> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> testOrThrow(before.apply(x1), x2);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableBinPredicate<X1, V, E> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> testOrThrow(x1, before.apply(x2));
    }

    /**
     * Evaluates this predicate on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @return {@code true} if the input arguments match the predicate,
     * otherwise {@code false}
     * @throws E if an error occurs during predicate evaluation
     */
    boolean testOrThrow(X1 x1, X2 x2) throws E;

    /**
     * Returns a composed {@code FailableBinPredicate} that represents a short-circuiting
     * logical AND of this predicate and another.
     * <p>
     * When evaluating the composed predicate, if this predicate is {@code false},
     * then the {@code other} predicate is not evaluated.
     * <p>
     * If evaluation of either predicate throws an exception, it is relayed to
     * the caller of the composed predicate.
     *
     * @param other a predicate that will be logically ANDed with this predicate
     * @return a composed {@code FailableBinPredicate} that represents the
     * short-circuiting logical AND of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableBinPredicate<X1, X2, E> andTry(
        FailableBinPredicate<? super X1, ? super X2, E> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2) -> this.testOrThrow(x1, x2) && other.testOrThrow(x1, x2);
    }

    /**
     * Returns a composed {@code FailableBinPredicate} that represents a short-circuiting
     * logical AND of this predicate and another.
     * <p>
     * When evaluating the composed predicate, if this predicate is {@code false},
     * then the {@code other} predicate is not evaluated.
     * <p>
     * If evaluation of this predicate throws an exception, it is relayed to
     * the caller of the composed predicate.
     *
     * @param other a predicate that will be logically ANDed with this predicate
     * @return a composed {@code FailableBinPredicate} that represents the
     * short-circuiting logical AND of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableBinPredicate<X1, X2, E> and(
        BinPredicate<? super X1, ? super X2> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2) -> this.testOrThrow(x1, x2) && other.test(x1, x2);
    }

    /**
     * Returns a composed {@code FailableBinPredicate} that represents a short-circuiting
     * logical OR of this predicate and another.
     * <p>
     * When evaluating the composed predicate, if this predicate is {@code true},
     * then the {@code other} predicate is not evaluated.
     * <p>
     * If evaluation of either predicate throws an exception, it is relayed to
     * the caller of the composed predicate.
     *
     * @param other a predicate that will be logically ORed with this predicate
     * @return a composed {@code FailableBinPredicate} that represents the
     * short-circuiting logical OR of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableBinPredicate<X1, X2, E> orTry(
        FailableBinPredicate<? super X1, ? super X2, E> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2) -> this.testOrThrow(x1, x2) || other.testOrThrow(x1, x2);
    }

    /**
     * Returns a composed {@code FailableBinPredicate} that represents a short-circuiting
     * logical OR of this predicate and another.
     * <p>
     * When evaluating the composed predicate, if this predicate is {@code true},
     * then the {@code other} predicate is not evaluated.
     * <p>
     * If evaluation of this predicate throws an exception, it is relayed to
     * the caller of the composed predicate.
     *
     * @param other a predicate that will be logically ORed with this predicate
     * @return a composed {@code FailableBinPredicate} that represents the
     * short-circuiting logical OR of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableBinPredicate<X1, X2, E> or(
        BinPredicate<? super X1, ? super X2> other
    ) {
        NullValidation.requireNonNull(other);
        return (x1, x2) -> this.testOrThrow(x1, x2) || other.test(x1, x2);
    }

    /**
     * Returns a predicate that represents the logical negation of this predicate.
     * <p>
     * If evaluation of this predicate throws an exception, it is relayed to
     * the caller of the negated predicate.
     *
     * @return a predicate that represents the logical negation of this predicate
     */
    default FailableBinPredicate<X1, X2, E> negate() {
        return (x1, x2) -> !testOrThrow(x1, x2);
    }

    /**
     * Returns a {@code FailableBinPredicate} that always evaluates to {@code true}.
     *
     * @param <X1> the type of the first argument to the predicate
     * @param <X2> the type of the second argument to the predicate
     * @param <E>  the type of exception that may be thrown by the predicate
     * @return a predicate that always returns {@code true}
     */
    @Contract(pure = true)
    static <X1, X2, E extends Throwable> @NotNull FailableBinPredicate<X1, X2, E> always() {
        return (x1, x2) -> true;
    }

    /**
     * Returns a {@code FailableBinPredicate} that always evaluates to {@code false}.
     *
     * @param <X1> the type of the first argument to the predicate
     * @param <X2> the type of the second argument to the predicate
     * @param <E>  the type of exception that may be thrown by the predicate
     * @return a predicate that always returns {@code false}
     */
    @Contract(pure = true)
    static <X1, X2, E extends Throwable> @NotNull FailableBinPredicate<X1, X2, E> never() {
        return (x1, x2) -> false;
    }

    /**
     * Returns the same predicate with narrower input types and a wider exception type.
     *
     * @param predicate the predicate to be narrowed
     * @param <X1>      the type of the first argument to the predicate
     * @param <X2>      the type of the second argument to the predicate
     * @param <E>       the type of exception that may be thrown by the predicate
     * @return the given predicate with the requested types
     * @throws NullPointerException if {@code predicate} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, E extends Throwable> FailableBinPredicate<X1, X2, E> narrow(
        FailableBinPredicate<? super X1, ? super X2, ? extends E> predicate
    ) {
        NullValidation.requireNonNull(predicate);
        return (FailableBinPredicate<X1, X2, E>) predicate;
    }
}
