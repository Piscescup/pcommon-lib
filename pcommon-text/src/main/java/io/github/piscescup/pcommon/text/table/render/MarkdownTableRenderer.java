package io.github.piscescup.pcommon.text.table.render;

import io.github.piscescup.pcommon.text.escape.Escaper;
import io.github.piscescup.pcommon.text.table.TextTable;

import java.util.Objects;

/**
 * Renders a {@link TextTable} as a GitHub Flavored Markdown pipe table.
 *
 * <p>The delimiter row records each column's alignment as {@code :---} (left),
 * {@code :---:} (center), or {@code ---:} (right). Header and data cells escape
 * backslashes, pipes, backticks, {@code *}, {@code _}, {@code ~}, {@code [},
 * and {@code ]} with leading backslashes, escape HTML text characters
 * ({@code &}, {@code <}, {@code >}), and replace each {@code \R} line break
 * with {@code <br>} so every table row occupies a single line. Output uses LF
 * line separators with no trailing newline.
 *
 * <p>Column width limits ({@code minWidth}, {@code maxWidth}) and overflow
 * policies are not applied. Instances are stateless, immutable, and safe for
 * concurrent reuse across threads.
 *
 * <pre>{@code
 * var table = TextTable.builder()
 *         .headers("Name", "Expr")
 *         .row("sum", "a | b\nc < d")
 *         .build();
 * String markdown = new MarkdownTableRenderer().render(table);
 * }</pre>
 *
 * @implNote Inline Markdown escaping runs before HTML entity escaping and line
 * break conversion. Because the inline replacements contain no HTML
 * metacharacters or line breaks, the two passes do not double-escape output.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see TableRenderer
 * @see HtmlTableRenderer
 * @see PlainTextTableRenderer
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
