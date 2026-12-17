package io.github.piscescup.pcommon.text.table;

/**
 * How a plain-text renderer fits a line into a narrower column.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public enum Overflow {
    /**
     * Keep the longest prefix that fits.
     */
    TRUNCATE,

    /**
     * Reserve space for a trailing ellipsis when text is clipped.
     */
    ELLIPSIS,

    /**
     * Start a new line at a grapheme boundary.
     */
    WRAP
}
