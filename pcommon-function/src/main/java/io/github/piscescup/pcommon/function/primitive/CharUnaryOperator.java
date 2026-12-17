package io.github.piscescup.pcommon.function.primitive;

/**
 * Represents an operation on one {@code char} operand that returns a {@code char}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface CharUnaryOperator {
    /**
     * Applies this operator to the given operand.
     *
     * @param value the operand
     * @return the result of the operation
     */
    char applyAsChar(char value);
}

