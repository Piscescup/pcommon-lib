package io.github.piscescup.pcommon.util.functions.primitive;


/**
 * Represents an operation on two {@code float} operands that produces a result of
 * the {@code float} type. This is a specialization of {@link ShortBinFunction} where the
 * operand and result are both {@code float}.
 *
 * <p>This is a functional interface whose functional method is
 * {@link #applyAsFloat}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FloatBinOperator {

    /**
     * Applies this function to the given arguments.
     * @param a the first operand
     * @param b the second operand
     * @return the result of the operation
     */
    float applyAsFloat(float a, float b);
}

