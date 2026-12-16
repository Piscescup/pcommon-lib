package io.github.piscescup.pcommon.function.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a predicate (boolean-valued function) of two {@code int}-valued arguments.
 *
 * <p>This is the {@code int}-consuming primitive specialization of
 * a two-argument predicate.</p>
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #test(int, int)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface IntBinPredicate {

    /**
     * Evaluates this predicate on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @return {@code true} if the input arguments match the predicate,
     *         otherwise {@code false}
     */
    boolean test(int x1, int x2);

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the operator to apply to the first argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default IntBinPredicate composeX1(IntUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> test(before.applyAsInt(x1), x2);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the operator to apply to the second argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default IntBinPredicate composeX2(IntUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> test(x1, before.applyAsInt(x2));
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
    default IntBinPredicate and(IntBinPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2) -> test(x1, x2) && other.test(x1, x2);
    }

    /**
     * Returns a predicate representing the logical negation of this predicate.
     *
     * @return the negated predicate
     */
    default IntBinPredicate negate() {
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
    default IntBinPredicate or(IntBinPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2) -> test(x1, x2) || other.test(x1, x2);
    }
}
