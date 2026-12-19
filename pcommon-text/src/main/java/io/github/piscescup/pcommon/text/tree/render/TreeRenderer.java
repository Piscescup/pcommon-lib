package io.github.piscescup.pcommon.text.tree.render;

import io.github.piscescup.pcommon.text.tree.TextTree;

/**
 * Strategy interface for converting an immutable {@link TextTree} snapshot to
 * text.
 *
 * <p>Renderers inspect each node's {@link TextTree#label()},
 * {@link TextTree#blocks()} (handling the sealed {@link TextTree.Block}
 * variants {@link TextTree.TextBlock} and {@link TextTree.TableBlock}), and
 * {@link TextTree#children()} without revisiting original data sources.
 * Built-in implementations include {@link PlainTextTreeRenderer},
 * {@link MarkdownTreeRenderer}, and {@link HtmlTreeRenderer}, all of which are
 * stateless, immutable, thread-safe, and reject {@code null} trees with
 * {@link NullPointerException}.
 *
 * <pre>{@code
 * TreeRenderer labelOnly = TextTree::label;
 * String label = TextTree.builder("root")
 *         .child("leaf")
 *         .build()
 *         .render(labelOnly);
 * }</pre>
 *
 * @apiNote Because a {@link TextTree} subtree may be attached under multiple
 * parents and trees may be deeply nested, custom renderers should traverse
 * iteratively and visit each occurrence independently.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see TextTree#render(TreeRenderer)
 * @since 1.0.0
 */
@FunctionalInterface
public interface TreeRenderer {
    /**
     * Renders a tree in the chosen format.
     *
     * @param tree the root of the tree to render
     * @return the rendered text
     */
    String render(TextTree tree);
}
