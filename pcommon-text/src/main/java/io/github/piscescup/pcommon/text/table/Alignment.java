package io.github.piscescup.pcommon.text.table;

/**
 * Horizontal alignment of a table column's header and data cells.
 *
 * <p>Alignment is stored per {@link TextTable.Column} and applied consistently
 * to the heading and every cell in that column. When no explicit alignment is
 * configured on a {@link TableColumn}, {@link TextTable} infers {@link #RIGHT}
 * for columns whose non-null values are all instances of {@link Number}, and
 * {@link #LEFT} otherwise (including empty or all-null columns).
 *
 * <p>Renderers map each constant to their output format:
 * {@link io.github.piscescup.pcommon.text.table.render.PlainTextTableRenderer}
 * pads individual physical lines with spaces,
 * {@link io.github.piscescup.pcommon.text.table.render.MarkdownTableRenderer}
 * emits {@code :---}, {@code :---:}, or {@code ---:} in the delimiter row, and
 * {@link io.github.piscescup.pcommon.text.table.render.HtmlTableRenderer} sets
 * {@code text-align} CSS styles on {@code <th>} and {@code <td>} elements.
 *
 * <pre>{@code
 * var table = TextTable.builder()
 *         .column(TableColumn.of("Name").align(Alignment.LEFT))
 *         .column(TableColumn.of("Status").align(Alignment.CENTER))
 *         .column(TableColumn.of("Score").align(Alignment.RIGHT))
 *         .row("Alice", "OK", 95)
 *         .build();
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see TableColumn#align(Alignment)
 * @since 1.0.0
 */
public enum Alignment {
    /**
     * Place any spare space on the right.
     */
    LEFT,

    /**
     * Split spare space evenly, leaving an odd extra space on the right.
     */
    CENTER,

    /**
     * Place any spare space on the left.
     */
    RIGHT
}
