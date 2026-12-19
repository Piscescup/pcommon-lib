package io.github.piscescup.pcommon.function.failable;

/**
 * Represents a supplier of results that may throw a {@link Throwable} of type
 * {@code E}.
 *
 * <p>There is no requirement that a new or distinct result be returned each
 * time the supplier is invoked.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose
 * functional method is {@link #getOrThrow()}. It is the failable counterpart
 * to {@link java.util.function.Supplier}, but does not extend it so thrown
 * exceptions of type {@code E} propagate directly without wrapping.
 *
 * <pre>{@code
 * FailableSupplier<String, IOException> loadToken =
 *     () -> Files.readString(Path.of("token.txt")).trim();
 *
 * String token = loadToken.getOrThrow(); // throws IOException
 * }</pre>
 *
 * @apiNote When an API requires {@link java.util.concurrent.Callable} and the
 * thrown type extends {@link Exception}, prefer {@link FailableCallable}.
 * @param <T> the type of results supplied by this supplier
 * @param <E> the type of exception that may be thrown
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see java.util.function.Supplier
 * @see FailableCallable
 * @see FailableRunnable
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableSupplier<T, E extends Throwable> {

    /**
     * Gets a result.
     *
     * @return a result
     * @throws E if unable to supply a result
     */
    T getOrThrow() throws E;
}
