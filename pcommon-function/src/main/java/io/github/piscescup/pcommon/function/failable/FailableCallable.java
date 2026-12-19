package io.github.piscescup.pcommon.function.failable;

import java.util.concurrent.Callable;

/**
 * Represents a task that returns a result and may throw an {@link Exception}
 * of type {@code E}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose
 * functional method is {@link #callOrThrow()}.
 *
 * <p>This interface extends {@link Callable} so instances can be passed
 * directly to APIs such as executors. Its default {@link #call()} method
 * delegates directly to {@link #callOrThrow()} and narrows the declared
 * exception type from {@link Exception} to {@code E}; any exception thrown
 * propagates directly without wrapping.
 *
 * <pre>{@code
 * FailableCallable<String, IOException> readConfig =
 *     () -> Files.readString(Path.of("config.properties"));
 *
 * String text = readConfig.callOrThrow(); // throws IOException
 * Callable<String> asCallable = readConfig;
 * }</pre>
 *
 * @apiNote Unlike other {@code Failable*} interfaces in this package (whose
 * exception type parameter extends {@link Throwable}), {@code E} is bounded by
 * {@link Exception} to match {@link Callable#call()}.
 * @param <T> the result type
 * @param <E> the type of exception that may be thrown
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Callable
 * @see FailableSupplier
 * @see FailableRunnable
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

    /**
     * {@inheritDoc}
     */
    @Override
    default T call() throws E {
        return callOrThrow();
    }
}
