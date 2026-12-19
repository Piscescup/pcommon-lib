package io.github.piscescup.pcommon.contract;

/**
 * Captures state for later use, independent of subsequent changes to the source.
 *
 * <p>This is a {@link FunctionalInterface} whose functional method is
 * {@link #snapshot()}. A snapshot need not support comparison, and the snapshot type
 * {@code S} may be distinct from the source type. Use {@link RuntimeException} as
 * {@code E} when capturing state cannot throw a checked exception.
 *
 * <pre>{@code
 * Snapshotable<List<String>, RuntimeException> source = () -> List.copyOf(items);
 * List<String> captured = source.snapshot();
 * }</pre>
 *
 * @apiNote Returned snapshots should remain unaffected by later mutations to the
 * source. This interface does not prescribe nullability of the snapshot, point-in-time
 * consistency under concurrent modification, or thread safety of the source itself;
 * implementations should document those guarantees.
 * @implSpec Implementations that may fail with a checked exception (for example, when
 * persisting or reading external state) declare that exception type as {@code E}.
 * @param <S> the snapshot type
 * @param <E> the exception that capture may throw
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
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
