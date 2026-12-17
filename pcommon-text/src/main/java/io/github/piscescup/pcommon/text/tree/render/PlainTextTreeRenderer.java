package io.github.piscescup.pcommon.text.tree.render;

import io.github.piscescup.pcommon.text.table.TableStyle;
import io.github.piscescup.pcommon.text.table.render.PlainTextTableRenderer;
import io.github.piscescup.pcommon.text.tree.TextTree;
import io.github.piscescup.pcommon.text.tree.TreeStyle;

import java.util.regex.Pattern;

import static java.util.Objects.requireNonNull;

/**
 * Renders a tree with a branch on the first line of each child label.
 * Subsequent lines, text blocks and tables align with that label. A vertical
 * line continues through the entire subtree wherever a sibling follows.
 * Embedded tables use the corresponding border style.
 *
 * <p>Tabs expand to four spaces. Each line break becomes LF and other
 * control characters become U+FFFD. A final line break terminates the
 * last line of a label or block without adding an extra blank line.
 *
 * <pre>{@code
 * var renderer = PlainTextTreeRenderer.builder()
 *         .style(TreeStyle.ASCII)
 *         .indent(3)
 *         .build();
 * String text = tree.render(renderer);
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class PlainTextTreeRenderer implements TreeRenderer {
    private static final Pattern BREAK = Pattern.compile("\\R");
    private static final Pattern CONTROLS = Pattern.compile("[\\p{Cc}&&[^\\t-\\r\\x85]]");

    private final int indent;
    private final Branch branch;
    private final PlainTextTableRenderer tables;

    private PlainTextTreeRenderer(Builder builder) {
        indent = builder.indent;
        branch = switch (builder.style) {
            case SINGLE -> new Branch('├', '└', '─', '│', TableStyle.SINGLE);
            case ROUNDED -> new Branch('├', '╰', '─', '│', TableStyle.ROUNDED);
            case DOUBLE -> new Branch('╠', '╚', '═', '║', TableStyle.DOUBLE);
            case ASCII -> new Branch('|', '`', '-', '|', TableStyle.ASCII);
            case INDENTED -> new Branch(' ', ' ', ' ', ' ', TableStyle.BORDERLESS);
        };
        tables = PlainTextTableRenderer.builder().style(branch.tableStyle).build();
    }

    /**
     * Starts with single-line branches and four columns per level.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Renders the root label, the blocks of each node and its children in order.
     *
     * @param tree the tree to render
     * @return the plain text with LF separators and no added trailing newline
     * @throws NullPointerException if the tree is null
     */
    @Override
    public String render(TextTree tree) {
        var out = new StringBuilder();
        var prefix = new StringBuilder();
        TreeTraversal.walk(tree, (node, depth, last) -> {
            if (depth > 0) {
                out.append('\n').append(prefix).append(last ? branch.end : branch.tee)
                    .repeat(branch.horizontal, indent - 2).append(' ');
                prefix.append(last ? ' ' : branch.vertical).repeat(' ', indent - 1);
            }
            appendLines(out, prefix, node.label());
            for (var block : node.blocks()) {
                out.append('\n').append(prefix);
                String text = switch (block) {
                    case TextTree.TextBlock content -> content.text();
                    case TextTree.TableBlock content -> tables.render(content.table());
                };
                appendLines(out, prefix, text);
            }
        }, (node, depth, last) -> {
            if (depth > 0) prefix.setLength(prefix.length() - indent);
        });
        return out.toString();
    }

    private static void appendLines(StringBuilder out, StringBuilder prefix, String text) {
        String clean = CONTROLS.matcher(text).replaceAll("�").replace("\t", "    ");
        var breaks = BREAK.matcher(clean);
        int start = 0;
        while (breaks.find()) {
            out.append(clean, start, breaks.start());
            start = breaks.end();
            if (start < clean.length()) out.append('\n').append(prefix);
        }
        out.append(clean, start, clean.length());
    }

    private record Branch(char tee, char end, char horizontal, char vertical, TableStyle tableStyle) {
    }

    /**
     * Configures an immutable plain-text tree renderer.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder {
        private TreeStyle style = TreeStyle.SINGLE;
        private int indent = 4;

        private Builder() {
        }

        /**
         * Sets the branch style and the matching table borders.
         *
         * @param style the tree style
         * @return this builder
         * @throws NullPointerException if the style is null
         */
        public Builder style(TreeStyle style) {
            this.style = requireNonNull(style, "style");
            return this;
        }

        /**
         * Sets the width of each level, including the connector and the space
         * before the label. At width two the connector has no horizontal line.
         *
         * @param columns number of display columns per level
         * @return this builder
         * @throws IllegalArgumentException if fewer than two columns are requested
         */
        public Builder indent(int columns) {
            if (columns < 2) throw new IllegalArgumentException("Indent must be at least two columns");
            indent = columns;
            return this;
        }

        /**
         * Captures the current settings.
         *
         * @return a reusable renderer
         */
        public PlainTextTreeRenderer build() {
            return new PlainTextTreeRenderer(this);
        }
    }
}
