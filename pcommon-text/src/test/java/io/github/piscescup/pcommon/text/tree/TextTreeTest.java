package io.github.piscescup.pcommon.text.tree;

import io.github.piscescup.pcommon.text.table.TextTable;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class TextTreeTest {
    @Test
    void preservesSeparateBlockAndChildOrderAcrossBuilderSnapshots() {
        var table = TextTable.builder().headers("H").row(5).build();
        var builder = TextTree.builder("Root").child("First").block("Before").table(table);
        var first = builder.build();
        var second = builder.block("After").child("Second").build();

        assertEquals("Root", first.label());
        assertEquals(List.of(new TextTree.TextBlock("Before"), new TextTree.TableBlock(table)), first.blocks());
        assertEquals("Root\nBefore\n" + table.toPlainText() + "\n└── First", first.toPlainText());
        assertEquals("Root\nBefore\n" + table.toPlainText() + "\nAfter\n├── First\n└── Second", second.toPlainText());
        assertThrows(UnsupportedOperationException.class, () -> first.blocks().clear());
        assertThrows(UnsupportedOperationException.class, () -> first.children().clear());
        assertTrue(first.children().getFirst().children().isEmpty());
    }

    @Test
    void snapshotsConfiguredChildrenImmediatelyAndOnlyOnce() {
        var captured = new AtomicReference<TextTree.Builder>();
        var count = new AtomicInteger();
        var builder = TextTree.builder("Root").child("Branch", branch -> {
            count.incrementAndGet();
            captured.set(branch.child("Leaf"));
        });
        captured.get().child("Later");
        var tree = builder.build();
        assertEquals("Root\n└── Branch\n    └── Leaf", tree.toPlainText());
        assertEquals(tree.toHtml(), builder.build().toHtml());
        assertEquals(tree.toMarkdown(), builder.build().toMarkdown());
        assertEquals(1, count.get());
    }

    @Test
    void reusesSubtreesAndConsumesChildSourcesOnlyOnce() {
        var a = TextTree.builder("a").build();
        var b = TextTree.builder("b").build();
        TextTree[] array = {a, b};
        var items = new ArrayList<>(List.of(b, a));
        var visits = new AtomicInteger();
        Iterable<TextTree> source = () -> {
            assertEquals(1, visits.incrementAndGet());
            return items.iterator();
        };
        var builder = TextTree.builder("root").children(array).children(source).child(a);
        array[0] = b;
        items.clear();
        var tree = builder.build();
        assertEquals(List.of(a, b, b, a, a), tree.children());
        assertSame(a, tree.children().getFirst());
        assertEquals(tree.toPlainText(), builder.build().toPlainText());
        assertEquals(1, visits.get());
    }

    @Test
    void retainsTheTableSnapshotForEveryFormatAndCustomRenderers() {
        var calls = new AtomicInteger();
        var table = TextTable.from(List.of(5)).column("age", n -> {
            calls.incrementAndGet();
            return n;
        }).build();
        var tree = TextTree.builder("root").child("users", table).build();
        var child = tree.children().getFirst();
        assertSame(table, assertInstanceOf(TextTree.TableBlock.class, child.blocks().getFirst()).table());
        assertEquals("root\n└── users\n" + table.toPlainText().indent(4).stripTrailing(), tree.toPlainText());
        assertTrue(tree.toMarkdown().contains("| age |"));
        assertTrue(tree.toHtml().contains("<table>"));
        assertEquals("users = 5", child.render(node -> {
            var block = (TextTree.TableBlock) node.blocks().getFirst();
            return node.label() + " = " + block.table().rows().getFirst().getFirst();
        }));
        assertEquals(1, calls.get());
    }

    @Test
    void failedChildConfigurationAndBatchesLeaveTheParentUnchanged() {
        var builder = TextTree.builder("Root").child("First");
        var child = TextTree.builder("Second").build();
        var failure = new IllegalStateException("failed");
        assertSame(failure, assertThrows(IllegalStateException.class, () -> builder.child("Partial", nested -> {
            nested.child("Never appended");
            throw failure;
        })));
        assertThrows(NullPointerException.class, () -> builder.children(child, null));
        assertThrows(NullPointerException.class, () -> builder.children(Arrays.asList(child, null)));
        assertEquals("Root\n└── First", builder.build().toPlainText());
    }

    @Test
    void rejectsNullsAtTheCallSiteAndAllowsEmptyText() {
        assertThrows(NullPointerException.class, () -> TextTree.builder(null));
        var builder = TextTree.builder("");
        assertThrows(NullPointerException.class, () -> builder.block(null));
        assertThrows(NullPointerException.class, () -> builder.table(null));
        assertThrows(NullPointerException.class, () -> builder.child((String) null));
        assertThrows(NullPointerException.class, () -> builder.child((TextTree) null));
        assertThrows(NullPointerException.class, () -> builder.child(null, b -> fail()));
        assertThrows(NullPointerException.class, () -> builder.child("x", (Consumer<TextTree.Builder>) null));
        assertThrows(NullPointerException.class, () -> builder.child("x", (TextTable) null));
        assertThrows(NullPointerException.class, () -> builder.children((TextTree[]) null));
        assertThrows(NullPointerException.class, () -> builder.children((Iterable<TextTree>) null));
        var empty = builder.build();
        assertEquals("", empty.toPlainText());
        assertThrows(NullPointerException.class, () -> empty.render(null));
        assertThrows(NullPointerException.class, () -> empty.toPlainText(null));
    }
}
