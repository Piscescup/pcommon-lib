package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

/**
 * Represents an operation upon four operands of the same type, producing a
 * result of the same type. This is a specialization of the four-arity
 * function where inputs and output share the same type.
 *
 * <p>This is a functional interface whose functional method is
 * {@link #apply(Object, Object, Object, Object)}.
 *
 * @param <T> the operand/result type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see QuadFunction
 * @since 1.0.0
 */
@FunctionalInterface
public interface QuadOperator<T> extends QuadFunction<T, T, T, T, T> {

    /**
     * Returns a quad-operator that always returns the given constant value,
     * ignoring inputs.
     *
     * @param constant the constant to return, must not be {@code null}
     * @param <T>      the operand/result type
     * @return a {@code QuadOperator} that always returns {@code constant}
     * @throws NullPointerException if {@code constant} is {@code null}
     */
    static <T> @NotNull QuadOperator<T> constant(T constant) {
        NullValidation.requireNonNull(constant);
        return (a, b, c, d) -> constant;
    }

    /**
     * Returns the supplied quad-operator instance.
     *
     * @param op  the operator instance, must not be {@code null}
     * @param <T> the operand/result type
     * @return the same {@code QuadOperator} instance
     * @throws NullPointerException if {@code op} is {@code null}
     */
    static <T> QuadOperator<T> of(QuadOperator<T> op) {
        NullValidation.requireNonNull(op);
        return op;
    }

    /**
     * Returns the same operator. Its type is invariant because it both accepts and returns {@code T}.
     *
     * @param op  the operator to return
     * @param <T> the operand and result type
     * @return the given operator
     * @throws NullPointerException if {@code op} is {@code null}
     */
    static <T> QuadOperator<T> narrow(QuadOperator<T> op) {
        return of(op);
    }
}

