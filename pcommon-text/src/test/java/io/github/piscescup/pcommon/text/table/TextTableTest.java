package io.github.piscescup.pcommon.text.table;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class TextTableTest {
    private record User(String name, int age) {
    }

    @Test
    void capturesManualCellsAndIsolatesRowsColumnsAndBuilderChanges() {
        var name = new StringBuilder("Alice");
        Object[] row = {name, 20};
        var builder = TextTable.builder().headers("Name", "Age").row(row);
        row[1] = 99;
        TextTable table = builder.build();
        name.append(" Cooper");
        builder.row("Bob", 32);
        assertEquals(List.of(List.of("Alice", "20")), table.rows());
        assertEquals(List.of("Name", "Age"), table.columns().stream().map(TextTable.Column::header).toList());
        assertThrows(UnsupportedOperationException.class, () -> table.columns().clear());
        assertThrows(UnsupportedOperationException.class, () -> table.rows().clear());
        assertThrows(UnsupportedOperationException.class, () -> table.rows().getFirst().set(0, "Bob"));
        assertEquals("Name = Alice", table.render(t ->
            t.columns().getFirst().header() + " = " + t.rows().getFirst().getFirst()));
    }

    @Test
    void readsAOneShotSourceOnceAndRetainsNoLiveValuesOrCallbacks() {
        var calls = new ArrayList<String>();
        var users = new ArrayList<>(List.of(new User("Alice", 20), new User("Bob", 17)));
        var traversals = new AtomicInteger();
        Iterable<User> source = () -> {
            assertEquals(1, traversals.incrementAndGet());
            return users.iterator();
        };
        var builder = TextTable.from(source)
            .column("Name", user -> {
                calls.add(user.name());
                return user.name();
            })
            .column("Adult", user -> user.age() >= 18)
            .column(TableColumn.of("Age", User::age).format(age -> {
                calls.add(age);
                return age + " years";
            }));
        assertEquals(0, traversals.get());
        TextTable table = builder.build();
        users.clear();
        assertEquals(List.of(List.of("Alice", "true", "20 years"), List.of("Bob", "false", "17 years")),
            table.rows());
        assertEquals(Alignment.RIGHT, table.columns().getLast().alignment());
        String first = table.toPlainText();
        assertTrue(table.toMarkdown().contains("20 years"));
        assertTrue(table.toHtml().contains("17 years"));
        assertEquals(first, table.toPlainText());
        assertEquals(List.of("Alice", "20", "Bob", "17"), calls);
        assertEquals(1, traversals.get());
    }

    @Test
    void allowsReusableContravariantColumnsAndIndependentConfigurations() {
        TableColumn<User> original = TableColumn.of("Name", User::name);
        TableColumn<User> configured = original.align(Alignment.CENTER).minWidth(2).maxWidth(4)
            .overflow(Overflow.WRAP).format(String::toUpperCase).useForNull("-");
        TableColumn<Object> any = TableColumn.of("Constant", ignored -> 42);
        var table = TextTable.from(List.of(new User("Bob", 17), new User(null, 22)))
            .columns(original, configured, any)
            .build();
        assertEquals(List.of("Bob", "BOB", "42"), table.rows().getFirst());
        assertEquals(List.of("null", "-", "42"), table.rows().getLast());
        assertEquals(new TextTable.Column("Name", Alignment.CENTER, 2, 4, Overflow.WRAP), table.columns().get(1));
        assertEquals(Alignment.LEFT, table.columns().getFirst().alignment());
        assertEquals(Integer.MAX_VALUE, table.columns().getFirst().maxWidth());
    }

    @Test
    void infersNumericAlignmentAcrossAllRowsIgnoringNulls() {
        var table = TextTable.builder().headers("Numbers", "Mixed", "Missing", "Text")
            .column(TableColumn.of("Explicit").align(Alignment.LEFT))
            .row(null, 3, null, "4", 1)
            .row(3.14, "other", null, "15", 2)
            .row(5, 6, null, "20", 3)
            .build();
        assertEquals(List.of(Alignment.RIGHT, Alignment.LEFT, Alignment.LEFT, Alignment.LEFT, Alignment.LEFT),
            table.columns().stream().map(TextTable.Column::alignment).toList());
        var single = TextTable.builder().column(TableColumn.of("N").useForNull("-"))
            .row((Object[]) null).row((Object) null).row("").build();
        assertEquals(List.of(List.of("-"), List.of("-"), List.of("")), single.rows());
    }

    @Test
    void rejectsMalformedRowsAndIncompleteTablesBeforeReadingTheSource() {
        var manual = TextTable.builder();
        assertThrows(IllegalStateException.class, manual::build);
        assertThrows(IllegalStateException.class, () -> manual.row(1));
        assertThrows(NullPointerException.class, () -> manual.headers("A", null));
        manual.headers("A");
        assertThrows(IllegalArgumentException.class, () -> manual.row(1, 2));
        assertThrows(IllegalArgumentException.class, manual::row);
        manual.row(1);
        assertThrows(IllegalStateException.class, () -> manual.headers("B"));
        Iterable<User> unreachable = () -> {
            throw new AssertionError("unexpected traversal");
        };
        assertThrows(IllegalStateException.class, TextTable.from(unreachable)::build);
        var typed = TextTable.from(List.<User>of());
        assertThrows(NullPointerException.class, () -> typed.columns(TableColumn.of("Name", User::name), null));
        assertThrows(IllegalStateException.class, typed::build);
        assertTrue(typed.column("Name", User::name).build().rows().isEmpty());
    }

    @Test
    void rejectsInvalidSettingsAndNullCallbacks() {
        var column = TableColumn.of("Name");
        assertThrows(IllegalArgumentException.class, () -> column.minWidth(0));
        assertThrows(IllegalArgumentException.class, () -> column.maxWidth(0));
        assertThrows(IllegalArgumentException.class, () -> column.minWidth(4).maxWidth(3));
        assertThrows(IllegalArgumentException.class, () -> column.maxWidth(3).minWidth(4));
        assertThrows(IllegalArgumentException.class,
            () -> new TextTable.Column("Name", Alignment.LEFT, 0, 4, Overflow.WRAP));
        assertThrows(IllegalArgumentException.class,
            () -> new TextTable.Column("Name", Alignment.LEFT, 5, 4, Overflow.WRAP));
        assertThrows(NullPointerException.class, () -> column.align(null));
        assertThrows(NullPointerException.class, () -> column.format(null));
        assertThrows(NullPointerException.class, () -> column.overflow(null));
        assertThrows(NullPointerException.class, () -> column.useForNull(null));
        assertThrows(NullPointerException.class, () -> TextTable.from(null));
        assertThrows(NullPointerException.class, () -> TextTable.from(List.of(1)).column("X", null));
        assertThrows(NullPointerException.class, () -> TextTable.builder()
            .column(column.format(ignored -> null)).row(1).build());
        assertThrows(NullPointerException.class, () -> TextTable.builder().headers("A").build().render(null));
    }
}
