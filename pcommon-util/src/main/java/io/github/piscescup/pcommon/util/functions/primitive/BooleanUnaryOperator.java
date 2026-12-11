package io.github.piscescup.pcommon.util.functions.primitive;


/**
 * Represents an operation on three {@code boolean} operands that produces a result of
 * the {@code boolean} type. This is a specialization of {@link BooleanBinFunction} where the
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
public interface BooleanUnaryOperator {

    /**
     * Applies this operator to the given operand.
     *
     * @param value the input operand
     * @return the result of the operation
     */
    boolean applyAsBoolean(boolean value);
}

