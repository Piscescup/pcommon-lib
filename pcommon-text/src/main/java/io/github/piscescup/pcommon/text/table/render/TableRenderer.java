package io.github.piscescup.pcommon.text.table.render;

import io.github.piscescup.pcommon.text.table.TextTable;

/**
 * Strategy interface for converting an immutable {@link TextTable} snapshot to
 * text.
 *
 * <p>Renderers read only the captured column metadata and formatted cell
 * strings via {@link TextTable#columns()} and {@link TextTable#rows()}, without
 * revisiting the original data source or formatters. Built-in implementations
 * include {@link PlainTextTableRenderer}, {@link MarkdownTableRenderer}, and
 * {@link HtmlTableRenderer}, all of which are stateless, immutable, and safe
 * for concurrent reuse.
 *
 * <pre>{@code
 * TableRenderer tsv = table -> {
 *     var out = new StringBuilder();
 *     out.append(String.join("\t", table.columns().stream()
 *             .map(TextTable.Column::header).toList()));
 *     for (var row : table.rows()) {
 *         out.append('\n').append(String.join("\t", row));
 *     }
 *     return out.toString();
 * };
 * String output = table.render(tsv);
 * }</pre>
 *
 * @apiNote Custom implementations should reject a {@code null} table with
 * {@link NullPointerException}. Stateless renderers can be passed directly to
 * {@link TextTable#render(TableRenderer)} and shared across threads.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see TextTable#render(TableRenderer)
 * @since 1.0.0
 */
@FunctionalInterface
public interface TableRenderer {
    /**
     * Renders the table in the chosen output format.
     *
     * @param table the table to render
     * @return the rendered text
     */
    String render(TextTable table);
}
