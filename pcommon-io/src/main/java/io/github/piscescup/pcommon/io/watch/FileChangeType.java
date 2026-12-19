package io.github.piscescup.pcommon.io.watch;

/**
 * Classifies a transition in query membership or captured entry state between
 * two snapshots.
 *
 * <p>Because snapshots are scoped to a query, entries entering or leaving a
 * filter produce {@link #CREATE} or {@link #DELETE} even without an underlying
 * file system creation or removal. Renaming an entry normally yields a
 * {@link #DELETE} for the old path and a {@link #CREATE} for the new path.
 *
 * <p>Enum constants are immutable and thread-safe.
 *
 * <pre>{@code
 * FileChangeListener listener = event -> {
 *     switch (event.type()) {
 *         case CREATE -> System.out.println("Added " + event.path());
 *         case MODIFY -> System.out.println("Changed " + event.path());
 *         case DELETE -> System.out.println("Removed " + event.path());
 *     }
 * };
 * }</pre>
 *
 * @see FileChangeEvent
 * @see FileChangeSet
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public enum FileChangeType {
    /**
     * A path entered the result set.
     */
    CREATE,
    /**
     * The state of a matching path changed.
     */
    MODIFY,
    /**
     * A path left the result set.
     */
    DELETE
}
