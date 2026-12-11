package io.github.piscescup.pcommon.util.functions.primitive;

/**
 * Represents an operation on a single {@code double} operand that produces a result of
 * the {@code double} type. This is a specialization of {@link DoubleFunction} where the
 * operand and result are both {@code double}.
 *
 * <p>This is a functional interface whose functional method is
 * {@link #applyAsDouble}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface DoubleUnaryOperator {

    /**
     * Applies this operator to the given operand.
     *
     * @param value the input operand
     * @return the result of the operation
     */
    double applyAsDouble(double value);
}

