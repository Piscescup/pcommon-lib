package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

/**
 * Represents an operation upon two operands of the same type, producing a
 * result of the same type. This is a specialization of {@link BinFunction}
 * where both arguments and the result share the same type.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose
 * functional method is {@link #apply(Object, Object)}.
 *
 * <p>Unlike {@link java.util.function.BinaryOperator}, this interface extends
 * {@link BinFunction} (and transitively {@link java.util.function.BiFunction})
 * rather than {@link java.util.function.BinaryOperator}.
 *
 * <p>Null handling: {@link #apply(Object, Object)} imposes no null checks of
 * its own. {@link #constant(Object)}, {@link #of(BinOperator)}, and
 * {@link #narrow(BinOperator)} reject {@code null} arguments with
 * {@link NullPointerException}.
 *
 * <pre>{@code
 * BinOperator<Integer> add = Integer::sum;
 * int sum = add.apply(2, 3); // 5
 *
 * BinOperator<String> join = BinOperator.of((a, b) -> a + "-" + b);
 * String joined = join.apply("p", "common"); // "p-common"
 * }</pre>
 *
 * @apiNote {@link #narrow(BinOperator)} is type-invariant and delegates to
 * {@link #of(BinOperator)} because {@code T} appears in both parameter and
 * return positions. Inherited fluent methods such as {@link #memorized()},
 * {@link #reversed()}, and {@link #andThen(java.util.function.Function)}
 * return {@link BinFunction} rather than {@code BinOperator}.
 * @param <T> the type of the operands and result of the operator
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see BinFunction
 * @see UnaryOperator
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

