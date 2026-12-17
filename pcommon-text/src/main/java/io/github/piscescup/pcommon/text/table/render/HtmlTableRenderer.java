package io.github.piscescup.pcommon.text.table.render;

import io.github.piscescup.pcommon.text.escape.Escaper;
import io.github.piscescup.pcommon.text.table.Alignment;
import io.github.piscescup.pcommon.text.table.TextTable;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Renders a table as an HTML fragment with column headers and an explicit
 * body. Header and data cells share the column's text alignment. The renderer
 * escapes their full text and converts each line break to {@code <br>}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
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
