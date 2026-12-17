package io.github.piscescup.pcommon.text.tree.render;

import io.github.piscescup.pcommon.text.tree.TextTree;

import java.util.ArrayDeque;
import java.util.Objects;

/**
 * Depth-first traversal shared by the built-in renderers. Each occurrence
 * of a subtree is visited independently, using one stack frame per level.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
final class TreeTraversal {
    private TreeTraversal() {
    }

    @FunctionalInterface
    interface Visit {
        void accept(TextTree node, int depth, boolean last);
    }

    private static final class Frame {
        final TextTree node;
        final boolean last;
        int nextChild;

        Frame(TextTree node, boolean last) {
            this.node = node;
            this.last = last;
        }
    }

    /**
     * Visits siblings in insertion order. The root is the only node at depth zero.
     *
     * @param root  the tree to walk
     * @param enter called before visiting each node's children
     * @param leave called after visiting each node's children
     */
    static void walk(TextTree root, Visit enter, Visit leave) {
        Objects.requireNonNull(root, "tree");
        var path = new ArrayDeque<Frame>();
        path.push(new Frame(root, true));
        enter.accept(root, 0, true);
        while (!path.isEmpty()) {
            var parent = path.peek();
            var children = parent.node.children();
            if (parent.nextChild == children.size()) {
                path.pop();
                leave.accept(parent.node, path.size(), parent.last);
            } else {
                var child = children.get(parent.nextChild++);
                boolean last = parent.nextChild == children.size();
                enter.accept(child, path.size(), last);
                path.push(new Frame(child, last));
            }
        }
    }
}
