package io.github.piscescup.pcommon.dump;

import io.github.piscescup.pcommon.dump.DumpNode.*;
import io.github.piscescup.pcommon.text.table.Alignment;
import io.github.piscescup.pcommon.text.table.TextTable;
import io.github.piscescup.pcommon.text.tree.TextTree;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.*;

class DumpLayoutTest {
    private static final ValueNode NULL = new ValueNode("null", "null", false);
    private static final ValueNode NUMBER = new ValueNode("Integer", "20", true);
    private static final ValueNode NAME = new ValueNode("String", "Alice", false);
    private static final ObjectNode USER = new ObjectNode("User", List.of(
        new PropertyNode("name", "String", NAME), new PropertyNode("age", "int", NUMBER)));

    private static CollectionNode list(DumpNode... elements) {
        return new CollectionNode("List", List.of(elements), OptionalInt.of(elements.length), false);
    }

    private static DumpLayout layout(DumpNode root) {
        return new DumpLayout(root, null, false);
    }

    private static List<String> headers(TextTable table) {
        return table.columns().stream().map(TextTable.Column::header).toList();
    }

    @Test
    void handlesScalarsAsTextOrSingleCellTablesAndEscapesUntrustedLabels() {
        var scalar = layout(new ValueNode("String", "<script>\r\n*test*\u001B", false));
        assertEquals("<script>\n*test*�", scalar.toPlainText());
        assertTrue(scalar.toMarkdown().contains("&lt;script&gt;<br>\\*test\\*"));
        assertTrue(scalar.toHtml().contains("&lt;script&gt;<br>*test*"));
        assertFalse(scalar.toHtml().contains("<script>"));
        assertEquals("null", layout(NULL).toPlainText());
        assertEquals(List.of(List.of("null")), layout(NULL).toTable().rows());
        var typed = new DumpLayout(NUMBER, null, true);
        assertEquals("Integer = 20", typed.toPlainText());
        assertEquals(List.of("Type", "Value"), headers(typed.toTable()));
        assertEquals(List.of(List.of("Integer", "20")), typed.toTable().rows());
    }

    @Test
    void separatesObjectHeadingsFromTheVerticalPropertyTable() {
        assertEquals("User\n├── name = Alice\n└── age = 20", layout(USER).toPlainText());
        var dump = new DumpLayout(USER, "Selected", true);
        assertEquals("Selected: User\n├── name: String = Alice\n└── age: int = 20", dump.toPlainText());
        assertEquals(List.of("Property", "Type", "Value"), headers(dump.toTable()));
        assertEquals(List.of(List.of("name", "String", "Alice"), List.of("age", "int", "20")),
            dump.toTable().rows());
        assertEquals(List.of("Property", "Value"), headers(layout(USER).toTable()));
    }

    @Test
    void showsRuntimeTypesOfPolymorphicObjectsWithoutRepeatingMatchingNames() {
        var box = new ObjectNode("Box", List.of(new PropertyNode("content", "Object", USER),
            new PropertyNode("user", "User", USER), new PropertyNode("owner", "User<String>", USER)));
        var typed = new DumpLayout(box, null, true).toTree();
        assertEquals(List.of("content: Object = User", "user: User", "owner: User<String>"),
            typed.children().stream().map(TextTree::label).toList());
        assertEquals("content = User", layout(box).toTree().children().getFirst().label());
    }

    @Test
    void omitsRedundantRootTypesForNullsAndErrorsButKeepsTitles() {
        assertEquals("null", new DumpLayout(NULL, null, true).toPlainText());
        assertEquals("Missing = null", new DumpLayout(NULL, "Missing", true).toPlainText());
        var failure = new ErrorNode("IllegalStateException");
        assertEquals("<error: IllegalStateException>", new DumpLayout(failure, null, true).toPlainText());
        assertEquals("Read = <error: IllegalStateException>", new DumpLayout(failure, "Read", true).toPlainText());
    }

    @Test
    void rendersHomogeneousObjectsDirectlyAndAlignsNumbersAcrossNullRows() {
        var dump = layout(list(NULL, USER));
        var table = dump.toTable();
        assertEquals(List.of("name", "age"), headers(table));
        assertEquals(List.of(List.of("null", "null"), List.of("Alice", "20")), table.rows());
        assertEquals(Alignment.RIGHT, table.columns().get(1).alignment());
        assertEquals(table.toPlainText(), dump.toPlainText());
        assertEquals(table.toHtml(), dump.toHtml());
        assertEquals(table.toMarkdown(), dump.toMarkdown());
        var typed = new DumpLayout(list(USER), "People", true);
        assertEquals(List.of("name: String", "age: int"), headers(typed.toTable()));
        assertEquals("People: List (1)", typed.toTree().label());
        assertTrue(typed.toPlainText().startsWith("People: List (1)\n"));
        assertEquals(List.of("Value"), headers(layout(list(NUMBER, NULL)).toTable()));
        assertEquals(List.of("Value"), headers(layout(list(NULL, NULL)).toTable()));
        var values = new DumpLayout(list(NULL, NUMBER), null, true).toTable();
        assertEquals(List.of("Type", "Value"), headers(values));
        assertEquals(List.of(List.of("null", "null"), List.of("Integer", "20")), values.rows());
    }

    @Test
    void placesDetailTablesUnderIndexedSummaryRowsOnlyWhenNeeded() {
        var tasks = list(new ValueNode("String", "Design", false), new ValueNode("String", "Review", false));
        var alice = new ObjectNode("User", List.of(new PropertyNode("name", "String", NAME),
            new PropertyNode("tasks", "List<String>", tasks)));
        var bob = new ObjectNode("User", List.of(
            new PropertyNode("name", "String", new ValueNode("String", "Bob", false)),
            new PropertyNode("tasks", "List<String>", list())));
        var node = new ObjectNode("Department", List.of(new PropertyNode("members", "List<User>", list(alice, bob))));
        var dump = layout(node);
        var members = dump.toTree().children().getFirst();
        assertEquals("members (2)", members.label());
        var table = ((TextTree.TableBlock) members.blocks().getFirst()).table();
        assertEquals(List.of("#", "name", "tasks"), headers(table));
        assertEquals(List.of(List.of("0", "Alice", "(2)"), List.of("1", "Bob", "(0)")), table.rows());
        assertEquals(1, members.children().size());
        var details = members.children().getFirst();
        assertEquals("[0].tasks (2)", details.label());
        assertEquals(List.of(List.of("Design"), List.of("Review")),
            ((TextTree.TableBlock) details.blocks().getFirst()).table().rows());
        assertEquals(2, dump.toHtml().split("<table>", -1).length - 1);
        assertTrue(dump.toMarkdown().contains("| # | name | tasks |"));
    }

    @Test
    void keepsMixedRowsAndIncompatiblePropertyListsAvailableAsDetails() {
        var dump = layout(list(NAME, USER, NUMBER));
        assertEquals(List.of("#", "Type", "Value"), headers(dump.toTable()));
        assertEquals(List.of("1", "User", "User"), dump.toTable().rows().get(1));
        assertTrue(dump.toPlainText().contains("[1] = User"));
        var longer = new ObjectNode("User", List.of(new PropertyNode("name", "String", NAME)));
        var alternate = new ObjectNode("User", List.of(new PropertyNode("alias", "String", NAME)));
        var generic = new ObjectNode("User", List.of(new PropertyNode("name", "Object", NAME)));
        for (var different : List.of(USER, alternate, generic, new ObjectNode("Other", longer.properties()), NAME)) {
            var rows = layout(list(longer, different));
            assertEquals(2, rows.toTable().rows().size());
            assertTrue(rows.toPlainText().contains("name = Alice"));
        }
    }

    @Test
    void retainsStructuredMapKeysAndValuesAndTheirTypes() {
        var map = new MapNode("Map", List.of(new EntryNode(NUMBER, NAME)), OptionalInt.of(1), false);
        assertEquals(List.of("Key", "Value"), headers(layout(map).toTable()));
        var nested = new MapNode("Map", List.of(new EntryNode(USER, map)), OptionalInt.of(1), false);
        var dump = new DumpLayout(nested, null, true);
        assertEquals(List.of("#", "Key type", "Key", "Value type", "Value"), headers(dump.toTable()));
        assertEquals(List.of("0", "User", "User", "Map", "(1)"), dump.toTable().rows().getFirst());
        assertEquals(List.of("[0].key: User", "[0].value: Map (1)"),
            dump.toTree().children().stream().map(TextTree::label).toList());
        assertTrue(dump.toPlainText().contains("Alice"));
    }

    @Test
    void exposesTruncationWithoutAddingInventedRowsOrAssumingAnUnknownTotal() {
        var prefix = new CollectionNode("Iterable", List.of(NUMBER), OptionalInt.empty(), true);
        var shortMap = new MapNode("Map", List.of(new EntryNode(NUMBER, prefix)), OptionalInt.of(9), true);
        assertEquals(1, layout(shortMap).toTable().rows().size());
        String output = layout(shortMap).toPlainText();
        assertTrue(output.contains("Map (1 of 9)"));
        assertTrue(output.contains("[0].value (≥1)"));
        assertTrue(output.endsWith("… truncated"));
        assertEquals("List (0)", layout(list()).toPlainText());
        var empty = new MapNode("Map", List.of(), OptionalInt.of(0), false);
        assertEquals("Map (0)", layout(empty).toPlainText());
        assertTrue(layout(list(empty)).toTree().children().isEmpty());
        var none = new MapNode("Map", List.of(), OptionalInt.empty(), true);
        assertTrue(layout(list(none)).toPlainText().contains("… truncated"));
        assertTrue(layout(list(new CollectionNode("List", List.of(), OptionalInt.of(5), true)))
            .toPlainText().contains("[0] (0 of 5)"));
    }

    @Test
    void showsReferencesFailuresAndOmittedProperties() {
        var value = new ObjectNode("User", List.of(
            new PropertyNode("manager", "User", new ReferenceNode("User", "$")),
            new PropertyNode("secret", "String", new ErrorNode("IOException")),
            new PropertyNode("…", "", new ValueNode("", "<node limit>", false))));
        var dump = new DumpLayout(value, null, true);
        assertEquals("""
            User
            ├── manager: User = <circular reference: $>
            ├── secret: String = <error: IOException>
            └── … = <node limit>""", dump.toPlainText());
        assertTrue(dump.toHtml().contains("&lt;error: IOException&gt;"));
        var unknown = new ObjectNode("Empty", List.of());
        assertTrue(layout(unknown).toPlainText().contains("<no readable properties>"));
        assertTrue(layout(list(unknown)).toPlainText().contains("<no readable properties>"));
    }
}
