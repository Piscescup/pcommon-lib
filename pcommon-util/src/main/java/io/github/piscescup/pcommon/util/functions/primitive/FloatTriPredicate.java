package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a predicate (boolean-valued function) of three {@code float}-valued arguments.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #test(float, float, float)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FloatTriPredicate {

    /**
     * Evaluates this predicate on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @return {@code true} if the input arguments match the predicate
     */
    boolean test(float x1, float x2, float x3);

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the operator to apply to the first argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatTriPredicate composeX1(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> test(before.applyAsFloat(x1), x2, x3);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the operator to apply to the second argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatTriPredicate composeX2(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> test(x1, before.applyAsFloat(x2), x3);
    }

    /**
     * Transforms the third argument before invoking this predicate.
     *
     * @param before the operator to apply to the third argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default FloatTriPredicate composeX3(FloatUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> test(x1, x2, before.applyAsFloat(x3));
    }

    /**
     * Returns a composed predicate representing the logical AND of this predicate and another.
     */
    default FloatTriPredicate and(FloatTriPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3) -> test(x1, x2, x3) && other.test(x1, x2, x3);
    }

    /**
     * Returns a predicate representing the logical negation of this predicate.
     */
    default FloatTriPredicate negate() {
        return (x1, x2, x3) -> !test(x1, x2, x3);
    }

    /**
     * Returns a composed predicate representing the logical OR of this predicate and another.
     */
    default FloatTriPredicate or(FloatTriPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3) -> test(x1, x2, x3) || other.test(x1, x2, x3);
    }
}
