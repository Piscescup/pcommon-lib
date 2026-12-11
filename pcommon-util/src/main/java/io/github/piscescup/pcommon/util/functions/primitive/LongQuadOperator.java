package io.github.piscescup.pcommon.util.functions.primitive;


/**
 * Represents an operation on four {@code long} operands that produces a result of
 * the {@code long} type. This is a specialization of {@link LongQuadFunction} where the
 * operand and result are both {@code long}.
 *
 * <p>This is a functional interface whose functional method is
 * {@link #applyAsLong}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface LongQuadOperator {

    /**
     * Applies this function to the given arguments.
     * @param a the first operand
     * @param b the second operand
     * @param c the third operand
     * @param d the fourth operand
     * @return the result of the operation
     */
    long applyAsLong(long a, long b, long c, long d);
}

