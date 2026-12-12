package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a predicate (boolean-valued function) of five {@code boolean}-valued arguments.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #test(boolean, boolean, boolean, boolean, boolean)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface BooleanQuinPredicate {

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
    boolean test(boolean x1, boolean x2, boolean x3, boolean x4, boolean x5);

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the operator to apply to the first argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default BooleanQuinPredicate composeX1(BooleanUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> test(before.applyAsBoolean(x1), x2, x3, x4, x5);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the operator to apply to the second argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default BooleanQuinPredicate composeX2(BooleanUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> test(x1, before.applyAsBoolean(x2), x3, x4, x5);
    }

    /**
     * Transforms the third argument before invoking this predicate.
     *
     * @param before the operator to apply to the third argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default BooleanQuinPredicate composeX3(BooleanUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> test(x1, x2, before.applyAsBoolean(x3), x4, x5);
    }

    /**
     * Transforms the fourth argument before invoking this predicate.
     *
     * @param before the operator to apply to the fourth argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default BooleanQuinPredicate composeX4(BooleanUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> test(x1, x2, x3, before.applyAsBoolean(x4), x5);
    }

    /**
     * Transforms the fifth argument before invoking this predicate.
     *
     * @param before the operator to apply to the fifth argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default BooleanQuinPredicate composeX5(BooleanUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> test(x1, x2, x3, x4, before.applyAsBoolean(x5));
    }

    /**
     * Returns a composed predicate representing the logical AND of this predicate and another.
     *
     * @param other the predicate to be logically-ANDed with this predicate
     * @return a composed predicate representing the logical AND
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default BooleanQuinPredicate and(BooleanQuinPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4, x5) ->
            test(x1, x2, x3, x4, x5) && other.test(x1, x2, x3, x4, x5);
    }

    /**
     * Returns a predicate representing the logical negation of this predicate.
     *
     * @return a predicate representing the logical negation
     */
    default BooleanQuinPredicate negate() {
        return (x1, x2, x3, x4, x5) ->
            !test(x1, x2, x3, x4, x5);
    }

    /**
     * Returns a composed predicate representing the logical OR of this predicate and another.
     *
     * @param other the predicate to be logically-ORed with this predicate
     * @return a composed predicate representing the logical OR
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default BooleanQuinPredicate or(BooleanQuinPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4, x5) ->
            test(x1, x2, x3, x4, x5) || other.test(x1, x2, x3, x4, x5);
    }
}
