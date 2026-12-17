package io.github.piscescup.pcommon.text.tree.render;

import io.github.piscescup.pcommon.text.tree.TextTree;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TreeTraversalTest {
    @Test
    void visitsEveryOccurrenceWithItsOwnSiblingPosition() {
        var repeated = TextTree.builder("a").child("b").build();
        var tree = TextTree.builder("r").children(repeated, repeated).build();
        var steps = new ArrayList<String>();
        TreeTraversal.walk(tree,
            (node, depth, last) -> steps.add("+" + node.label() + depth + last),
            (node, depth, last) -> steps.add("-" + node.label() + depth + last));
        assertEquals(List.of("+r0true", "+a1false", "+b2true", "-b2true", "-a1false",
            "+a1true", "+b2true", "-b2true", "-a1true", "-r0true"), steps);
    }

    @Test
    void walksDeepSubtreesWithoutUsingTheJavaCallStack() {
        int levels = 20_000;
        var tree = TextTree.builder("leaf").build();
        for (int i = 1; i < levels; i++) {
            tree = TextTree.builder("parent").child(tree).build();
        }
        var entered = new AtomicInteger();
        var left = new AtomicInteger();
        TreeTraversal.walk(tree,
            (node, depth, last) -> assertEquals(entered.getAndIncrement(), depth),
            (node, depth, last) -> assertEquals(levels - left.incrementAndGet(), depth));
        assertEquals(levels, entered.get());
        assertEquals(levels, left.get());
    }
}
