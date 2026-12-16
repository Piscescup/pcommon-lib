package io.github.piscescup.pcommon.function.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a predicate (boolean-valued function) of two {@code double}-valued arguments.
 *
 * <p>This is the {@code double}-consuming primitive specialization of
 * a two-argument predicate.</p>
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #test(double, double)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface DoubleBinPredicate {

    /**
     * Evaluates this predicate on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @return {@code true} if the input arguments match the predicate,
     *         otherwise {@code false}
     */
    boolean test(double x1, double x2);

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the operator to apply to the first argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default DoubleBinPredicate composeX1(DoubleUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> test(before.applyAsDouble(x1), x2);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the operator to apply to the second argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default DoubleBinPredicate composeX2(DoubleUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> test(x1, before.applyAsDouble(x2));
    }

    /**
     * Returns a composed predicate representing the logical AND of this
     * predicate and another. The second predicate is evaluated only if
     * this predicate returns {@code true}.
     *
     * @param other the other predicate
     * @return a composed predicate
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default DoubleBinPredicate and(DoubleBinPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2) -> test(x1, x2) && other.test(x1, x2);
    }

    /**
     * Returns a predicate representing the logical negation of this predicate.
     *
     * @return the negated predicate
     */
    default DoubleBinPredicate negate() {
        return (x1, x2) -> !test(x1, x2);
    }

    /**
     * Returns a composed predicate representing the logical OR of this
     * predicate and another. The second predicate is evaluated only if
     * this predicate returns {@code false}.
     *
     * @param other the other predicate
     * @return a composed predicate
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default DoubleBinPredicate or(DoubleBinPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2) -> test(x1, x2) || other.test(x1, x2);
    }
}
