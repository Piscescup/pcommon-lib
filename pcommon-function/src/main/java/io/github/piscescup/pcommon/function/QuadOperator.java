package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

/**
 * Represents an operation upon four operands of the same type, producing a
 * result of the same type. This is a specialization of {@link QuadFunction}
 * where all inputs and the output share the same type.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose
 * functional method is {@link #apply(Object, Object, Object, Object)}.
 *
 * <p>Null handling: {@link #apply(Object, Object, Object, Object)} imposes no
 * null checks of its own. {@link #constant(Object)}, {@link #of(QuadOperator)},
 * and {@link #narrow(QuadOperator)} reject {@code null} arguments with
 * {@link NullPointerException}.
 *
 * <pre>{@code
 * QuadOperator<Integer> max4 =
 *     (a, b, c, d) -> Math.max(Math.max(a, b), Math.max(c, d));
 * int largest = max4.apply(3, 9, 4, 7); // 9
 *
 * QuadOperator<String> fallback = QuadOperator.constant("n/a");
 * String value = fallback.apply("a", "b", "c", "d"); // "n/a"
 * }</pre>
 *
 * @apiNote {@link #narrow(QuadOperator)} is type-invariant and delegates to
 * {@link #of(QuadOperator)} because {@code T} appears in both parameter and
 * return positions. Inherited fluent methods such as {@link #memorized()},
 * {@link #reversed()}, and {@link #andThen(java.util.function.Function)}
 * return {@link QuadFunction} rather than {@code QuadOperator}.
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

