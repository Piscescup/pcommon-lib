package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

/**
 * Represents an operation upon five operands of the same type, producing a
 * result of the same type. This is a specialization of the five-arity
 * function where inputs and output share the same type.
 *
 * <p>This is a functional interface whose functional method is
 * {@link #apply(Object, Object, Object, Object, Object)}.
 *
 * @param <T> the operand/result type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see QuinFunction
 * @since 1.0.0
 */
@FunctionalInterface
public interface QuinOperator<T> extends QuinFunction<T, T, T, T, T, T> {

    /**
     * Returns a quin-operator that always returns the given constant value,
     * ignoring inputs.
     *
     * @param constant the constant to return, must not be {@code null}
     * @param <T>      the operand/result type
     * @return a {@code QuinOperator} that always returns {@code constant}
     * @throws NullPointerException if {@code constant} is {@code null}
     */
    static <T> @NotNull QuinOperator<T> constant(T constant) {
        NullValidation.requireNonNull(constant);
        return (a, b, c, d, e) -> constant;
    }

    /**
     * Returns the supplied quin-operator instance.
     *
     * @param op  the operator instance, must not be {@code null}
     * @param <T> the operand/result type
     * @return the same {@code QuinOperator} instance
     * @throws NullPointerException if {@code op} is {@code null}
     */
    static <T> QuinOperator<T> of(QuinOperator<T> op) {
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
    static <T> QuinOperator<T> narrow(QuinOperator<T> op) {
        return of(op);
    }
}

