package io.github.piscescup.pcommon.io.watch;

/**
 * A transition in query membership or captured state.
 *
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
