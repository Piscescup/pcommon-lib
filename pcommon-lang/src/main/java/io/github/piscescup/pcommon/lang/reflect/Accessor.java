package io.github.piscescup.pcommon.lang.reflect;

import java.util.function.Function;
import java.util.function.Supplier;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Reads one value from a target. An accessor can be a lambda, a method
 * reference or a reader resolved from an {@link AccessorRef}. It is also a
 * {@link Function}, so it can be passed directly to stream operations.
 *
 * <pre>{@code
 * Accessor<String, Integer> length = String::length;
 * int size = length.get("Alice");                // 5
 * var sizes = Stream.of("Bob", "Alice").map(length).toList(); // [3, 5]
 * }</pre>
 *
 * <p>Each invocation reads the current value. Adapters preserve failures
 * from the underlying accessor, including when a fallback is configured.
 *
 * @param <T> the target type
 * @param <V> the result type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface Accessor<T, V> extends Function<T, V> {
    /**
     * Reads a value from the given target.
     *
     * @param target the object to read. Support for a null target depends on the implementation.
     * @return the value, possibly null
     */
    V get(T target);

    /**
     * Delegates to {@link #get(Object)} when used as a function.
     *
     * @param target the object to read
     * @return the value, possibly null
     */
    @Override
    default V apply(T target) {
        return get(target);
    }

    /**
     * Checks the actual value on every read. This allows a member declared
     * as {@code Object} to be read as a more specific type. Primitive class
     * tokens use their wrappers. A null value passes through unchanged.
     *
     * @param resultType the required type of non-null results
     * @param <R>        the checked result type
     * @return an accessor that throws {@link ClassCastException} on a mismatched read
     * @throws NullPointerException if {@code resultType} is null
     */
    default <R> Accessor<T, R> checked(Class<R> resultType) {
        Class<R> boxed = ClassUtils.boxed(requireNonNull(resultType, "resultType"));
        return target -> boxed.cast(get(target));
    }

    /**
     * Captures a target and defers reading until each call to {@link Supplier#get()}.
     *
     * @param target the object to retain
     * @return a supplier that reads the current value from the same target
     * @throws NullPointerException if {@code target} is null
     */
    default Supplier<V> bind(T target) {
        requireNonNull(target, "target");
        return () -> get(target);
    }

    /**
     * Replaces a null result with a fixed value.
     *
     * @param fallback the replacement, possibly null
     * @return an accessor that reads once and substitutes the fallback for null
     */
    default Accessor<T, V> orElse(V fallback) {
        return target -> {
            V value = get(target);
            return value == null ? fallback : value;
        };
    }

    /**
     * Computes a replacement each time a read returns null.
     *
     * @param fallback supplies the replacement, which may itself be null
     * @return an accessor that invokes the supplier only for null results
     * @throws NullPointerException if {@code fallback} is null
     */
    default Accessor<T, V> orElseGet(Supplier<? extends V> fallback) {
        requireNonNull(fallback, "fallback");
        return target -> {
            V value = get(target);
            return value == null ? fallback.get() : value;
        };
    }

    /**
     * Transforms the result of each read, including null results.
     *
     * @param after the result transformation
     * @param <R>   the transformed result type
     * @return an accessor that applies the transformation after this read
     * @throws NullPointerException if {@code after} is null
     */
    @Override
    default <R> Accessor<T, R> andThen(Function<? super V, ? extends R> after) {
        requireNonNull(after, "after");
        return target -> after.apply(get(target));
    }

    /**
     * Obtains a target from a different input before performing this read.
     *
     * @param before the target transformation
     * @param <S>    the new input type
     * @return an accessor that reads from the transformed input
     * @throws NullPointerException if {@code before} is null
     */
    @Override
    default <S> Accessor<S, V> compose(Function<? super S, ? extends T> before) {
        requireNonNull(before, "before");
        return source -> get(before.apply(source));
    }
}
