package io.github.piscescup.pcommon.function.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a predicate (boolean-valued function) of two {@code long}-valued arguments.
 *
 * <p>This is the {@code long}-consuming primitive specialization of
 * a two-argument predicate.</p>
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #test(long, long)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface LongBinPredicate {

    /**
     * Evaluates this predicate on the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @return {@code true} if the input arguments match the predicate,
     *         otherwise {@code false}
     */
    boolean test(long x1, long x2);

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the operator to apply to the first argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default LongBinPredicate composeX1(LongUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> test(before.applyAsLong(x1), x2);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the operator to apply to the second argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default LongBinPredicate composeX2(LongUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> test(x1, before.applyAsLong(x2));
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
    default LongBinPredicate and(LongBinPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2) -> test(x1, x2) && other.test(x1, x2);
    }

    /**
     * Returns a predicate representing the logical negation of this predicate.
     *
     * @return the negated predicate
     */
    default LongBinPredicate negate() {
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
    default LongBinPredicate or(LongBinPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2) -> test(x1, x2) || other.test(x1, x2);
    }
}
