package io.github.piscescup.pcommon.function.primitive;

/**
 * Represents an operation on five {@code byte} operands that returns a {@code byte}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ByteQuinOperator {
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
    byte applyAsByte(byte a, byte b, byte c, byte d, byte e);
}

