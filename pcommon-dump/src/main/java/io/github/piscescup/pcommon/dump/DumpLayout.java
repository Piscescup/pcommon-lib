package io.github.piscescup.pcommon.dump;

import io.github.piscescup.pcommon.dump.DumpNode.*;
import io.github.piscescup.pcommon.text.table.Alignment;
import io.github.piscescup.pcommon.text.table.TableColumn;
import io.github.piscescup.pcommon.text.table.TextTable;
import io.github.piscescup.pcommon.text.tree.TextTree;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Function;

/**
 * Projects captured nodes onto tables and trees without revisiting source
 * objects. A table shows one summary per cell. In a tree, a cell with
 * more detail also gets a subtree identified by its zero-based row index.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
final class DumpLayout {
    private final DumpNode root;
    private final String title;
    private final boolean showTypes;

    /**
     * Creates a reusable projection of a snapshot.
     *
     * @param root      the captured value
     * @param title     the optional heading, or null for the default
     * @param showTypes whether to include property and cell types
     */
    DumpLayout(DumpNode root, String title, boolean showTypes) {
        this.root = root;
        this.title = title;
        this.showTypes = showTypes;
    }

    /**
     * {@return the plain-text view of the snapshot}
     */
    String toPlainText() {
        return render(TextTree::toPlainText, TextTable::toPlainText);
    }

    /**
     * {@return the Markdown view with native pipe tables}
     */
    String toMarkdown() {
        return render(TextTree::toMarkdown, TextTable::toMarkdown);
    }

    /**
     * {@return the HTML fragment with escaped text and native tables}
     */
    String toHtml() {
        return render(TextTree::toHtml, TextTable::toHtml);
    }

    private String render(Function<TextTree, String> treeRenderer, Function<TextTable, String> tableRenderer) {
        var tree = toTree();
        if (title == null && tree.children().isEmpty() && tree.blocks().size() == 1
            && tree.blocks().getFirst() instanceof TextTree.TableBlock block) {
            return tableRenderer.apply(block.table());
        }
        return treeRenderer.apply(tree);
    }

    /**
     * {@return the complete tree, including nested tables and any truncation notices}
     */
    TextTree toTree() {
        if (isNull(root) || root instanceof ErrorNode) {
            String value = summary(root);
            return TextTree.builder(title == null ? value : title + " = " + value).build();
        }
        return tree(root, title, root.typeName());
    }

    private TextTree tree(DumpNode node, String name, String type) {
        String label = name == null ? node.typeName() : label(name, type);
        switch (node) {
            case ObjectNode object -> {
                if (node != root && (!showTypes || !sameType(type, object.typeName()))) {
                    label += " = " + object.typeName();
                }
                var builder = TextTree.builder(label);
                if (object.properties().isEmpty()) builder.child("<no readable properties>");
                for (var property : object.properties()) {
                    builder.child(tree(property.value(), property.name(), property.typeName()));
                }
                return builder.build();
            }
            case CollectionNode items -> {
                var builder = TextTree.builder(label + " " + summary(items));
                if (!items.elements().isEmpty()) builder.table(collection(items, builder));
                if (items.truncated()) builder.child("… truncated");
                return builder.build();
            }
            case MapNode map -> {
                var builder = TextTree.builder(label + " " + summary(map));
                if (!map.entries().isEmpty()) builder.table(map(map, builder));
                if (map.truncated()) builder.child("… truncated");
                return builder.build();
            }
            default -> {
                String value = summary(node);
                return TextTree.builder(name == null && !showTypes ? value : label + " = " + value).build();
            }
        }
    }

    /**
     * {@return a flat summary of the root, without subtree details or presentation headings}
     */
    TextTable toTable() {
        return switch (root) {
            case ObjectNode object -> {
                var properties = object.properties();
                var table = TextTable.from(properties).column("Property", PropertyNode::name);
                if (showTypes) table.column("Type", PropertyNode::typeName);
                table.column(valueColumn("Value", properties, PropertyNode::value));
                yield table.build();
            }
            case CollectionNode items -> collection(items, null);
            case MapNode map -> map(map, null);
            default -> values(List.of(root), showTypes, null);
        };
    }

    private String label(String name, String type) {
        return showTypes && !type.isEmpty() ? name + ": " + type : name;
    }

    private static boolean sameType(String declared, String runtime) {
        return declared.equals(runtime) || declared.startsWith(runtime + "<");
    }

    private TextTable collection(CollectionNode collection, TextTree.Builder parent) {
        var items = collection.elements();
        var first = items.stream().filter(item -> !isNull(item)).findFirst().orElse(null);
        if (first instanceof ObjectNode sample && !sample.properties().isEmpty()
            && items.stream().allMatch(item -> isNull(item) || matches(sample, item))) {
            var columns = new ArrayList<Column<DumpNode>>();
            for (int i = 0; i < sample.properties().size(); i++) {
                int index = i;
                var property = sample.properties().get(i);
                columns.add(new Column<>(label(property.name(), property.typeName()), "." + property.name(),
                    row -> row instanceof ObjectNode object ? object.properties().get(index).value() : row));
            }
            return grid(items, columns, false, parent);
        }
        boolean mixed = first != null && items.stream()
            .anyMatch(item -> !isNull(item) && !item.typeName().equals(first.typeName()));
        return values(items, showTypes || mixed, parent);
    }

    private static boolean matches(ObjectNode sample, DumpNode item) {
        if (!(item instanceof ObjectNode row) || !sample.typeName().equals(row.typeName())
            || sample.properties().size() != row.properties().size()) return false;
        for (int i = 0; i < sample.properties().size(); i++) {
            var expected = sample.properties().get(i);
            var actual = row.properties().get(i);
            if (!expected.name().equals(actual.name()) || !expected.typeName().equals(actual.typeName())) return false;
        }
        return true;
    }

    private TextTable values(List<DumpNode> values, boolean types, TextTree.Builder parent) {
        return grid(values, List.of(new Column<>("Value", "", Function.identity())), types, parent);
    }

    private TextTable map(MapNode map, TextTree.Builder parent) {
        return grid(map.entries(), List.of(new Column<>("Key", ".key", EntryNode::key),
            new Column<>("Value", ".value", EntryNode::value)), showTypes, parent);
    }

    private record Column<T>(String heading, String suffix, Function<T, DumpNode> read) {
    }

    // Each column reads only immutable nodes. The same value drives the summary,
    // alignment and optional detail tree, even for a one-shot input sequence.
    private <T> TextTable grid(List<T> rows, List<Column<T>> columns, boolean types, TextTree.Builder parent) {
        boolean indexed = false;
        for (int i = 0; i < rows.size(); i++) {
            for (var column : columns) {
                var node = column.read.apply(rows.get(i));
                if (hasDetails(node)) {
                    indexed = true;
                    if (parent != null) parent.child(tree(node, "[" + i + "]" + column.suffix, node.typeName()));
                }
            }
        }
        var table = TextTable.from(rows);
        if (indexed) {
            int[] index = {0};
            table.column("#", ignored -> index[0]++);
        }
        for (var column : columns) {
            if (types) {
                String heading = columns.size() == 1 ? "Type" : column.heading + " type";
                table.column(heading, row -> column.read.apply(row).typeName());
            }
            table.column(valueColumn(column.heading, rows, column.read));
        }
        return table.build();
    }

    private static <T> TableColumn<T> valueColumn(String heading, List<T> rows, Function<T, DumpNode> read) {
        var column = TableColumn.of(heading, (T row) -> summary(read.apply(row)));
        boolean numeric = false;
        for (var row : rows) {
            var value = read.apply(row);
            if (isNull(value)) continue;
            if (!(value instanceof ValueNode scalar && scalar.numeric())) return column;
            numeric = true;
        }
        return numeric ? column.align(Alignment.RIGHT) : column;
    }

    private static boolean isNull(DumpNode node) {
        return node instanceof ValueNode value && value.typeName().equals("null");
    }

    private static boolean hasDetails(DumpNode node) {
        return switch (node) {
            case ObjectNode object -> !object.properties().isEmpty();
            case CollectionNode items -> !items.elements().isEmpty() || items.truncated();
            case MapNode map -> !map.entries().isEmpty() || map.truncated();
            default -> false;
        };
    }

    private static String summary(DumpNode node) {
        return switch (node) {
            case ValueNode value -> value.text();
            case ObjectNode object -> object.properties().isEmpty()
                ? object.typeName() + " <no readable properties>" : object.typeName();
            case CollectionNode items -> count(items.elements().size(), items.totalSize(), items.truncated());
            case MapNode map -> count(map.entries().size(), map.totalSize(), map.truncated());
            case ReferenceNode ref -> "<circular reference: " + ref.targetPath() + ">";
            case ErrorNode error -> "<error: " + error.typeName() + ">";
        };
    }

    private static String count(int shown, OptionalInt total, boolean truncated) {
        if (!truncated) return "(" + shown + ")";
        return total.isPresent() ? "(" + shown + " of " + total.getAsInt() + ")" : "(≥" + shown + ")";
    }
}
