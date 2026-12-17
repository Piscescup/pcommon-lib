package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.diff.change.Change;
import io.github.piscescup.pcommon.diff.change.Creation;
import io.github.piscescup.pcommon.diff.change.Deletion;
import io.github.piscescup.pcommon.diff.change.Modification;
import io.github.piscescup.pcommon.diff.group.Creations;
import io.github.piscescup.pcommon.diff.group.Deletions;
import io.github.piscescup.pcommon.diff.group.Modifications;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class DifferenceOperationsTest {
    @Test
    void summariesNeverFormatUserKeysOrValues() {
        class Sensitive {
            @Override
            public String toString() {
                throw new AssertionError("formatted sensitive data");
            }
        }
        var key = new Sensitive();
        var value = new Sensitive();
        var before = Map.of(key, value, new Sensitive(), value);
        var after = Map.of(key, new Sensitive(), new Sensitive(), value);
        var diff = MapDiff.between(before, after);
        var fields = ObjectDiffer.<Sensitive>builder().field("value", item -> item).build().diff(key, value);
        for (var result : List.of(diff, diff.created(), diff.modified(), diff.deleted(), diff.toPatch(), fields,
            SetDiff.between(before.keySet(), after.keySet()), MapSnapshot.capture(before),
            CollectionSnapshot.capture(List.of(value), item -> key))) {
            assertDoesNotThrow(result::toString);
        }
    }

    private static MapDiff<String, Integer> changes() {
        var before = new LinkedHashMap<String, Integer>();
        before.put("a", 1);
        before.put("gone", 2);
        before.put("b", null);
        before.put("removed", null);
        var after = new LinkedHashMap<String, Integer>();
        after.put("b", 3);
        after.put(null, null);
        after.put("a", 4);
        after.put("new", 5);
        return MapDiff.between(before, after);
    }

    @Test
    void reversesChangesAndGroupsWithTheirSpecificTypes() {
        var diff = changes();
        Deletions<String, Integer> removals = diff.created().reverse();
        Creations<String, Integer> additions = diff.deleted().reverse();
        Modifications<String, Integer> edits = diff.modified().reverse();

        assertIterableEquals(List.of(new Deletion<>(null, null), new Deletion<>("new", 5)), removals);
        assertIterableEquals(List.of(new Creation<>("gone", 2), new Creation<>("removed", null)), additions);
        assertIterableEquals(List.of(new Modification<>("b", 3, null), new Modification<>("a", 4, 1)), edits);
        assertIterableEquals(List.of(3, 4), edits.beforeItems());
        assertIterableEquals(Arrays.asList(null, 1), edits.afterItems());
        assertEquals(diff.created().asMap(), removals.asMap());
        assertEquals(diff.deleted().asMap(), additions.asMap());
        assertEquals(diff.modified().beforeMap(), edits.afterMap());
        assertEquals(diff.modified().afterMap(), edits.beforeMap());
        assertThrows(UnsupportedOperationException.class, edits.beforeMap()::clear);
        assertThrows(UnsupportedOperationException.class, removals.items()::clear);
        for (Change<String, Integer> change : List.<Change<String, Integer>>of(
            new Creation<>(null, 1), new Modification<>("a", null, 4), new Deletion<>("b", null)
        )) {
            assertEquals(change, change.reverse().reverse());
        }
    }

    @Test
    void reversingTwiceRestoresGroupOrderIncludingNulls() {
        DetailedDifference<String, Integer> diff = changes();
        var reversed = diff.reverse();
        assertIterableEquals(diff.deleted().identifiers(), reversed.identifiers().created());
        assertIterableEquals(diff.created().identifiers(), reversed.identifiers().deleted());
        assertIterableEquals(List.of("b", "a"), reversed.identifiers().modified());
        var roundTrip = reversed.reverse();
        assertIterableEquals(diff.created(), roundTrip.created());
        assertIterableEquals(diff.modified(), roundTrip.modified());
        assertIterableEquals(diff.deleted(), roundTrip.deleted());
        assertEquals(diff.size(), roundTrip.size());
    }

    @Test
    void filtersWithoutRecomputingOrLosingEqualButReportedChanges() {
        var calls = new AtomicInteger();
        var values = Map.of(1, "same");
        var diff = MapDiff.between(values, values, (a, b) -> {
            calls.incrementAndGet();
            return false;
        });
        var selected = diff.filter(change -> change instanceof Modification<?, ?>).reverse();
        assertEquals(1L, selected.size());
        assertTrue(selected.modified().containsIdentifier(1));
        assertEquals(1, calls.get());
    }

    @Test
    void visitsEachIdentifierOnceAndKeepsOriginalOrderAndTypes() {
        var diff = changes();
        var calls = new ArrayList<String>();
        MapDiff<String, Integer> subset = diff.filterIdentifiers(id -> {
            calls.add(id);
            return id == null || id.length() == 1;
        });
        assertEquals(Arrays.asList(null, "new", "b", "a", "gone", "removed"), calls);
        assertTrue(subset.created().containsIdentifier(null));
        assertIterableEquals(List.of("b", "a"), subset.modified().identifiers());
        assertTrue(subset.deleted().isEmpty());
        assertEquals(3L, subset.size());
        assertEquals(6L, diff.size());

        assertIterableEquals(List.of(5), diff.created().filter(c -> c.item() != null).items());
        assertIterableEquals(List.of(2), diff.deleted().filter(d -> d.item() != null).items());
        assertIterableEquals(List.of(3), diff.modified().filter(m -> m.before() == null).afterItems());
        assertEquals(Map.of("new", 5), diff.created().filterIdentifiers(Objects::nonNull).asMap());
        assertEquals(Map.of("gone", 2), diff.deleted().filterIdentifiers("gone"::equals).asMap());
        assertEquals(Map.of("a", 1), diff.modified().filterIdentifiers("a"::equals).beforeMap());
        assertThrows(UnsupportedOperationException.class, subset.modified().afterItems()::clear);
    }

    @Test
    void rejectsNullPredicatesEvenOnEmptyInputsAndPropagatesFailures() {
        var empty = MapDiff.between(Map.of(), Map.of());
        assertTrue(empty.filter(_ -> fail()).reverse().isEmpty());
        assertThrows(NullPointerException.class, () -> empty.filter(null));
        assertThrows(NullPointerException.class, () -> empty.filterIdentifiers(null));
        assertThrows(NullPointerException.class, () -> empty.deleted().filter(null));
        assertThrows(NullPointerException.class, () -> empty.modified().filterIdentifiers(null));
        var failure = new IllegalStateException();
        assertSame(failure, assertThrows(IllegalStateException.class,
            () -> changes().filterIdentifiers(id -> {
                throw failure;
            })));
    }

    @Test
    void filtersAndReversesSetMembershipChanges() {
        var changes = SetDiff.between(Set.of(1, 2, 5), Set.of(3, 4, 5));
        var selected = changes.filter(n -> n % 2 == 0).reverse();
        assertEquals(Set.of(2), selected.created());
        assertEquals(Set.of(4), selected.deleted());
        assertTrue(selected.modified().isEmpty());
        assertThrows(UnsupportedOperationException.class, selected.deleted()::clear);
        assertThrows(NullPointerException.class, () -> changes.filter(null));
        assertTrue(changes.filter(_ -> false).isEmpty());
    }
}
