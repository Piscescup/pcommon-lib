package io.github.piscescup.pcommon.util.functions.primitive;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Represents a predicate (boolean-valued function) of one {@code byte}-valued argument.
 *
 * <p>This is the {@code byte}-consuming primitive specialization of {@link java.util.function.Predicate}.</p>
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #test(byte)}.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface BytePredicate {

    /**
     * Evaluates this predicate on the given argument.
     *
     * @param value the input argument
     * @return {@code true} if the input argument matches the predicate
     */
    boolean test(byte value);

    /**
     * Transforms the input before invoking this predicate.
     *
     * @param before the operator to apply to the input
     * @return the composed predicate
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default BytePredicate compose(ByteUnaryOperator before) {
        NullValidation.requireNonNull(before);
        return value -> test(before.applyAsByte(value));
    }

    /**
     * Returns a composed predicate that represents a short-circuiting logical AND
     * of this predicate and another.
     *
     * @param other the other predicate
     * @return a composed predicate
     * @throws NullPointerException if {@code other} is null
     */
    default BytePredicate and(BytePredicate other) {
        NullValidation.requireNonNull(other);
        return v -> test(v) && other.test(v);
    }

    /**
     * Returns a predicate that represents the logical negation of this predicate.
     *
     * @return the negated predicate
     */
    default BytePredicate negate() {
        return v -> !test(v);
    }

    /**
     * Returns a composed predicate that represents a short-circuiting logical OR
     * of this predicate and another.
     *
     * @param other the other predicate
     * @return a composed predicate
     * @throws NullPointerException if {@code other} is null
     */
    default BytePredicate or(BytePredicate other) {
        NullValidation.requireNonNull(other);
        return v -> test(v) || other.test(v);
    }
}
