package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.contract.diff.Difference;
import io.github.piscescup.pcommon.diff.change.Change;
import io.github.piscescup.pcommon.diff.change.Creation;
import io.github.piscescup.pcommon.diff.change.Deletion;
import io.github.piscescup.pcommon.diff.change.Modification;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class MapDiffTest {
    @Test
    void comparesAllGroupsByIdentifierRegardlessOfEncounterOrder() {
        var before = new LinkedHashMap<String, Integer>();
        before.put("drop", 1);
        before.put("remove", null);
        before.put("edit", 2);
        before.put(null, null);
        var after = new LinkedHashMap<String, Integer>();
        after.put("new", 3);
        after.put("add", null);
        after.put("edit", null);
        after.put(null, 4);

        var first = MapDiff.between(before, after);
        var second = MapDiff.between(before.reversed(), after.reversed());
        assertEquals(first.created(), second.created());
        assertEquals(first.modified(), second.modified());
        assertEquals(first.deleted(), second.deleted());
        assertEquals(first, second);
        assertEquals(second, first);
        assertEquals(first.hashCode(), second.hashCode());
        assertEquals(first, first.reverse().reverse());
        assertNotEquals(first.toPatch(), second.toPatch());
        assertEquals("MapDiff[created=2, modified=2, deleted=2]", first.toString());
    }

    @Test
    void equalityUsesRecordedValuesIndependentlyOfTheComparisonPredicate() {
        var calls = new ArrayList<String>();
        var diff = MapDiff.between(Map.of("name", "Ann", "mode", "dev"), Map.of("name", "Bob", "mode", "DEV"),
            (old, current) -> {
                calls.add(old);
                return old.equalsIgnoreCase(current);
            });
        var same = MapDiff.between(Map.of("name", "Ann"), Map.of("name", "Bob"));
        assertEquals(same, diff);
        assertEquals(same.hashCode(), diff.hashCode());
        assertNotEquals(diff, MapDiff.between(Map.of("name", "ANN"), Map.of("name", "Bob")));
        assertNotEquals(diff, MapDiff.between(Map.of("name", "Ann"), Map.of("name", "BOB")));
        assertNotEquals(diff, MapDiff.between(Map.of("name", "Ann"), Map.of("name", "Bob", "extra", "new")));
        assertNotEquals(diff, MapDiff.between(Map.of("name", "Ann", "extra", "old"), Map.of("name", "Bob")));
        assertNotEquals(diff, diff.identifiers());
        assertEquals(2, calls.size());
        assertEquals("MapDiff[created=0, modified=1, deleted=0]", diff.toString());
    }

    @Test
    void reportsOnlyChangesAndKeepsThemAfterTheSourcesAreCleared() {
        var before = new LinkedHashMap<>(Map.of("port", 8080, "timeout", 30, "workers", 4));
        var after = new LinkedHashMap<>(Map.of("port", 9090, "retries", 3, "workers", 4));
        DetailedDifference<String, Integer> result = MapDiff.between(before, after);
        Difference<Change<String, Integer>> summary = result;
        before.clear();
        after.clear();

        assertIterableEquals(List.of(new Creation<>("retries", 3)), summary.created());
        assertIterableEquals(List.of(new Modification<>("port", 8080, 9090)), summary.modified());
        assertIterableEquals(List.of(new Deletion<>("timeout", 30)), summary.deleted());
        assertEquals(3L, summary.size());
        assertTrue(summary.hasChanges());
        assertFalse(result.modified().containsIdentifier("workers"));
        assertEquals(9090, result.modified().afterMap().get("port"));
    }

    @Test
    void invokesThePredicateOncePerMatchInNewOrderIncludingNulls() {
        var before = new LinkedHashMap<String, String>();
        before.put(null, null);
        before.put("name", "Alice");
        before.put("status", "old");
        before.put("removed", "unused");
        var after = new LinkedHashMap<String, String>();
        after.put("status", "new");
        after.put("name", "ALICE");
        after.put("added", "extra");
        after.put(null, null);

        var calls = new ArrayList<String>();
        var diff = MapDiff.between(before, after, (a, b) -> {
            calls.add(a + "/" + b);
            return a == null ? b == null : a.equalsIgnoreCase(b);
        });
        assertEquals(List.of("old/new", "Alice/ALICE", "null/null"), calls);
        assertIterableEquals(List.of("status"), diff.modified().identifiers());
        assertEquals(3L, diff.size());
        assertTrue(MapDiff.between(before, before).isEmpty());
    }

    @Test
    void normalizesKeyEqualityInBothDirectionsAndRejectsCollisions() {
        var insensitive = new TreeMap<String, Integer>(String.CASE_INSENSITIVE_ORDER);
        insensitive.put("A", 1);
        var normal = Map.of("a", 1);
        var forward = MapDiff.between(insensitive, normal);
        assertEquals(normal, forward.created().asMap());
        assertEquals(Map.of("A", 1), forward.deleted().asMap());
        var reverse = MapDiff.between(normal, insensitive);
        assertEquals(forward.created().asMap(), reverse.deleted().asMap());
        assertEquals(forward.deleted().asMap(), reverse.created().asMap());

        var identities = new IdentityHashMap<String, Integer>();
        identities.put(new String("same"), null);
        identities.put(new String("same"), 1);
        assertThrows(IllegalArgumentException.class, () -> MapDiff.between(identities, normal));
        assertThrows(IllegalArgumentException.class, () -> MapDiff.between(normal, identities));
    }

    @Test
    void validatesArgumentsAndPropagatesComparisonFailures() {
        assertThrows(NullPointerException.class, () -> MapDiff.between(null, Map.of()));
        assertThrows(NullPointerException.class, () -> MapDiff.between(Map.of(), null));
        assertThrows(NullPointerException.class, () -> MapDiff.between(Map.of(), Map.of(), null));
        var failure = new IllegalStateException();
        var items = Map.of("a", 1);
        assertSame(failure, assertThrows(IllegalStateException.class,
            () -> MapDiff.between(items, items, (a, b) -> {
                throw failure;
            })));
    }
}
