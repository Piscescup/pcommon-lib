package io.github.piscescup.pcommon.util.functions.primitive;


/**
 * Represents an operation on five {@code float} operands that produces a result of
 * the {@code float} type. This is a specialization of {@link ShortQuinFunction} where the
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
public interface FloatQuinOperator {

    /**
     * Applies this function to the given arguments.
     * @param a the first operand
     * @param b the second operand
     * @param c the third operand
     * @param d the fourth operand
     * @param e the fifth operand
     * @return the result of the operation
     */
    float applyAsFloat(float a, float b, float c, float d, float e);
}

