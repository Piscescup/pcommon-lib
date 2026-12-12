package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a predicate (boolean-valued function) of one {@code float}-valued argument.
 *
 * <p>This is the {@code float}-consuming primitive specialization of
 * {@link java.util.function.Predicate}.</p>
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #test(float)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FloatPredicate {

    /**
     * Evaluates this predicate on the given argument.
     *
     * @param value the input argument
     * @return {@code true} if the input argument matches the predicate,
     * otherwise {@code false}
     */
    boolean test(float value);

    /**
     * Transforms the input before invoking this predicate.
     *
     * @param before the operator to apply to the input
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatPredicate compose(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return value -> test(before.applyAsFloat(value));
    }

    /**
     * Returns a composed predicate that represents a short-circuiting logical
     * AND of this predicate and another.
     *
     * <p>If this predicate returns {@code false}, the {@code other} predicate
     * will not be evaluated.</p>
     *
     * @param other the predicate to be logically-ANDed with this predicate
     * @return a composed predicate representing the logical AND
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FloatPredicate and(FloatPredicate other) {
        NullValidation.requireNonNull(other);
        return value -> test(value) && other.test(value);
    }

    /**
     * Returns a predicate that represents the logical negation of this predicate.
     *
     * @return a predicate representing the logical negation
     */
    default FloatPredicate negate() {
        return value -> !test(value);
    }

    /**
     * Returns a composed predicate that represents a short-circuiting logical
     * OR of this predicate and another.
     *
     * <p>If this predicate returns {@code true}, the {@code other} predicate
     * will not be evaluated.</p>
     *
     * @param other the predicate to be logically-ORed with this predicate
     * @return a composed predicate representing the logical OR
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default FloatPredicate or(FloatPredicate other) {
        NullValidation.requireNonNull(other);
        return value -> test(value) || other.test(value);
    }
}