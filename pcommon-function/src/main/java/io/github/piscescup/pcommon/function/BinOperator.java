package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

/**
 * Represents an operation upon two operands of the same type, producing a
 * result of the same type. This is a specialization of {@code BiFunction}
 * where both arguments and the result share the same type.
 *
 * <p>This is a functional interface whose functional method is
 * {@link #apply(Object, Object)}.
 *
 * @param <T> the type of the operands and result of the operator
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see BinFunction
 * @since 1.0.0
 */
@FunctionalInterface
public interface BinOperator<T> extends BinFunction<T, T, T> {

    /**
     * Returns a binary operator that always returns the given constant value,
     * ignoring its input operands.
     *
     * @param constant the constant value to return, must not be {@code null}
     * @param <T>      the operand/result type
     * @return a {@code BinOperator} that always returns {@code constant}
     * @throws NullPointerException if {@code constant} is {@code null}
     */
    static <T> @NotNull BinOperator<T> constant(T constant) {
        NullValidation.requireNonNull(constant);
        return (a, b) -> constant;
    }

    /**
     * Returns the supplied operator instance.
     *
     * @param op  the operator instance, must not be {@code null}
     * @param <T> the operand/result type
     * @return the same {@code BinOperator} instance
     * @throws NullPointerException if {@code op} is {@code null}
     */
    static <T> BinOperator<T> of(BinOperator<T> op) {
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
    static <T> BinOperator<T> narrow(BinOperator<T> op) {
        return of(op);
    }
}

