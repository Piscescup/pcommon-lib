package io.github.piscescup.pcommon.util.functions.primitive;

/**
 * Represents an operation upon five boolean operands of the same type,
 * producing a boolean result.
 *
 * <p>This is a functional interface whose functional method is
 * {@link #applyAsBoolean(boolean, boolean, boolean, boolean, boolean)}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface BooleanQuinOperator {

    /**
     * Applies this operator to the given operands.
     *
     * @param a the first operand
     * @param b the second operand
     * @param c the third operand
     * @param d the fourth operand
     * @param e the fifth operand
     * @return the result of the operation
     */
    boolean applyAsBoolean(boolean a, boolean b, boolean c, boolean d, boolean e);
}

