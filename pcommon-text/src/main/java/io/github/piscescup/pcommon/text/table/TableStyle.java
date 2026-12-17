package io.github.piscescup.pcommon.text.table;

/**
 * Border styles for plain-text tables.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public enum TableStyle {
    /**
     * ASCII borders made from plus signs, hyphens and vertical bars.
     */
    ASCII,

    /**
     * Single-line box drawing.
     */
    SINGLE,

    /**
     * Double-line box drawing.
     */
    DOUBLE,

    /**
     * Single-line borders with rounded corners.
     */
    ROUNDED,

    /**
     * A separate horizontal rule under each header.
     */
    MINIMAL,

    /**
     * Columns separated by spaces, without any rules.
     */
    BORDERLESS
}
