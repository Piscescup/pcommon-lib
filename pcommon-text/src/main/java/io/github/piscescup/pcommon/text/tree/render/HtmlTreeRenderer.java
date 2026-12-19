package io.github.piscescup.pcommon.text.tree.render;

import io.github.piscescup.pcommon.text.escape.Escaper;
import io.github.piscescup.pcommon.text.tree.TextTree;

import java.util.regex.Pattern;

/**
 * Renders a {@link TextTree} as nested HTML unordered lists ({@code <ul>}).
 *
 * <p>Each node emits an {@code <li>} containing its escaped label, followed by
 * its body blocks and then its child list, all in insertion order. Output uses
 * four spaces per nesting level (starting at two spaces inside the outer
 * {@code <ul>}), LF line separators, and no trailing newline. Labels escape
 * HTML text characters via {@link Escaper#htmlText()} and convert each
 * {@code \R} line break to {@code <br>}.
 *
 * <p>Body blocks are formatted according to their type:
 * {@link TextTree.TextBlock} normalizes line breaks to LF, escapes HTML text,
 * and wraps the result in {@code <pre>...</pre>} (inserting an extra leading
 * LF when the body begins with LF, because HTML parsers discard the first LF
 * immediately following {@code <pre>}); {@link TextTree.TableBlock} embeds the
 * output of {@code table.toHtml()} indented beneath the list item.
 *
 * <p>Instances are stateless, immutable, and safe for concurrent reuse across
 * threads. Traversal is iterative, visiting each occurrence of a shared
 * subtree independently.
 *
 * <pre>{@code
 * var tree = TextTree.builder("Service")
 *         .block("status = ok")
 *         .child("health")
 *         .build();
 * String html = tree.render(new HtmlTreeRenderer());
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see TreeRenderer
 * @see MarkdownTreeRenderer
 * @see PlainTextTreeRenderer
 * @since 1.0.0
 */
public final class HtmlTreeRenderer implements TreeRenderer {
    private static final Escaper HTML = Escaper.htmlText();
    private static final Pattern LINE_BREAK = Pattern.compile("\\R");

    /**
     * Creates a reusable HTML renderer.
     */
    public HtmlTreeRenderer() {
    }

    /**
     * Renders the entire tree as a standalone list fragment.
     *
     * @param tree the tree to render
     * @return HTML with LF line separators and no trailing newline
     * @throws NullPointerException if the tree is null
     */
    @Override
    public String render(TextTree tree) {
        var html = new StringBuilder("<ul>\n");
        TreeTraversal.walk(tree, (node, depth, last) -> {
            int indent = depth * 4 + 2;
            html.repeat(' ', indent).append("<li>").append(escapeLabel(node.label()));
            for (var block : node.blocks()) {
                html.append('\n');
                switch (block) {
                    case TextTree.TextBlock text -> {
                        String body = normalize(text.text());
                        html.repeat(' ', indent + 2).append("<pre>");
                        // HTML parsers consume the first LF immediately after a pre start tag.
                        if (body.startsWith("\n")) html.append('\n');
                        html.append(HTML.escape(body)).append("</pre>");
                    }
                    case TextTree.TableBlock table -> {
                        html.append(table.table().toHtml().indent(indent + 2));
                        html.setLength(html.length() - 1);
                    }
                }
            }
            if (!node.children().isEmpty()) html.append('\n').repeat(' ', indent + 2).append("<ul>\n");
        }, (node, depth, last) -> {
            int indent = depth * 4 + 2;
            if (!node.children().isEmpty()) html.repeat(' ', indent + 2).append("</ul>");
            if (!node.children().isEmpty() || !node.blocks().isEmpty()) html.append('\n').repeat(' ', indent);
            html.append("</li>\n");
        });
        return html.append("</ul>").toString();
    }

    // Markdown labels also use HTML entities and explicit line breaks.
    static String escapeLabel(String label) {
        return LINE_BREAK.matcher(HTML.escape(label)).replaceAll("<br>");
    }

    static String normalize(String text) {
        return LINE_BREAK.matcher(text).replaceAll("\n");
    }
}
