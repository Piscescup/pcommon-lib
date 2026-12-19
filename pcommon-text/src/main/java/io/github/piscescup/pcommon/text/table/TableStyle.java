package io.github.piscescup.pcommon.text.table;

/**
 * Border and rule styles for plain-text rendering of a {@link TextTable}.
 *
 * <p>{@link #ASCII}, {@link #SINGLE}, {@link #DOUBLE}, and {@link #ROUNDED}
 * draw outer box borders, vertical column separators, and a horizontal rule
 * between the header and body when at least one data row is present.
 * {@link #MINIMAL} and {@link #BORDERLESS} omit outer borders and separate
 * columns with spaces; {@link #MINIMAL} draws a separate horizontal rule under
 * each header, whereas {@link #BORDERLESS} draws no horizontal rules at all.
 *
 * <p>{@link io.github.piscescup.pcommon.text.table.render.PlainTextTableRenderer}
 * defaults to {@link #SINGLE}.
 *
 * <pre>{@code
 * var table = TextTable.builder()
 *         .headers("Key", "Value")
 *         .row("host", "localhost")
 *         .build();
 * String rounded = table.toPlainText(TableStyle.ROUNDED);
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see TextTable#toPlainText(TableStyle)
 * @see io.github.piscescup.pcommon.text.table.render.PlainTextTableRenderer.Builder#style(TableStyle)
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
