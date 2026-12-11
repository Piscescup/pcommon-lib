package io.github.piscescup.pcommon.util.functions.failable;

import java.util.concurrent.Callable;

/**
 * Represents a task that returns a result and can throw a specific exception type.
 *
 * <p>Instances can be passed to APIs that accept a {@link Callable}.
 *
 * @param <T> the result type
 * @param <E> the type of exception that may be thrown
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableCallable<T, E extends Exception> extends Callable<T> {

    /**
     * Performs the task.
     *
     * @return the result of the task
     * @throws E if the task fails
     */
    T callOrThrow() throws E;

    /** {@inheritDoc} */
    @Override
    default T call() throws E {
        return callOrThrow();
    }
}
