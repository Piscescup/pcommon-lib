package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.contract.diff.Difference;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ObjectDiffTest {
    private record Entry(int count, String title, boolean enabled) {
    }

    @Test
    void reportsHeterogeneousChangesAndUnchangedNamesInRegistrationOrder() {
        var differ = ObjectDiffer.<Entry>builder()
            .field("title", Entry::title)
            .field("enabled", Entry::enabled)
            .field("count", Entry::count)
            .field("available", entry -> entry.count() > 0)
            .build();
        var before = new Entry(1, "old", true);
        var result = differ.diff(before, new Entry(2, "new", true));
        Difference<FieldChange<?>> changes = result;
        assertTrue(changes.created().isEmpty());
        assertTrue(changes.deleted().isEmpty());
        assertTrue(changes.hasChanges());
        assertEquals(2L, changes.size());
        assertIterableEquals(List.of("title", "count"), result.modifiedFields());
        assertIterableEquals(List.of("enabled", "available"), result.unchangedFields());
        var title = new FieldChange<>("title", "old", "new");
        var count = new FieldChange<>("count", 1, 2);
        assertIterableEquals(List.of(title, count), changes.modified());
        assertEquals(count, result.find("count").orElseThrow());
        assertTrue(result.find("enabled").isEmpty());
        assertTrue(result.find("missing").isEmpty());
        assertThrows(NullPointerException.class, () -> result.find(null));

        var reverse = result.reverse();
        assertEquals(List.of(title.reverse(), count.reverse()), reverse.modified());
        assertIterableEquals(result.unchangedFields(), reverse.unchangedFields());
        assertEquals(result.modified(), reverse.reverse().modified());
        var same = differ.diff(before, before);
        assertTrue(same.isEmpty());
        assertFalse(same.hasChanges());
        assertIterableEquals(List.of("title", "enabled", "count", "available"), same.unchangedFields());
    }

    @Test
    void comparesRecordedValuesAndUnchangedNamesRegardlessOfRegistrationOrder() {
        var before = new Entry(1, null, true);
        var after = new Entry(2, "new", true);
        var differ = ObjectDiffer.<Entry>builder()
            .field("title", Entry::title)
            .field("count", Entry::count)
            .field("enabled", Entry::enabled)
            .field("available", entry -> entry.count() > 0)
            .build();
        var diff = differ.diff(before, after);
        var reversedOrder = ObjectDiffer.<Entry>builder()
            .field("available", entry -> entry.count() > 0)
            .field("enabled", Entry::enabled)
            .field("count", Entry::count)
            .field("title", Entry::title)
            .build().diff(before, after);
        assertNotEquals(diff.modified(), reversedOrder.modified());
        assertEquals(diff, reversedOrder);
        assertEquals(reversedOrder, diff);
        assertEquals(diff.hashCode(), reversedOrder.hashCode());
        assertEquals("ObjectDiff[modified=2, unchanged=2]", diff.toString());
        assertEquals(diff, diff.reverse().reverse());
        assertNotEquals(diff, differ.diff(new Entry(1, "old", true), after));
        assertNotEquals(diff, differ.diff(before, new Entry(2, "other", true)));
        assertNotEquals(diff, null);
        assertNotEquals(diff, diff.modified());
    }

    @Test
    void distinguishesDifferentSetsOfUnchangedFieldsEvenWhenBothDiffsAreEmpty() {
        var entry = new Entry(1, null, true);
        var byTitle = ObjectDiffer.<Entry>builder().field("title", Entry::title).build();
        var byCount = ObjectDiffer.<Entry>builder().field("count", Entry::count).build();
        var unchanged = byTitle.diff(entry, entry);
        assertNotEquals(unchanged, byCount.diff(entry, entry));
        assertEquals("ObjectDiff[modified=0, unchanged=1]", unchanged.toString());
    }

    @Test
    void changeListsAllowNullQueriesAndRemainUnmodifiableWhenEmpty() {
        var differ = ObjectDiffer.<String>builder().field("length", String::length).build();
        var diff = differ.diff("a", "ab");
        var unchanged = differ.diff("a", "b");
        for (var list : List.of(diff.created(), diff.modified(), diff.deleted(), unchanged.modified())) {
            assertFalse(list.contains(null));
            assertEquals(-1, list.indexOf(null));
            assertEquals(-1, list.lastIndexOf(null));
            assertThrows(UnsupportedOperationException.class, list::clear);
        }
    }

    @Test
    void snapshotsExtractedValuesAndRejectsMutationsThroughFieldNames() {
        var differ = ObjectDiffer.<Map<String, String>>builder()
            .field("name", values -> values.get("name"))
            .field("role", values -> values.get("role"))
            .build();
        var before = new HashMap<>(Map.of("name", "Ann"));
        var after = new HashMap<>(Map.of("name", "Ben"));
        var changes = differ.diff(before, after);
        before.clear();
        after.clear();
        assertEquals(new FieldChange<>("name", "Ann", "Ben"), changes.find("name").orElseThrow());
        assertThrows(UnsupportedOperationException.class, changes.modifiedFields()::clear);
        assertThrows(UnsupportedOperationException.class, changes.unchangedFields()::clear);
    }

    @Test
    void validatesFieldNamesAndReversesWithoutLosingTheValueType() {
        assertThrows(NullPointerException.class, () -> new FieldChange<>(null, 1, 2));
        assertThrows(IllegalArgumentException.class, () -> new FieldChange<>(" ", 1, 2));
        FieldChange<Integer> reversed = new FieldChange<>("count", 1, null).reverse();
        assertNull(reversed.before());
        assertEquals(1, reversed.after());
    }
}
