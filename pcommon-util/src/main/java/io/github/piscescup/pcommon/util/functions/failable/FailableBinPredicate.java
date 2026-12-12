package io.github.piscescup.pcommon.util.functions.failable;

import io.github.piscescup.pcommon.util.functions.BinPredicate;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;


/**
 * Represents a predicate (boolean-valued function) of two arguments,
 * potentially throwing an exception.
 * <p>
 * This is a {@link FunctionalInterface} whose functional method is
 * {@link #testOrThrow(Object, Object)}.
 * <p>
 * This interface is similar to {@link java.util.function.BiPredicate},
 * but allows the predicate evaluation to throw a specified exception type.
 *
 * @param <X1> the type of the first argument to the predicate
 * @param <X2> the type of the second argument to the predicate
 * @param <E>  the type of exception that may be thrown by this predicate
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableBinPredicate<X1, X2, E extends Throwable> {

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the transformation to apply to the first argument
     * @param <V> the new first argument type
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
     * @param <V> the new second argument type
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
     *         otherwise {@code false}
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
     *         short-circuiting logical AND of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableBinPredicate<X1, X2, E> and(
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
     *         short-circuiting logical AND of this predicate and the {@code other}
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
     *         short-circuiting logical OR of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailableBinPredicate<X1, X2, E> or(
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
     *         short-circuiting logical OR of this predicate and the {@code other}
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
     * Narrows a {@code FailableBinPredicate} with broader generic bounds to a more
     * specific type.
     * <p>
     * This method performs an unchecked cast and is intended for use in situations
     * where the type safety is guaranteed by the caller.
     *
     * @param predicate the predicate to be narrowed
     * @param <X1> the type of the first argument to the predicate
     * @param <X2> the type of the second argument to the predicate
     * @param <E>  the type of exception that may be thrown by the predicate
     * @return the given predicate, narrowed to the desired generic type
     * @throws NullPointerException if {@code predicate} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, E extends Throwable> FailableBinPredicate<X1, X2, E> narrow(
        FailableBinPredicate<? super X1, ? super X2, ? super E> predicate
    ) {
        NullValidation.requireNonNull(predicate);
        return (FailableBinPredicate<X1, X2, E>) predicate;
    }
}
