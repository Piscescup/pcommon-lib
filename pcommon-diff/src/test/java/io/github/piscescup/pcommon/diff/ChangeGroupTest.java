package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.diff.change.Creation;
import io.github.piscescup.pcommon.diff.change.Deletion;
import io.github.piscescup.pcommon.diff.change.Modification;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ChangeGroupTest {
    private static DetailedDifference<Integer, String> changes() {
        var before = new LinkedHashMap<Integer, String>();
        before.put(4, null);
        before.put(1, "old");
        before.put(3, "gone");
        before.put(2, null);
        var after = new LinkedHashMap<Integer, String>();
        after.put(6, "added");
        after.put(2, "new");
        after.put(null, null);
        after.put(1, null);
        after.put(5, "added");
        return MapDiff.between(before, after);
    }

    @Test
    void distinguishesGroupKindsEvenWhenEmptyAndNeverEqualsAListOrSet() {
        var empty = MapDiff.between(Map.of(), Map.of());
        assertEquals(empty.created(), empty.deleted().reverse());
        assertEquals(empty.created().hashCode(), empty.deleted().reverse().hashCode());
        assertNotEquals(empty.created(), empty.modified());
        assertNotEquals(empty.created(), empty.deleted());
        assertNotEquals(empty.modified(), empty.deleted());
        assertNotEquals(empty.created(), List.of());
        assertNotEquals(empty.created(), Set.of());
        assertNotEquals(empty.created(), null);
    }

    @Test
    void comparesCompleteChangesAndSummarizesEachGroupByItsPublicName() {
        var first = MapDiff.between(Map.of(), Map.of("k", 1));
        var second = MapDiff.between(Map.of(), Map.of("k", 2));
        assertNotEquals(first.created(), second.created());
        assertNotEquals(first.reverse().deleted(), second.reverse().deleted());
        var diff = changes();
        assertNotEquals(diff.modified(), diff.modified().reverse());
        assertEquals("Creations[size=3]", diff.created().toString());
        assertEquals("Modifications[size=2]", diff.modified().toString());
        assertEquals("Deletions[size=2]", diff.deleted().toString());
    }

    @Test
    void looksUpTheWholeChangeEvenWhenItsItemOrIdentifierIsNull() {
        var diff = changes();
        var created = diff.created();
        assertEquals(new Creation<>(null, null), created.find(null).orElseThrow());
        assertEquals(new Modification<>(2, null, "new"), diff.modified().find(2).orElseThrow());
        assertEquals(new Modification<>(1, "old", null), diff.modified().find(1).orElseThrow());
        assertEquals(new Deletion<>(4, null), diff.deleted().find(4).orElseThrow());

        assertTrue(created.containsIdentifier(null));
        assertTrue(created.containsIdentifier(6));
        assertFalse(created.containsIdentifier(4));
        assertTrue(created.find(4).isEmpty());
        assertTrue(created.contains(new Creation<>(6, "added")));
        assertFalse(created.contains(new Creation<>(6, "other")));
        assertFalse(created.contains(6));
        assertFalse(created.contains("added"));
    }

    @Test
    void traversesChangesAndTheirItemViewsInTheSameOrder() {
        var diff = changes();
        var created = diff.created();
        assertOrdered(created, List.of(new Creation<>(6, "added"), new Creation<>(null, null),
            new Creation<>(5, "added")));
        assertIterableEquals(Arrays.asList("added", null, "added"), created.items());
        assertItemsByIdentifier(created.asMap(), created.identifiers(), created.items());

        var modified = diff.modified();
        assertOrdered(modified, List.of(new Modification<>(2, null, "new"), new Modification<>(1, "old", null)));
        assertIterableEquals(Arrays.asList(null, "old"), modified.beforeItems());
        assertIterableEquals(Arrays.asList("new", null), modified.afterItems());
        assertItemsByIdentifier(modified.beforeMap(), modified.identifiers(), modified.beforeItems());
        assertItemsByIdentifier(modified.afterMap(), modified.identifiers(), modified.afterItems());

        var deleted = diff.deleted();
        assertOrdered(deleted, List.of(new Deletion<>(4, null), new Deletion<>(3, "gone")));
        assertIterableEquals(Arrays.asList(null, "gone"), deleted.items());
        assertItemsByIdentifier(deleted.asMap(), deleted.identifiers(), deleted.items());
    }

    @Test
    void projectsIdentifiersWithoutDroppingNullOrReorderingChanges() {
        var diff = changes();
        var ids = diff.identifiers();
        assertIterableEquals(Arrays.asList(6, null, 5), ids.created());
        assertIterableEquals(List.of(2, 1), ids.modified());
        assertIterableEquals(List.of(4, 3), ids.deleted());
        assertIterableEquals(ids.created(), diff.created().identifiers());
        assertIterableEquals(ids.modified(), diff.modified().identifiers());
        assertIterableEquals(ids.deleted(), diff.deleted().identifiers());
        assertEquals(diff.size(), ids.size());
        assertTrue(ids.hasChanges());
        assertThrows(UnsupportedOperationException.class, ids.created()::clear);
        assertThrows(UnsupportedOperationException.class, ids.modified()::clear);
        assertThrows(UnsupportedOperationException.class, ids.deleted()::clear);
    }

    @Test
    void rejectsMutationThroughGroupsAndTheirViewsEvenForNoOps() {
        var diff = changes();
        for (var group : List.of(diff.created(), diff.modified(), diff.deleted())) {
            assertThrows(UnsupportedOperationException.class, group.identifiers()::clear);
            assertRejectsMutation(group);
        }
        var empty = MapDiff.between(Map.of(), Map.of());
        assertRejectsMutation(empty.created());
        assertRejectsMutation(empty.modified());
        assertRejectsMutation(empty.deleted());
        assertThrows(UnsupportedOperationException.class, diff.created().items()::clear);
        assertThrows(UnsupportedOperationException.class, diff.modified().beforeItems()::clear);
        assertThrows(UnsupportedOperationException.class, diff.modified().afterItems()::clear);
        assertThrows(UnsupportedOperationException.class, diff.deleted().items()::clear);
    }

    private static void assertOrdered(Collection<?> group, List<?> expected) {
        assertIterableEquals(expected, group);
        assertTrue(group.spliterator().hasCharacteristics(Spliterator.ORDERED));
        assertIterableEquals(expected, group.parallelStream().toList());
    }

    private static void assertItemsByIdentifier(Map<?, ?> map, Collection<?> identifiers, Collection<?> items) {
        assertIterableEquals(identifiers, map.keySet());
        assertIterableEquals(items, map.values());
        assertThrows(UnsupportedOperationException.class, map::clear);
        assertThrows(UnsupportedOperationException.class, () -> map.entrySet().iterator().next().setValue(null));
    }

    private static <C> void assertRejectsMutation(Collection<C> group) {
        if (!group.isEmpty()) {
            var iterator = group.iterator();
            C first = iterator.next();
            assertThrows(UnsupportedOperationException.class, iterator::remove);
            assertThrows(UnsupportedOperationException.class, () -> group.add(first));
        }
        assertThrows(UnsupportedOperationException.class, group::clear);
        assertThrows(UnsupportedOperationException.class, () -> group.addAll(List.of()));
        assertThrows(UnsupportedOperationException.class, () -> group.remove("missing"));
        assertThrows(UnsupportedOperationException.class, () -> group.removeAll(List.of()));
        assertThrows(UnsupportedOperationException.class, () -> group.retainAll(group));
        assertThrows(UnsupportedOperationException.class, () -> group.removeIf(_ -> false));
    }
}
