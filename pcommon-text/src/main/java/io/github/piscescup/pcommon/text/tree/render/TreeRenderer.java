package io.github.piscescup.pcommon.text.tree.render;

import io.github.piscescup.pcommon.text.tree.TextTree;

/**
 * Converts a tree snapshot to text. Renderers can inspect each node's
 * label, ordered blocks and children, including the original table snapshots.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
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
