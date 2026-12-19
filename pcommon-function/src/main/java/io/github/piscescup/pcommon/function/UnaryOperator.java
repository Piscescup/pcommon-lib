package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Represents an operation on a single operand that produces a result of the
 * same type as its operand. This is a specialization of {@link Function} for
 * the case where the operand and result are of the same type.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #apply(Object)}.
 *
 * <p>Unlike {@link java.util.function.UnaryOperator}, this interface extends
 * {@link Function} directly and adds {@link #constant(Object)},
 * {@link #of(UnaryOperator)}, {@link #narrow(UnaryOperator)}, and thread-safe
 * memoization ({@link #memorized()}, {@link #isMemorized()}).
 *
 * <p>Null handling: {@link #apply(Object)} imposes no null checks of its own.
 * {@link #constant(Object)}, {@link #of(UnaryOperator)}, and
 * {@link #narrow(UnaryOperator)} reject {@code null} arguments with
 * {@link NullPointerException}.
 *
 * <p>Memoization: calling {@link #memorized()} wraps this operator in a
 * {@link Memorized} instance backed by an unbounded {@link ConcurrentHashMap}
 * keyed by a private record wrapper so {@code null} inputs are supported.
 * Non-null results are cached; {@code null} results or thrown exceptions leave
 * the key uncached so later calls can retry. Recursive calls to the same
 * memoized instance are unsupported. Calling {@link #memorized()} on an
 * already memoized instance returns {@code this}.
 *
 * <pre>{@code
 * UnaryOperator<String> normalize = s -> s.trim().toLowerCase();
 * UnaryOperator<String> cached = normalize.memorized();
 * String result = cached.apply("  Hello  "); // "hello"
 *
 * UnaryOperator<String> id = UnaryOperator.identity();
 * String same = id.apply("unchanged"); // "unchanged"
 * }</pre>
 *
 * @apiNote {@link #narrow(UnaryOperator)} is type-invariant and delegates to
 * {@link #of(UnaryOperator)} because {@code T} appears in both parameter and
 * return positions. Inherited {@link #compose(Function)} and
 * {@link #andThen(Function)} return {@link Function} rather than
 * {@code UnaryOperator}.
 * @param <T> the type of the operand and result of the operator
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see BinFunction
 * @see Function
 * @see Memorized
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
     * @param <T>      the type of the operand and result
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
     * @param op  the operator instance, must not be {@code null}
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
     * @param op  the operator to return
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
        record Key<T>(T value) {
        }
        final Map<Key<T>, T> cache = new ConcurrentHashMap<>();
        return (UnaryOperator<T> & Memorized) value ->
            cache.computeIfAbsent(new Key<>(value), key -> apply(key.value()));
    }
}

