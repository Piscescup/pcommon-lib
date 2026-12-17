package io.github.piscescup.pcommon.text.tree;

import io.github.piscescup.pcommon.text.table.TextTable;
import io.github.piscescup.pcommon.text.tree.render.HtmlTreeRenderer;
import io.github.piscescup.pcommon.text.tree.render.MarkdownTreeRenderer;
import io.github.piscescup.pcommon.text.tree.render.PlainTextTreeRenderer;
import io.github.piscescup.pcommon.text.tree.render.TreeRenderer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static java.util.Objects.requireNonNull;

/**
 * An immutable tree of labels, text and tables. Each node is itself a
 * {@code TextTree} and can be attached to multiple parents. Built-in
 * renderers show the label first, then all body blocks, then all children.
 * Blocks and children each retain their insertion order.
 *
 * <pre>{@code
 * var members = TextTable.builder()
 *         .headers("Name", "Tasks")
 *         .row("Alice", 2)
 *         .build();
 * var tree = TextTree.builder("Department")
 *         .child("name = Software")
 *         .child("members", node -> node
 *                 .table(members)
 *                 .child("Alice", tasks -> tasks.child("Design").child("Review")))
 *         .child("office = Shanghai")
 *         .build();
 * String text = tree.toPlainText();
 * String html = tree.toHtml();
 * }</pre>
 *
 * <p>Tables retain their structure until rendering. The tree stores only
 * immutable snapshots, so rendering never repeats builder callbacks or
 * reads the original data sources.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TextTree {
    private static final TreeRenderer PLAIN = PlainTextTreeRenderer.builder().build();
    private static final TreeRenderer MARKDOWN = new MarkdownTreeRenderer();
    private static final TreeRenderer HTML = new HtmlTreeRenderer();

    private final String label;
    private final List<Block> blocks;
    private final List<TextTree> children;

    private TextTree(Builder builder) {
        label = builder.label;
        blocks = List.copyOf(builder.blocks);
        children = List.copyOf(builder.children);
    }

    /**
     * A piece of node content displayed below the label without its own
     * branch connector.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public sealed interface Block permits TextBlock, TableBlock {
    }

    /**
     * Literal, possibly multiline text in a node's body.
     *
     * @param text the original text
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public record TextBlock(String text) implements Block {
        /**
         * Creates a text block.
         *
         * @param text the literal content
         * @throws NullPointerException if the text is null
         */
        public TextBlock {
            requireNonNull(text, "text");
        }
    }

    /**
     * A table snapshot rendered in the surrounding tree's output format.
     *
     * @param table the embedded table
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public record TableBlock(TextTable table) implements Block {
        /**
         * Creates a table block.
         *
         * @param table the immutable table snapshot
         * @throws NullPointerException if the table is null
         */
        public TableBlock {
            requireNonNull(table, "table");
        }
    }

    /**
     * Starts a tree with the given root label.
     *
     * @param label the root label, possibly empty
     * @return a new builder
     * @throws NullPointerException if the label is null
     */
    public static Builder builder(String label) {
        return new Builder(label);
    }

    /**
     * Returns the label as supplied to the builder.
     *
     * @return this node's label
     */
    public String label() {
        return label;
    }

    /**
     * Returns the body displayed between the label and the children.
     *
     * @return the immutable list of blocks in insertion order
     */
    public List<Block> blocks() {
        return blocks;
    }

    /**
     * Returns the direct children of this node.
     *
     * @return the immutable list of subtrees in insertion order
     */
    public List<TextTree> children() {
        return children;
    }

    /**
     * Renders this snapshot with a built-in or custom renderer.
     *
     * @param renderer the renderer to use
     * @return the rendered tree
     * @throws NullPointerException if the renderer is null
     */
    public String render(TreeRenderer renderer) {
        return requireNonNull(renderer, "renderer").render(this);
    }

    /**
     * Renders the tree with single-line connectors and four columns per level.
     *
     * @return the plain-text tree
     */
    public String toPlainText() {
        return render(PLAIN);
    }

    /**
     * Renders the tree and its embedded tables using the requested style.
     *
     * @param style the tree style
     * @return the plain-text tree
     * @throws NullPointerException if the style is null
     */
    public String toPlainText(TreeStyle style) {
        return render(PlainTextTreeRenderer.builder().style(style).build());
    }

    /**
     * Renders the tree as a nested Markdown list with embedded pipe tables.
     *
     * @return the Markdown tree
     */
    public String toMarkdown() {
        return render(MARKDOWN);
    }

    /**
     * Renders the tree as a nested HTML list with embedded HTML tables.
     *
     * @return an HTML fragment
     */
    public String toHtml() {
        return render(HTML);
    }

    /**
     * Collects content and subtrees for a single node. Each call to
     * {@link #build()} takes a snapshot of the current state.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder {
        private final String label;
        private final List<Block> blocks = new ArrayList<>();
        private final List<TextTree> children = new ArrayList<>();

        private Builder(String label) {
            this.label = requireNonNull(label, "label");
        }

        /**
         * Appends literal text to this node's body, before its children.
         *
         * @param text the text, which may span multiple lines
         * @return this builder
         * @throws NullPointerException if the text is null
         */
        public Builder block(String text) {
            blocks.add(new TextBlock(text));
            return this;
        }

        /**
         * Appends a table to this node's body in its original structured form.
         *
         * @param table the table snapshot
         * @return this builder
         * @throws NullPointerException if the table is null
         */
        public Builder table(TextTable table) {
            blocks.add(new TableBlock(table));
            return this;
        }

        /**
         * Appends a child that has only a label.
         *
         * @param label the child label
         * @return this builder
         * @throws NullPointerException if the label is null
         */
        public Builder child(String label) {
            return child(builder(label).build());
        }

        /**
         * Appends a reusable subtree. Its indentation and connectors are
         * determined by its position at render time.
         *
         * @param tree the child snapshot
         * @return this builder
         * @throws NullPointerException if the tree is null
         */
        public Builder child(TextTree tree) {
            children.add(requireNonNull(tree, "tree"));
            return this;
        }

        /**
         * Configures a new child immediately and appends its snapshot when
         * the callback returns successfully.
         *
         * @param label     the child label
         * @param configure the callback that populates the child
         * @return this builder
         * @throws NullPointerException if either argument is null
         */
        public Builder child(String label, Consumer<Builder> configure) {
            var nested = builder(label);
            requireNonNull(configure, "configure").accept(nested);
            return child(nested.build());
        }

        /**
         * Appends a child containing one table. Use {@link #child(String, Consumer)}
         * to add more blocks or children beneath the same label.
         *
         * @param label the child label
         * @param table the table snapshot
         * @return this builder
         * @throws NullPointerException if either argument is null
         */
        public Builder child(String label, TextTable table) {
            return child(builder(label).table(table).build());
        }

        /**
         * Appends existing subtrees in array order.
         *
         * @param trees the child snapshots
         * @return this builder
         * @throws NullPointerException if the array or any element is null
         */
        public Builder children(TextTree... trees) {
            children.addAll(List.of(trees));
            return this;
        }

        /**
         * Appends all subtrees from a finite source in encounter order.
         * The source is consumed once during this call.
         *
         * @param trees the child snapshots
         * @return this builder
         * @throws NullPointerException if the source or any element is null
         */
        public Builder children(Iterable<? extends TextTree> trees) {
            var batch = new ArrayList<TextTree>();
            for (var tree : requireNonNull(trees, "trees")) {
                batch.add(requireNonNull(tree, "tree"));
            }
            children.addAll(batch);
            return this;
        }

        /**
         * Captures the node. Subsequent changes to this builder leave
         * previously built trees unchanged.
         *
         * @return an immutable tree
         */
        public TextTree build() {
            return new TextTree(this);
        }
    }
}
