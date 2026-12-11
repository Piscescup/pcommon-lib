package io.github.piscescup.pcommon.util.functions.primitive;


/**
 * Represents an operation on three {@code int} operands that produces a result of
 * the {@code int} type. This is a specialization of {@link IntTriFunction} where the
 * operand and result are both {@code int}.
 *
 * <p>This is a functional interface whose functional method is
 * {@link #applyAsInt}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface IntTriOperator {

    /**
     * Applies this operator to the given operands.
     *
     * @param a the first operand
     * @param b the second operand
     * @param c the third operand
     * @return the result of the operation
     */
    int applyAsInt(int a, int b, int c);
}

