package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a predicate (boolean-valued function) of four {@code boolean}-valued arguments.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #test(boolean, boolean, boolean, boolean)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface BooleanQuadPredicate {

    /**
     * Evaluates this predicate on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @param x4 the fourth input argument
     * @return {@code true} if the input arguments match the predicate,
     * otherwise {@code false}
     */
    boolean test(boolean x1, boolean x2, boolean x3, boolean x4);

    /**
     * Returns a composed predicate representing the logical AND of this predicate and another.
     *
     * @param other the predicate to be logically-ANDed with this predicate
     * @return a composed predicate representing the logical AND
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default BooleanQuadPredicate and(BooleanQuadPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4) ->
            test(x1, x2, x3, x4) && other.test(x1, x2, x3, x4);
    }

    /**
     * Returns a predicate representing the logical negation of this predicate.
     *
     * @return a predicate representing the logical negation
     */
    default BooleanQuadPredicate negate() {
        return (x1, x2, x3, x4) ->
            !test(x1, x2, x3, x4);
    }

    /**
     * Returns a composed predicate representing the logical OR of this predicate and another.
     *
     * @param other the predicate to be logically-ORed with this predicate
     * @return a composed predicate representing the logical OR
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default BooleanQuadPredicate or(BooleanQuadPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4) ->
            test(x1, x2, x3, x4) || other.test(x1, x2, x3, x4);
    }
}
