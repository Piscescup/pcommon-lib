package io.github.piscescup.pcommon.util.functions.primitive;

/**
 * Represents an operation on four {@code boolean} operands that produces a result of
 * the {@code boolean} type. This is a specialization of {@link ByteQuadFunction} where the
 * operand and result are both {@code boolean}.
 *
 * <p>This is a functional interface whose functional method is
 * {@link #applyAsBoolean}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface BooleanQuadOperator {

    /**
     * Applies this operator to the given operands.
     *
     * @param a the first operand
     * @param b the second operand
     * @param c the third operand
     * @param d the fourth operand
     * @return the result of the operation
     */
    boolean applyAsBoolean(boolean a, boolean b, boolean c, boolean d);
}

