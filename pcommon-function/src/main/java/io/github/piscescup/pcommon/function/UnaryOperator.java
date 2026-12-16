package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import org.jetbrains.annotations.NotNull;

/**
 * Represents an operation on a single operand that produces a result of the
 * same type as its operand. This is a specialization of {@code Function} for
 * the case where the operand and result are of the same type.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(Object)}.
 *
 * @param <T> the type of the operand and result of the operator
 * @see BinFunction
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface UnaryOperator<T> extends Function<T, T> {

    /**
     * Returns a function that always returns its input (identity).
     *
     * @param <T> the type of the operand and result
     * @return a {@link UnaryOperator} that returns its input argument
     */
    static <T> @NotNull UnaryOperator<T> identity() {
        return t -> t;
    }

    /**
     * Returns a function that always returns the given constant, ignoring input.
     *
     * @param constant the constant value to return (must not be {@code null})
     * @param <T> the type of the operand and result
     * @return a {@link UnaryOperator} that always returns {@code constant}
     * @throws NullPointerException if {@code constant} is {@code null}
     */
    static <T> @NotNull UnaryOperator<T> constant(T constant) {
        NullValidation.requireNonNull(constant);
        return t -> constant;
    }

    /**
     * Returns the given operator instance (for API symmetry).
     *
     * @param op the operator instance, must not be {@code null}
     * @param <T> the type of the operand and result
     * @return the same {@code UnaryOperator} instance
     * @throws NullPointerException if {@code op} is {@code null}
     */
    static <T> UnaryOperator<T> of(UnaryOperator<T> op) {
        NullValidation.requireNonNull(op);
        return op;
    }

    /**
     * Returns the same operator. Its type is invariant because it both accepts and returns {@code T}.
     *
     * @param op the operator to return
     * @param <T> the operand and result type
     * @return the given operator
     * @throws NullPointerException if {@code op} is {@code null}
     */
    static <T> UnaryOperator<T> narrow(UnaryOperator<T> op) {
        return of(op);
    }

    /**
     * Returns {@code true} if this operator is already memorized.
     *
     * @return {@code true} when this operator implements {@link Memorized}
     */
    default boolean isMemorized() {
        return this instanceof Memorized;
    }

    /**
     * Caches non-null results by input, including null inputs.
     * Failed calls and null results can be retried. Recursive calls to the
     * same memoized operator are unsupported.
     *
     * @return a memorized {@link UnaryOperator} that caches results for inputs
     * @see Memorized
     */
    default UnaryOperator<T> memorized() {
        if (isMemorized()) return this;
        record Key<T>(T value) {}
        final Map<Key<T>, T> cache = new ConcurrentHashMap<>();
        return (UnaryOperator<T> & Memorized) value ->
            cache.computeIfAbsent(new Key<>(value), key -> apply(key.value()));
    }
}

