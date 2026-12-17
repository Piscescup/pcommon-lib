package io.github.piscescup.pcommon.text.tree.render;

import io.github.piscescup.pcommon.text.table.TableStyle;
import io.github.piscescup.pcommon.text.table.TextTable;
import io.github.piscescup.pcommon.text.tree.TextTree;
import io.github.piscescup.pcommon.text.tree.TreeStyle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PlainTextTreeRendererTest {
    @Test
    void continuesBranchesThroughTablesAndTheirSiblingSubtrees() {
        var table = TextTable.builder().headers("#", "name").row(0, "Alice").row(1, "张三").build();
        var tree = TextTree.builder("Department")
            .child("members (2)", members -> members
                .block("Team")
                .table(table)
                .block("Tasks")
                .child("[0].tasks", tasks -> tasks.child("Design").child("Review"))
                .child("[1].tasks", tasks -> tasks.child("Test")))
            .child("office = 上海")
            .build();
        assertEquals("""
            Department
            ├── members (2)
            │   Team
            │   ┌───┬───────┐
            │   │ # │ name  │
            │   ├───┼───────┤
            │   │ 0 │ Alice │
            │   │ 1 │ 张三  │
            │   └───┴───────┘
            │   Tasks
            │   ├── [0].tasks
            │   │   ├── Design
            │   │   └── Review
            │   └── [1].tasks
            │       └── Test
            └── office = 上海""", tree.toPlainText());
        assertEquals(tree.toPlainText(), tree.toPlainText(TreeStyle.SINGLE));
    }

    @Test
    void stylesBranchesAndRendersTheSameSubtreeInItsCurrentPosition() {
        var subtree = TextTree.builder("A").child("B").build();
        var tree = TextTree.builder("Root").child(subtree).child(subtree).build();
        assertEquals("Root\n├── A\n│   └── B\n└── A\n    └── B", tree.toPlainText());
        assertEquals("Root\n├── A\n│   ╰── B\n╰── A\n    ╰── B", tree.toPlainText(TreeStyle.ROUNDED));
        assertEquals("Root\n╠══ A\n║   ╚══ B\n╚══ A\n    ╚══ B", tree.toPlainText(TreeStyle.DOUBLE));
        assertEquals("Root\n|-- A\n|   `-- B\n`-- A\n    `-- B", tree.toPlainText(TreeStyle.ASCII));
        assertEquals("Root\n    A\n        B\n    A\n        B", tree.toPlainText(TreeStyle.INDENTED));
        assertEquals("A\n└── B", subtree.toPlainText());
    }

    @Test
    void matchesEmbeddedTableBordersToTheRequestedTreeStyle() {
        var table = TextTable.builder().headers("H").row("v").build();
        var tree = TextTree.builder("Root").table(table).build();
        assertEquals("Root\n" + table.toPlainText(), tree.toPlainText());
        assertEquals("Root\n" + table.toPlainText(TableStyle.ROUNDED), tree.toPlainText(TreeStyle.ROUNDED));
        assertEquals("Root\n" + table.toPlainText(TableStyle.DOUBLE), tree.toPlainText(TreeStyle.DOUBLE));
        assertEquals("Root\n" + table.toPlainText(TableStyle.ASCII), tree.toPlainText(TreeStyle.ASCII));
        assertEquals("Root\n" + table.toPlainText(TableStyle.BORDERLESS), tree.toPlainText(TreeStyle.INDENTED));
    }

    @Test
    void capturesIndentAndStyleSettingsBeforeTheBuilderIsReused() {
        var tree = TextTree.builder("A").child("B", b -> b.child("C")).child("D").build();
        var builder = PlainTextTreeRenderer.builder();
        var compact = builder.indent(2).build();
        var wide = builder.indent(6).style(TreeStyle.ASCII).build();
        assertEquals("A\n├ B\n│ └ C\n└ D", tree.render(compact));
        assertEquals("A\n|---- B\n|     `---- C\n`---- D", tree.render(wide));
        assertEquals("A\n   B\n      C\n   D", tree.render(builder.indent(3).style(TreeStyle.INDENTED).build()));
    }

    @Test
    void normalizesLineBreaksAndControlsWithoutLosingInternalBlankLines() {
        String block = "line\r\n\r\nnext\u0085\t\u001B[0m\u0007\n";
        var tree = TextTree.builder("Root\rTitle")
            .child("👩‍💻\u2028label", child -> child.block(block))
            .child("Final\u2029end")
            .build();
        assertEquals("Root\nTitle\n├── 👩‍💻\n│   label\n│   line\n│   \n│   next\n│       �[0m�\n└── Final\n    end",
            tree.toPlainText());
        assertEquals("Root\rTitle", tree.label());
        assertEquals(block, ((TextTree.TextBlock) tree.children().getFirst().blocks().getFirst()).text());
    }

    @Test
    void validatesInputs() {
        var builder = PlainTextTreeRenderer.builder();
        assertThrows(NullPointerException.class, () -> builder.style(null));
        assertThrows(IllegalArgumentException.class, () -> builder.indent(1));
        assertThrows(IllegalArgumentException.class, () -> builder.indent(-1));
        assertThrows(NullPointerException.class, () -> builder.build().render(null));
    }
}
