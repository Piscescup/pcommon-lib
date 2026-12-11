package io.github.piscescup.pcommon.util.functions.failable;

/**
 * Represents an operation that takes no arguments, returns no result, and may
 * throw an exception.
 *
 * @param <E> the type of exception that may be thrown
 * @see Runnable
 * @see FailableCallable
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableRunnable<E extends Throwable> {

    /**
     * Performs the operation.
     *
     * @throws E if the operation fails
     */
    void runOrThrow() throws E;
}
