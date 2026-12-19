package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

/**
 * Represents an operation upon three operands of the same type, producing a
 * result of the same type. This is a specialization of {@link TriFunction}
 * where all inputs and the output share the same type.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose
 * functional method is {@link #apply(Object, Object, Object)}.
 *
 * <p>Null handling: {@link #apply(Object, Object, Object)} imposes no null
 * checks of its own. {@link #constant(Object)}, {@link #of(TriOperator)}, and
 * {@link #narrow(TriOperator)} reject {@code null} arguments with
 * {@link NullPointerException}.
 *
 * <pre>{@code
 * TriOperator<Integer> clamp =
 *     (value, min, max) -> Math.max(min, Math.min(max, value));
 * int clamped = clamp.apply(15, 0, 10); // 10
 *
 * TriOperator<String> fixed = TriOperator.constant("fallback");
 * String value = fixed.apply("a", "b", "c"); // "fallback"
 * }</pre>
 *
 * @apiNote {@link #narrow(TriOperator)} is type-invariant and delegates to
 * {@link #of(TriOperator)} because {@code T} appears in both parameter and
 * return positions. Inherited fluent methods such as {@link #memorized()},
 * {@link #reversed()}, and {@link #andThen(java.util.function.Function)}
 * return {@link TriFunction} rather than {@code TriOperator}.
 * @param <T> the operand and result type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see TriFunction
 * @since 1.0.0
 */
@FunctionalInterface
public interface TriOperator<T> extends TriFunction<T, T, T, T> {

    /**
     * Returns a tri-operator that always returns the given constant value,
     * ignoring its inputs.
     *
     * @param constant the constant value to return, must not be {@code null}
     * @param <T>      the operand/result type
     * @return a {@code TriOperator} that always returns {@code constant}
     * @throws NullPointerException if {@code constant} is {@code null}
     */
    static <T> @NotNull TriOperator<T> constant(T constant) {
        NullValidation.requireNonNull(constant);
        return (a, b, c) -> constant;
    }

    /**
     * Returns the supplied tri-operator instance.
     *
     * @param op  the operator instance, must not be {@code null}
     * @param <T> the operand/result type
     * @return the same {@code TriOperator} instance
     * @throws NullPointerException if {@code op} is {@code null}
     */
    static <T> TriOperator<T> of(TriOperator<T> op) {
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
    static <T> TriOperator<T> narrow(TriOperator<T> op) {
        return of(op);
    }
}

