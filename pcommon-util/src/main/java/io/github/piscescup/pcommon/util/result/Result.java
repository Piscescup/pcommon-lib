package io.github.piscescup.pcommon.util.result;

import java.util.Optional;
import java.util.function.Function;

import static java.util.Objects.requireNonNull;

/**
 * A completed computation represented by a successful value or a typed
 * business error. An {@link Ok} may hold null. An {@link Err} always holds
 * a non-null error.
 *
 * <p>Transformations invoke only the callback for the active branch.
 * Callback references are checked eagerly, including those for the inactive
 * branch. Exceptions thrown by callbacks propagate to the caller. Use
 * {@link Try} to capture exceptions from a computation.
 *
 * <pre>{@code
 * Result<Integer, String> port = Result.ok(8080);
 * var valid = port.flatMap(p -> p > 0 && p <= 65535
 *     ? Result.ok(p) : Result.err("invalid port"));
 * String description = valid.fold(Object::toString, error -> error);
 * }</pre>
 *
 * <p>Both alternatives are shallow, immutable records. The caller controls
 * the mutability and thread safety of the payloads.
 *
 * @implNote The sealed alternatives allow exhaustive pattern matching.
 * Mapping an error leaves the successful payload unchanged and vice versa.
 * @param <T> the successful value type
 * @param <E> the error type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public sealed interface Result<T, E> {
    /**
     * A successful result.
     *
     * @param value the successful value, possibly null
     * @param <T>   the value type
     * @param <E>   the error type
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    record Ok<T, E>(T value) implements Result<T, E> {
    }

    /**
     * A rejected computation with a typed error.
     *
     * @param error the reason for rejection
     * @param <T>   the value type
     * @param <E>   the error type
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    record Err<T, E>(E error) implements Result<T, E> {
        /**
         * Creates an error result.
         *
         * @param error the non-null error
         * @throws NullPointerException if the error is null
         */
        public Err {
            requireNonNull(error, "error");
        }
    }

    /**
     * Wraps a successful value without converting null to an error.
     *
     * @param value the value to wrap
     * @param <T>   the value type
     * @param <E>   the error type
     * @return a successful result
     */
    static <T, E> Result<T, E> ok(T value) {
        return new Ok<>(value);
    }

    /**
     * Wraps an error.
     *
     * @param error the reason for rejection
     * @param <T>   the value type
     * @param <E>   the error type
     * @return an error result
     * @throws NullPointerException if the error is null
     */
    static <T, E> Result<T, E> err(E error) {
        return new Err<>(error);
    }

    /**
     * Tests the result alternative independently of its payload.
     *
     * @return true for a successful result, including a null success
     */
    default boolean isOk() {
        return this instanceof Ok<T, E>;
    }

    /**
     * Tests whether the computation was rejected.
     *
     * @return true for an error result
     */
    default boolean isErr() {
        return this instanceof Err<T, E>;
    }

    /**
     * Transforms a successful value and passes an error through unchanged.
     *
     * @param mapper the value transformation, which may return null
     * @param <U>    the new value type
     * @return the mapped result
     */
    default <U> Result<U, E> map(Function<? super T, ? extends U> mapper) {
        requireNonNull(mapper, "mapper");
        return flatMap(value -> ok(mapper.apply(value)));
    }

    /**
     * Chains another computation on success, leaving the first error intact.
     *
     * @param mapper the next computation
     * @param <U>    the new value type
     * @return the result of the computation or the original error
     * @throws NullPointerException if the callback or its result is null
     */
    default <U> Result<U, E> flatMap(Function<? super T, ? extends Result<U, E>> mapper) {
        requireNonNull(mapper, "mapper");
        return switch (this) {
            case Ok(var value) -> requireNonNull(mapper.apply(value), "mapper returned null");
            case Err(var error) -> err(error);
        };
    }

    /**
     * Transforms an error while preserving a successful value.
     *
     * @param mapper the error transformation
     * @param <F>    the new error type
     * @return the result with the new error type
     * @throws NullPointerException if the callback or its result is null
     */
    default <F> Result<T, F> mapError(Function<? super E, ? extends F> mapper) {
        requireNonNull(mapper, "mapper");
        return switch (this) {
            case Ok(var value) -> ok(value);
            case Err(var error) -> err(mapper.apply(error));
        };
    }

    /**
     * Invokes exactly one of two functions according to the result alternative.
     *
     * @param onOk  the success handler
     * @param onErr the error handler
     * @param <R>   the common return type
     * @return the selected handler's result
     */
    default <R> R fold(Function<? super T, ? extends R> onOk, Function<? super E, ? extends R> onErr) {
        requireNonNull(onOk, "onOk");
        requireNonNull(onErr, "onErr");
        return switch (this) {
            case Ok(var value) -> onOk.apply(value);
            case Err(var error) -> onErr.apply(error);
        };
    }

    /**
     * Retrieves the value or a fallback on error.
     *
     * @param fallback the value to use on error
     * @return the successful value, even when null, or the fallback
     */
    default T getOrElse(T fallback) {
        return this instanceof Ok(var value) ? value : fallback;
    }

    /**
     * Discards the error information and the distinction between a null
     * success and an error.
     *
     * @return an optional containing the non-null successful value, if present
     */
    default Optional<T> toOptional() {
        return Optional.ofNullable(getOrElse(null));
    }
}
