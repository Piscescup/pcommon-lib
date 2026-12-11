package io.github.piscescup.pcommon.util.functions.primitive;


/**
 * Represents an operation on four {@code char} operands that produces a result of
 * the {@code char} type. This is a specialization of {@link CharQuinFunction} where the
 * operand and result are both {@code char}.
 *
 * <p>This is a functional interface whose functional method is
 * {@link #applyAsChar}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface CharQuinOperator {

    /**
     * Applies this function to the given arguments.
     * @param a the first char operand
     * @param b the second char operand
     * @param c the third char operand
     * @param d the fourth char operand
     * @param e the fifth char operand
     * @return the result of the operation
     */
    char applyAsChar(char a, char b, char c, char d, char e);
}

