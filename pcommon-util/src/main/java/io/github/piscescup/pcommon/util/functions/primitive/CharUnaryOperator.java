package io.github.piscescup.pcommon.util.functions.primitive;

/**
 * Represents an operation on one {@code char} operand that returns a {@code char}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface CharUnaryOperator {
    char applyAsChar(char value);
}

