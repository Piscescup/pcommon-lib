package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a predicate (boolean-valued function) of three {@code double}-valued arguments.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #test(double, double, double)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface DoubleTriPredicate {

    /**
     * Evaluates this predicate on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @return {@code true} if the input arguments match the predicate,
     * otherwise {@code false}
     */
    boolean test(double x1, double x2, double x3);

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the operator to apply to the first argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default DoubleTriPredicate composeX1(DoubleUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> test(before.applyAsDouble(x1), x2, x3);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the operator to apply to the second argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default DoubleTriPredicate composeX2(DoubleUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> test(x1, before.applyAsDouble(x2), x3);
    }

    /**
     * Transforms the third argument before invoking this predicate.
     *
     * @param before the operator to apply to the third argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default DoubleTriPredicate composeX3(DoubleUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3) -> test(x1, x2, before.applyAsDouble(x3));
    }

    /**
     * Returns a composed predicate representing the logical AND of this predicate and another.
     *
     * @param other the predicate to be logically-ANDed with this predicate
     * @return a composed predicate
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default DoubleTriPredicate and(DoubleTriPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3) -> test(x1, x2, x3) && other.test(x1, x2, x3);
    }

    /**
     * Returns a predicate representing the logical negation of this predicate.
     *
     * @return the negated predicate
     */
    default DoubleTriPredicate negate() {
        return (x1, x2, x3) -> !test(x1, x2, x3);
    }

    /**
     * Returns a composed predicate representing the logical OR of this predicate and another.
     *
     * @param other the predicate to be logically-ORed with this predicate
     * @return a composed predicate
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default DoubleTriPredicate or(DoubleTriPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3) -> test(x1, x2, x3) || other.test(x1, x2, x3);
    }
}
