package io.github.piscescup.pcommon.function.primitive;

/**
 * Represents an operation on two {@code char} operands that returns a {@code char}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface CharBinOperator {
    /**
     * Applies this operator to the given operands.
     *
     * @param a the first operand
     * @param b the second operand
     * @return the result of the operation
     */
    char applyAsChar(char a, char b);
}

