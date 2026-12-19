package io.github.piscescup.pcommon.function.failable;

/**
 * Represents an operation that takes no arguments, returns no result, and may
 * throw a {@link Throwable} of type {@code E}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose
 * functional method is {@link #runOrThrow()}.
 *
 * <p>Unlike {@link Runnable}, this interface does not extend {@link Runnable}
 * and allows checked or unchecked throwables to propagate directly without
 * wrapping. Because it takes no arguments and returns no value, it is expected
 * to operate via side-effects.
 *
 * <pre>{@code
 * FailableRunnable<IOException> cleanup =
 *     () -> Files.deleteIfExists(Path.of("temp.lock"));
 *
 * cleanup.runOrThrow(); // throws IOException
 * }</pre>
 *
 * @param <E> the type of exception that may be thrown
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Runnable
 * @see FailableCallable
 * @see FailableSupplier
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
