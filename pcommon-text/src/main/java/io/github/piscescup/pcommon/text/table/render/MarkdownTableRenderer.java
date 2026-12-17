package io.github.piscescup.pcommon.text.table.render;

import io.github.piscescup.pcommon.text.escape.Escaper;
import io.github.piscescup.pcommon.text.table.TextTable;

import java.util.Objects;

/**
 * Renders a GitHub Flavored Markdown table. The delimiter row records the
 * alignment of each column. Header and data cells escape pipes, backslashes,
 * inline formatting delimiters and HTML text. Each line break becomes
 * {@code <br>} so that a table row occupies one line.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class MarkdownTableRenderer implements TableRenderer {
    private static final Escaper INLINE = Escaper.builder()
        .addEscape('\\', "\\\\")
        .addEscape('|', "\\|")
        .addEscape('`', "\\`")
        .addEscape('*', "\\*")
        .addEscape('_', "\\_")
        .addEscape('~', "\\~")
        .addEscape('[', "\\[")
        .addEscape(']', "\\]")
        .build();

    /**
     * Creates a reusable Markdown renderer.
     */
    public MarkdownTableRenderer() {
    }

    /**
     * Renders the table without applying console width limits.
     *
     * @param table the table to render
     * @return a Markdown table with LF line separators and no trailing newline
     * @throws NullPointerException if the table is null
     */
    @Override
    public String render(TextTable table) {
        Objects.requireNonNull(table, "table");
        var markdown = new StringBuilder("|");
        for (var column : table.columns()) {
            appendCell(markdown, column.header());
        }
        markdown.append("\n|");
        for (var column : table.columns()) {
            markdown.append(switch (column.alignment()) {
                case LEFT -> " :--- |";
                case CENTER -> " :---: |";
                case RIGHT -> " ---: |";
            });
        }
        for (var row : table.rows()) {
            markdown.append("\n|");
            for (String cell : row) {
                appendCell(markdown, cell);
            }
        }
        return markdown.toString();
    }

    private static void appendCell(StringBuilder markdown, String text) {
        markdown.append(' ').append(HtmlTableRenderer.escapeText(INLINE.escape(text))).append(" |");
    }
}
