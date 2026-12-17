package io.github.piscescup.pcommon.text.tree.render;

import io.github.piscescup.pcommon.text.escape.Escaper;
import io.github.piscescup.pcommon.text.tree.TextTree;

import java.util.regex.Pattern;

/**
 * Renders a tree as nested HTML unordered lists. Each list item contains
 * its escaped label, its text or table blocks and finally its child list.
 * Label line breaks become {@code <br>}. Text blocks preserve whitespace
 * in {@code <pre>} elements, and tables retain their HTML structure.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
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
