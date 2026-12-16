package io.github.piscescup.pcommon.contract;

/**
 * Captures state for later use, independent of subsequent changes to the source.
 * A snapshot need not support comparison. Use {@link RuntimeException} as the
 * exception type when capture needs no checked exception.
 *
 * @param <S> the snapshot type
 * @param <E> the exception that capture may throw
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface Snapshotable<S, E extends Exception> {
    /**
     * Captures the current state.
     *
     * @return a snapshot of this source
     * @throws E if capture fails
     */
    S snapshot() throws E;
}
