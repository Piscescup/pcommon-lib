package io.github.piscescup.pcommon.text.tree.render;

import io.github.piscescup.pcommon.text.escape.Escaper;
import io.github.piscescup.pcommon.text.tree.TextTree;

import java.util.regex.Pattern;

/**
 * Renders a {@link TextTree} as a GitHub Flavored Markdown unordered list.
 *
 * <p>Each node is emitted with a {@code - } marker indented by two spaces per
 * depth level, followed by its body blocks and children in insertion order.
 * Output uses LF line separators with all trailing newlines stripped.
 *
 * <p>Labels escape inline Markdown delimiters ({@code \}, {@code |},
 * {@code `}, {@code *}, {@code _}, {@code ~}, {@code [}, {@code ]}), encode
 * HTML text characters ({@code &}, {@code <}, {@code >}), and replace
 * {@code \R} line breaks with {@code <br>}. Additional leading guards prevent
 * list parsing ambiguities: empty labels or labels starting with {@code <br>}
 * are wrapped in {@code <span>...</span>}; a leading space or tab becomes
 * {@code &#32;} or {@code &#9;}; a leading {@code #}, {@code -}, or {@code +}
 * is backslash-escaped; and an ordered-list prefix (1–9 digits followed by
 * {@code .} or {@code )} and whitespace or end-of-line) has its delimiter
 * backslash-escaped.
 *
 * <p>{@link TextTree.TextBlock} bodies normalize {@code \R} to LF and use a
 * backtick code fence of length at least three and strictly longer than any
 * contiguous run of backticks in the text (without adding an extra blank line
 * when empty or already ending with LF). {@link TextTree.TableBlock} bodies
 * embed {@code table.toMarkdown()}. Both block kinds are indented beneath the
 * owning list item.
 *
 * <p>Instances are stateless, immutable, and safe for concurrent reuse across
 * threads. Traversal is iterative, visiting each occurrence of a shared
 * subtree independently.
 *
 * <pre>{@code
 * var tree = TextTree.builder("Notes")
 *         .block("Example:\n```java\nint x = 1;\n```")
 *         .child("1. first item")
 *         .build();
 * String markdown = new MarkdownTreeRenderer().render(tree);
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see TreeRenderer
 * @see HtmlTreeRenderer
 * @see PlainTextTreeRenderer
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
