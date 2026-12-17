package io.github.piscescup.pcommon.lang.range;

/**
 * Determines whether a range includes a finite endpoint.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public enum BoundType {
    /**
     * The endpoint is excluded.
     */
    OPEN,
    /**
     * The endpoint is included.
     */
    CLOSED
}
