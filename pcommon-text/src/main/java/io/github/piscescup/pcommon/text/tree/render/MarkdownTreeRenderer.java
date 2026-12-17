package io.github.piscescup.pcommon.text.tree.render;

import io.github.piscescup.pcommon.text.escape.Escaper;
import io.github.piscescup.pcommon.text.tree.TextTree;

import java.util.regex.Pattern;

/**
 * Renders a tree as a GitHub Flavored Markdown list. Each level uses two
 * spaces of indentation. Labels are literal text with {@code <br>} line
 * breaks. Text blocks use code fences long enough to contain embedded
 * backticks, and tables are rendered as nested Markdown pipe tables.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class MarkdownTreeRenderer implements TreeRenderer {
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
    private static final Pattern ORDERED_LIST = Pattern.compile("^(\\d{1,9})([.)])(?=\\s|$)");
    private static final Pattern BACKTICKS = Pattern.compile("`+");

    /**
     * Creates a reusable Markdown renderer.
     */
    public MarkdownTreeRenderer() {
    }

    /**
     * Renders the root and its descendants with their blocks in insertion order.
     *
     * @param tree the tree to render
     * @return Markdown with LF line separators and no trailing newline
     * @throws NullPointerException if the tree is null
     */
    @Override
    public String render(TextTree tree) {
        var markdown = new StringBuilder();
        TreeTraversal.walk(tree, (node, depth, last) -> {
            int indent = depth * 2;
            markdown.repeat(' ', indent).append("- ").append(label(node.label())).append('\n');
            for (var block : node.blocks()) {
                String body = switch (block) {
                    case TextTree.TextBlock text -> fenced(text.text());
                    case TextTree.TableBlock table -> table.table().toMarkdown();
                };
                markdown.append('\n').append(body.indent(indent + 2));
            }
            if (!node.blocks().isEmpty()) markdown.append('\n');
        }, (node, depth, last) -> {
        });
        while (markdown.charAt(markdown.length() - 1) == '\n') markdown.setLength(markdown.length() - 1);
        return markdown.toString();
    }

    private static String label(String value) {
        String escaped = HtmlTreeRenderer.escapeLabel(INLINE.escape(value));
        // A blank marker or a standalone HTML break can swallow a nested Markdown list.
        if (escaped.isEmpty() || escaped.startsWith("<br>")) return "<span>" + escaped + "</span>";
        return switch (escaped.charAt(0)) {
            case ' ' -> "&#32;" + escaped.substring(1);
            case '\t' -> "&#9;" + escaped.substring(1);
            case '#', '-', '+' -> "\\" + escaped;
            default -> ORDERED_LIST.matcher(escaped).replaceFirst("$1\\\\$2");
        };
    }

    private static String fenced(String text) {
        String body = HtmlTreeRenderer.normalize(text);
        int length = 3;
        var runs = BACKTICKS.matcher(body);
        while (runs.find()) length = Math.max(length, runs.end() - runs.start() + 1);
        String fence = "`".repeat(length);
        String end = body.isEmpty() || body.endsWith("\n") ? "" : "\n";
        return fence + "\n" + body + end + fence;
    }
}
