package io.github.piscescup.pcommon.text.table.render;

import io.github.piscescup.pcommon.text.escape.Escaper;
import io.github.piscescup.pcommon.text.table.Alignment;
import io.github.piscescup.pcommon.text.table.TextTable;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Renders a {@link TextTable} as a standalone HTML {@code <table>} fragment
 * with {@code <thead>} and {@code <tbody>} sections.
 *
 * <p>Each header cell uses {@code <th scope="col">} and each data cell uses
 * {@code <td>}, both carrying an inline {@code style="text-align: ..."}
 * attribute derived from the column's {@link Alignment}. Cell and header text
 * is escaped for HTML text content via {@link Escaper#htmlText()} (encoding
 * {@code &}, {@code <}, and {@code >}, without escaping quotes), and each
 * {@code \R} line break becomes {@code <br>}. Output uses LF line separators
 * with no trailing newline.
 *
 * <p>Column width limits ({@code minWidth}, {@code maxWidth}) and overflow
 * policies are not applied. Instances are stateless, immutable, and safe for
 * concurrent reuse across threads.
 *
 * <pre>{@code
 * var table = TextTable.builder()
 *         .headers("Name", "Note")
 *         .row("Alice", "a < b\nnext")
 *         .build();
 * String html = table.render(new HtmlTableRenderer());
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see TableRenderer
 * @see MarkdownTableRenderer
 * @see PlainTextTableRenderer
 * @since 1.0.0
 */
public final class HtmlTableRenderer implements TableRenderer {
    private static final Escaper HTML = Escaper.htmlText();
    private static final Pattern LINE_BREAK = Pattern.compile("\\R");

    /**
     * Creates a reusable HTML renderer.
     */
    public HtmlTableRenderer() {
    }

    /**
     * Renders the table without applying console width limits.
     *
     * @param table the table to render
     * @return an HTML table fragment with LF line separators and no trailing newline
     * @throws NullPointerException if the table is null
     */
    @Override
    public String render(TextTable table) {
        Objects.requireNonNull(table, "table");
        var columns = table.columns();
        var html = new StringBuilder("<table>\n  <thead>\n    <tr>\n");
        for (var column : columns) {
            appendCell(html, true, column.alignment(), column.header());
        }
        html.append("    </tr>\n  </thead>\n  <tbody>\n");
        for (var row : table.rows()) {
            html.append("    <tr>\n");
            for (int i = 0; i < columns.size(); i++) {
                appendCell(html, false, columns.get(i).alignment(), row.get(i));
            }
            html.append("    </tr>\n");
        }
        return html.append("  </tbody>\n</table>").toString();
    }

    private static void appendCell(StringBuilder html, boolean header, Alignment alignment, String text) {
        html.append(header ? "      <th scope=\"col\"" : "      <td")
            .append(" style=\"text-align: ").append(alignment.name().toLowerCase(Locale.ROOT)).append("\">")
            .append(escapeText(text))
            .append(header ? "</th>\n" : "</td>\n");
    }

    // Markdown table cells also use HTML text entities and explicit line breaks.
    static String escapeText(String text) {
        return LINE_BREAK.matcher(HTML.escape(text)).replaceAll("<br>");
    }
}
