package io.github.piscescup.pcommon.diff.patch;

/**
 * How to apply a map patch when a target entry differs from the recorded
 * starting state.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public enum ConflictPolicy {
    /**
     * Reject the entire patch and report all conflicts. This is the default.
     */
    FAIL,
    /**
     * Leave conflicting keys untouched and apply the other changes.
     */
    SKIP,
    /**
     * Write the new values and remove deleted keys regardless of their current state.
     */
    OVERWRITE
}
