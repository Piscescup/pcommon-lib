package io.github.piscescup.pcommon.function.failable;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Represents a predicate (boolean-valued function) of one argument,
 * potentially throwing a {@link Throwable} of type {@code E}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose
 * functional method is {@link #testOrThrow(Object)}.
 *
 * <p>This interface is similar to {@link Predicate}, but allows evaluation to
 * throw a specified exception type. Use {@link #and(Predicate)} and
 * {@link #or(Predicate)} for ordinary predicates, or
 * {@link #andTry(FailablePredicate)} and {@link #orTry(FailablePredicate)} for
 * predicates that may throw {@code E}. Also provides input preprocessing
 * ({@link #compose(Function)}), negation ({@link #negate()}), constant
 * predicates ({@link #always()}, {@link #never()}), and variance widening
 * ({@link #narrow(FailablePredicate)}).
 *
 * <p>Short-circuiting, exceptions, and null handling:
 * {@link #testOrThrow(Object)} imposes no null checks of its own. Composition
 * and narrowing methods reject {@code null} arguments with
 * {@link NullPointerException}. In {@code and}/{@code andTry}, {@code other}
 * is skipped when this predicate returns {@code false}; in {@code or}/{@code orTry},
 * {@code other} is skipped when this predicate returns {@code true}. Any
 * exception of type {@code E} (or any unchecked exception) thrown by
 * preprocessing, this predicate, or {@code other} propagates directly without
 * wrapping.
 *
 * <pre>{@code
 * FailablePredicate<Path, IOException> nonEmpty =
 *     path -> Files.size(path) > 0;
 *
 * FailablePredicate<String, IOException> nonEmptyFile =
 *     nonEmpty.compose(Path::of).and(path -> Files.isRegularFile(path));
 * boolean ok = nonEmptyFile.testOrThrow("notes.txt");
 * }</pre>
 *
 * @apiNote {@link #andTry(FailablePredicate)} and
 * {@link #orTry(FailablePredicate)} require the exact same exception type
 * {@code E}. Use {@link #narrow(FailablePredicate)} to widen a predicate with
 * a more specific exception type before composing.
 * @param <X> the type of the input to the predicate
 * @param <E> the type of exception that may be thrown by this predicate
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Predicate
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailablePredicate<X, E extends Throwable> {

    /**
     * Evaluates this predicate on the given argument.
     *
     * @param x the input argument
     * @return {@code true} if the input argument matches the predicate,
     * otherwise {@code false}
     * @throws E if an error occurs during predicate evaluation
     */
    boolean testOrThrow(X x) throws E;

    /**
     * Transforms the input before evaluating this predicate. Exceptions from either
     * step propagate to the caller.
     *
     * @param before the transformation to apply to the input
     * @param <V>    the new input type
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailablePredicate<V, E> compose(Function<? super V, ? extends X> before) {
        NullValidation.requireNonNull(before);
        return value -> testOrThrow(before.apply(value));
    }

    /**
     * Returns a composed {@code FailablePredicate} that represents a short-circuiting
     * logical AND of this predicate and another.
     * <p>
     * When evaluating the composed predicate, if this predicate is {@code false},
     * then the {@code other} predicate is not evaluated.
     * <p>
     * If evaluation of either predicate throws an exception, it is relayed to
     * the caller of the composed predicate.
     *
     * @param other a predicate that will be logically ANDed with this predicate
     * @return a composed {@code FailablePredicate} that represents the
     * short-circuiting logical AND of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailablePredicate<X, E> andTry(
        FailablePredicate<? super X, E> other
    ) {
        NullValidation.requireNonNull(other);
        return x -> this.testOrThrow(x) && other.testOrThrow(x);
    }

    /**
     * Returns a composed {@code FailablePredicate} that represents a short-circuiting
     * logical AND of this predicate and another.
     * <p>
     * When evaluating the composed predicate, if this predicate is {@code false},
     * then the {@code other} predicate is not evaluated.
     * <p>
     * If evaluation of either predicate throws an exception, it is relayed to
     * the caller of the composed predicate.
     *
     * @param other a predicate that will be logically ANDed with this predicate
     * @return a composed {@code FailablePredicate} that represents the
     * short-circuiting logical AND of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailablePredicate<X, E> and(
        Predicate<? super X> other
    ) {
        NullValidation.requireNonNull(other);
        return x -> this.testOrThrow(x) && other.test(x);
    }

    /**
     * Returns a composed {@code FailablePredicate} that represents a short-circuiting
     * logical OR of this predicate and another.
     * <p>
     * When evaluating the composed predicate, if this predicate is {@code true},
     * then the {@code other} predicate is not evaluated.
     * <p>
     * If evaluation of either predicate throws an exception, it is relayed to
     * the caller of the composed predicate.
     *
     * @param other a predicate that will be logically ORed with this predicate
     * @return a composed {@code FailablePredicate} that represents the
     * short-circuiting logical OR of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailablePredicate<X, E> orTry(
        FailablePredicate<? super X, E> other
    ) {
        NullValidation.requireNonNull(other);
        return x -> this.testOrThrow(x) || other.testOrThrow(x);
    }

    /**
     * Returns a composed {@code FailablePredicate} that represents a short-circuiting
     * logical OR of this predicate and another.
     * <p>
     * When evaluating the composed predicate, if this predicate is {@code true},
     * then the {@code other} predicate is not evaluated.
     * <p>
     * If evaluation of either predicate throws an exception, it is relayed to
     * the caller of the composed predicate.
     *
     * @param other a predicate that will be logically ORed with this predicate
     * @return a composed {@code FailablePredicate} that represents the
     * short-circuiting logical OR of this predicate and the {@code other}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FailablePredicate<X, E> or(
        Predicate<? super X> other
    ) {
        NullValidation.requireNonNull(other);
        return x -> this.testOrThrow(x) || other.test(x);
    }


    /**
     * Returns a predicate that represents the logical negation of this predicate.
     * <p>
     * If evaluation of this predicate throws an exception, it is relayed to
     * the caller of the negated predicate.
     *
     * @return a predicate that represents the logical negation of this predicate
     */
    default FailablePredicate<X, E> negate() {
        return x -> !testOrThrow(x);
    }

    /**
     * Returns a {@code FailablePredicate} that always evaluates to {@code true}.
     *
     * @param <X> the type of the input to the predicate
     * @param <E> the type of exception that may be thrown by the predicate
     * @return a predicate that always returns {@code true}
     */
    @Contract(pure = true)
    static <X, E extends Throwable> @NotNull FailablePredicate<X, E> always() {
        return x -> true;
    }

    /**
     * Returns a {@code FailablePredicate} that always evaluates to {@code false}.
     *
     * @param <X> the type of the input to the predicate
     * @param <E> the type of exception that may be thrown by the predicate
     * @return a predicate that always returns {@code false}
     */
    @Contract(pure = true)
    static <X, E extends Throwable> @NotNull FailablePredicate<X, E> never() {
        return x -> false;
    }

    /**
     * Returns the same predicate with narrower input types and a wider exception type.
     *
     * @param failablePredicate the predicate to be narrowed
     * @param <X>               the type of the input to the predicate
     * @param <E>               the type of exception that may be thrown by the predicate
     * @return the given predicate with the requested types
     * @throws NullPointerException if {@code failablePredicate} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X, E extends Throwable> FailablePredicate<X, E> narrow(
        FailablePredicate<? super X, ? extends E> failablePredicate
    ) {
        NullValidation.requireNonNull(failablePredicate);
        return (FailablePredicate<X, E>) failablePredicate;
    }
}
