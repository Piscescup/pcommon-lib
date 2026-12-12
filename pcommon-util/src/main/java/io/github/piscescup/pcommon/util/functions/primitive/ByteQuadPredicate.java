package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a predicate (boolean-valued function) of four {@code byte}-valued arguments.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #test(byte, byte, byte, byte)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ByteQuadPredicate {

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
    boolean test(byte x1, byte x2, byte x3, byte x4);

    /**
     * Transforms the first argument before invoking this predicate.
     *
     * @param before the operator to apply to the first argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteQuadPredicate composeX1(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> test(before.applyAsByte(x1), x2, x3, x4);
    }

    /**
     * Transforms the second argument before invoking this predicate.
     *
     * @param before the operator to apply to the second argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteQuadPredicate composeX2(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> test(x1, before.applyAsByte(x2), x3, x4);
    }

    /**
     * Transforms the third argument before invoking this predicate.
     *
     * @param before the operator to apply to the third argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteQuadPredicate composeX3(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> test(x1, x2, before.applyAsByte(x3), x4);
    }

    /**
     * Transforms the fourth argument before invoking this predicate.
     *
     * @param before the operator to apply to the fourth argument
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default ByteQuadPredicate composeX4(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4) -> test(x1, x2, x3, before.applyAsByte(x4));
    }

    /**
     * Returns a composed predicate representing the logical AND of this predicate and another.
     *
     * @param other the predicate to be logically-ANDed with this predicate
     * @return a composed predicate
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default ByteQuadPredicate and(ByteQuadPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4) -> test(x1, x2, x3, x4) && other.test(x1, x2, x3, x4);
    }

    /**
     * Returns a predicate representing the logical negation of this predicate.
     *
     * @return the negated predicate
     */
    default ByteQuadPredicate negate() {
        return (x1, x2, x3, x4) -> !test(x1, x2, x3, x4);
    }

    /**
     * Returns a composed predicate representing the logical OR of this predicate and another.
     *
     * @param other the predicate to be logically-ORed with this predicate
     * @return a composed predicate
     * @throws NullPointerException if {@code other} is {@code null}
     */
    default ByteQuadPredicate or(ByteQuadPredicate other) {
        NullValidation.requireNonNull(other);
        return (x1, x2, x3, x4) -> test(x1, x2, x3, x4) || other.test(x1, x2, x3, x4);
    }
}