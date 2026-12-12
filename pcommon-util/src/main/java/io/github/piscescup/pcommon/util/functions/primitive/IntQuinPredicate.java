package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a predicate (boolean-valued function) of five {@code int}-valued arguments.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #test(int, int, int, int, int)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface IntQuinPredicate {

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
     */
    boolean test(int x1, int x2, int x3, int x4, int x5);

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the operator to apply to the first argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default IntQuinPredicate composeX1(IntUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> test(before.applyAsInt(x1), x2, x3, x4, x5);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the operator to apply to the second argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default IntQuinPredicate composeX2(IntUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> test(x1, before.applyAsInt(x2), x3, x4, x5);
    }

    /**
     * Transforms the third argument before invoking this predicate.
     *
     * @param before the operator to apply to the third argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default IntQuinPredicate composeX3(IntUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> test(x1, x2, before.applyAsInt(x3), x4, x5);
    }

    /**
     * Transforms the fourth argument before invoking this predicate.
     *
     * @param before the operator to apply to the fourth argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default IntQuinPredicate composeX4(IntUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> test(x1, x2, x3, before.applyAsInt(x4), x5);
    }

    /**
     * Transforms the fifth argument before invoking this predicate.
     *
     * @param before the operator to apply to the fifth argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default IntQuinPredicate composeX5(IntUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> test(x1, x2, x3, x4, before.applyAsInt(x5));
    }

    /**
     * Returns a composed predicate representing the logical AND of this predicate and another.
     *
     * @param other the predicate to be logically-ANDed with this predicate
     * @return a composed predicate
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default IntQuinPredicate and(IntQuinPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4, x5) ->
            test(x1, x2, x3, x4, x5) && other.test(x1, x2, x3, x4, x5);
    }

    /**
     * Returns a predicate representing the logical negation of this predicate.
     *
     * @return the negated predicate
     */
    default IntQuinPredicate negate() {
        return (x1, x2, x3, x4, x5) ->
            !test(x1, x2, x3, x4, x5);
    }

    /**
     * Returns a composed predicate representing the logical OR of this predicate and another.
     *
     * @param other the predicate to be logically-ORed with this predicate
     * @return a composed predicate
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default IntQuinPredicate or(IntQuinPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4, x5) ->
            test(x1, x2, x3, x4, x5) || other.test(x1, x2, x3, x4, x5);
    }
}