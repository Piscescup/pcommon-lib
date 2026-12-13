package io.github.piscescup.pcommon.util.result;

import io.github.piscescup.pcommon.function.failable.FailableFunction;
import io.github.piscescup.pcommon.function.failable.FailableRunnable;
import io.github.piscescup.pcommon.function.failable.FailableSupplier;

import java.util.Optional;
import java.util.function.Consumer;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * The result of an eager computation. A success can hold {@code null}.
 * A failure keeps the original exception, including checked exceptions.
 *
 * <pre>{@code
 * Try<Integer> port = Try.of(() -> Files.readString(path))
 *         .map(String::trim)
 *         .map(Integer::parseInt);
 * int value = port.getOrElse(8080);
 * }</pre>
 *
 * <p>Computations and transformations capture {@link Exception} and let
 * {@link Error} propagate. Catching an {@link InterruptedException} restores
 * the current thread's interrupt flag. All callback arguments must be non-null.</p>
 *
 * @param <T> the successful result type
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public sealed interface Try<T> {
    /**
     * A computation that completed normally.
     *
     * @param value the result, possibly null
     * @param <T>   the result type
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     *                Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    record Success<T>(T value) implements Try<T> {
    }

    /**
     * A computation that threw an exception.
     *
     * @param cause the original exception
     * @param <T>   the expected result type
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     *                Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    record Failure<T>(Exception cause) implements Try<T> {
        /**
         * Creates a failure with the given exception.
         *
         * @param cause the non-null exception
         */
        public Failure {
            requireNonNull(cause, "cause");
        }
    }

    /**
     * Evaluates the supplier exactly once, immediately.
     *
     * @param supplier the computation to evaluate
     * @param <T>      the result type
     * @return the value or the exception thrown by the supplier
     */
    static <T> Try<T> of(FailableSupplier<? extends T, ? extends Exception> supplier) {
        requireNonNull(supplier, "supplier");
        return attempt(() -> success(supplier.getOrThrow()));
    }

    /**
     * Executes an action immediately.
     *
     * @param action the action to run
     * @return a success holding null, or the exception thrown by the action
     */
    static Try<Void> run(FailableRunnable<? extends Exception> action) {
        requireNonNull(action, "action");
        return of(() -> {
            action.runOrThrow();
            return null;
        });
    }

    /**
     * Wraps an already computed value.
     *
     * @param value the successful value, possibly null
     * @param <T>   the result type
     * @return a success holding the supplied value
     */
    static <T> Try<T> success(T value) {
        return new Success<>(value);
    }

    /**
     * Wraps an existing exception without changing the thread's interrupt status.
     *
     * @param cause the non-null exception
     * @param <T>   the expected result type
     * @return a failure holding the supplied exception
     */
    static <T> Try<T> failure(Exception cause) {
        return new Failure<>(cause);
    }

    private static <T> Try<T> attempt(FailableSupplier<? extends Try<T>, ? extends Exception> operation) {
        try {
            return requireNonNull(operation.getOrThrow(), "Callback returned a null Try");
        } catch (Exception cause) {
            if (cause instanceof InterruptedException) Thread.currentThread().interrupt();
            return failure(cause);
        }
    }

    /**
     * {@return whether the computation completed normally, even with a null value}
     */
    default boolean isSuccess() {
        return this instanceof Success<T>;
    }

    /**
     * {@return whether the computation threw an exception}
     */
    default boolean isFailure() {
        return this instanceof Failure<T>;
    }

    /**
     * Transforms the value of a success. A failure skips the mapper.
     *
     * @param mapper the transformation
     * @param <U>    the new result type
     * @return the transformed value, the original failure or a new failure
     */
    default <U> Try<U> map(FailableFunction<? super T, ? extends U, ? extends Exception> mapper) {
        requireNonNull(mapper, "mapper");
        return flatMap(value -> success(mapper.applyOrThrow(value)));
    }

    /**
     * Chains a computation that already returns a {@code Try}.
     * Returning null from the mapper produces a failure with a {@link NullPointerException}.
     *
     * @param mapper the next computation, invoked only on success
     * @param <U>    the new result type
     * @return the next result or a failure
     */
    default <U> Try<U> flatMap(FailableFunction<? super T, ? extends Try<U>, ? extends Exception> mapper) {
        requireNonNull(mapper, "mapper");
        return switch (this) {
            case Success(var value) -> attempt(() -> mapper.applyOrThrow(value));
            case Failure(var cause) -> failure(cause);
        };
    }

    /**
     * Computes a replacement value on failure.
     *
     * @param recovery the function receiving the original exception
     * @return this success, the replacement value or a failure if recovery throws
     */
    default Try<T> recover(FailableFunction<? super Exception, ? extends T, ? extends Exception> recovery) {
        requireNonNull(recovery, "recovery");
        return recoverWith(cause -> success(recovery.applyOrThrow(cause)));
    }

    /**
     * Tries an alternative computation on failure.
     *
     * @param recovery the function returning a non-null alternative result
     * @return this success or the result of the recovery attempt
     */
    default Try<T> recoverWith(
        FailableFunction<? super Exception, ? extends Try<T>, ? extends Exception> recovery
    ) {
        requireNonNull(recovery, "recovery");
        if (this instanceof Failure(var cause)) return attempt(() -> recovery.applyOrThrow(cause));
        return this;
    }

    /**
     * Observes a successful value. Exceptions from the observer propagate to the caller.
     *
     * @param observer the action to invoke on success
     * @return this result
     */
    default Try<T> onSuccess(Consumer<? super T> observer) {
        requireNonNull(observer, "observer");
        if (this instanceof Success(var value)) observer.accept(value);
        return this;
    }

    /**
     * Observes an exception. Exceptions from the observer propagate to the caller.
     *
     * @param observer the action to invoke on failure
     * @return this result
     */
    default Try<T> onFailure(Consumer<? super Exception> observer) {
        requireNonNull(observer, "observer");
        if (this instanceof Failure(var cause)) observer.accept(cause);
        return this;
    }

    /**
     * Uses the fallback only when the computation failed.
     *
     * @param fallback the value to use on failure
     * @return the successful value, including null, or the fallback on failure
     */
    default T getOrElse(T fallback) {
        return this instanceof Success(var value) ? value : fallback;
    }

    /**
     * {@return the successful value, possibly null}
     *
     * @throws Exception the original exception on failure
     */
    default T getOrThrow() throws Exception {
        return switch (this) {
            case Success(var value) -> value;
            case Failure(var cause) -> throw cause;
        };
    }

    /**
     * {@return an optional holding the value, empty on failure or a null success}
     */
    default Optional<T> toOptional() {
        return this instanceof Success(var value) ? Optional.ofNullable(value) : Optional.empty();
    }
}
