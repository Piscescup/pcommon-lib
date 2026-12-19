package io.github.piscescup.pcommon.text.table;

/**
 * Policy controlling how
 * {@link io.github.piscescup.pcommon.text.table.render.PlainTextTableRenderer}
 * fits a line into a column narrower than the line's display width.
 *
 * <p>The default policy for {@link TableColumn} is {@link #ELLIPSIS}. Both
 * {@link #TRUNCATE} and {@link #ELLIPSIS} preserve explicit line breaks and
 * clip each physical line independently, with {@link #ELLIPSIS} reserving
 * space for {@code "…"} only when clipping occurs. {@link #WRAP} delegates to
 * {@link io.github.piscescup.pcommon.text.unicode.TextWidth#wrap}.
 *
 * <p>This setting applies only to plain-text rendering;
 * {@link io.github.piscescup.pcommon.text.table.render.MarkdownTableRenderer}
 * and {@link io.github.piscescup.pcommon.text.table.render.HtmlTableRenderer}
 * emit full cell text without applying column width limits.
 *
 * <pre>{@code
 * var table = TextTable.builder()
 *         .column(TableColumn.of("Note").maxWidth(12).overflow(Overflow.WRAP))
 *         .row("Long text wrapped across lines")
 *         .build();
 * String plain = table.toPlainText();
 * }</pre>
 *
 * @implNote If a single grapheme cluster exceeds the fitted column width even
 * after applying the overflow policy,
 * {@link io.github.piscescup.pcommon.text.table.render.PlainTextTableRenderer}
 * substitutes {@code "…"} for that line.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see TableColumn#overflow(Overflow)
 * @see TableColumn#maxWidth(int)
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
