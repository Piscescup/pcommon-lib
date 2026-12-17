package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.contract.diff.Diffable;
import io.github.piscescup.pcommon.diff.change.Modification;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class MapSnapshotTest {
    @Test
    void comparesMappingsIndependentlyOfOrderAndDistinguishesAbsentKeysFromNullValues() {
        var source = new LinkedHashMap<String, Integer>();
        source.put(null, 1);
        source.put("key", null);
        var snapshot = MapSnapshot.capture(source);
        var reordered = MapSnapshot.capture(source.reversed());
        assertEquals(snapshot, reordered);
        assertEquals(snapshot.hashCode(), reordered.hashCode());
        assertEquals("MapSnapshot[size=2]", snapshot.toString());
        assertNotEquals(snapshot, null);
        assertNotEquals(snapshot, snapshot.entries());

        source.put(null, 2);
        assertNotEquals(snapshot, MapSnapshot.capture(source));
        source.put(null, 1);
        source.remove("key");
        source.put("other", null);
        assertNotEquals(snapshot, MapSnapshot.capture(source));
    }

    @Test
    void recomputesHashesFromTheCurrentStateOfSharedValues() {
        var shared = new ArrayList<>(List.of(1));
        var snapshot = MapSnapshot.capture(Map.of("key", shared));
        assertEquals(snapshot.entries().hashCode(), snapshot.hashCode());
        shared.add(2);
        var fresh = MapSnapshot.capture(Map.of("key", List.of(1, 2)));
        assertEquals(fresh, snapshot);
        assertEquals(fresh.hashCode(), snapshot.hashCode());
    }

    @Test
    void retainsOrderAndNullMappingsAfterTheSourceChanges() {
        var config = new LinkedHashMap<String, String>();
        config.put("port", "8080");
        config.put(null, null);
        config.put("host", null);
        var before = MapSnapshot.capture(config);
        config.remove(null);
        config.put("port", "9090");
        config.put("tls", null);
        var after = MapSnapshot.capture(config);
        config.clear();

        assertIterableEquals(Arrays.asList("port", null, "host"), before.entries().keySet());
        assertThrows(UnsupportedOperationException.class, before.entries()::clear);
        assertThrows(UnsupportedOperationException.class,
            () -> before.entries().entrySet().iterator().next().setValue("new"));
        Diffable<MapSnapshot<String, String>, MapDiff<String, String>> baseline = before;
        var diff = baseline.diff(after);
        assertNull(diff.created().find("tls").orElseThrow().item());
        assertNull(diff.deleted().find(null).orElseThrow().item());
        assertIterableEquals(List.of(new Modification<>("port", "8080", "9090")), diff.modified());
        assertEquals(3L, diff.size());
        assertTrue(before.diff(before).isEmpty());
    }

    @Test
    void sharesValuesByDefaultAndCanCaptureAnIndependentProjection() {
        var text = new StringBuilder("dev");
        var source = new LinkedHashMap<Integer, StringBuilder>();
        source.put(1, text);
        source.put(2, null);
        var shallow = MapSnapshot.capture(source);
        var calls = new ArrayList<StringBuilder>();
        MapSnapshot<Integer, String> copied = MapSnapshot.capture(source, value -> {
            calls.add(value);
            return value == null ? null : value.toString();
        });
        text.append("-local");
        assertSame(text, shallow.entries().get(1));
        assertEquals("dev", copied.entries().get(1));
        assertTrue(copied.entries().containsKey(2));
        assertNull(copied.entries().get(2));
        assertTrue(copied.diff(copied).isEmpty());
        assertEquals(Arrays.asList(text, null), calls);
    }

    @Test
    void appliesCustomEqualityOnlyToSharedKeysInNewOrder() {
        var before = MapSnapshot.capture(Map.of("a", "OLD", "b", "unchanged", "c", "gone"));
        var source = new LinkedHashMap<String, String>();
        source.put("b", "UNCHANGED");
        source.put("d", "added");
        source.put("a", null);
        var after = MapSnapshot.capture(source);
        var calls = new ArrayList<String>();
        var diff = before.diff(after, (old, current) -> {
            calls.add(old + "/" + current);
            return old.equalsIgnoreCase(current);
        });
        assertEquals(List.of("unchanged/UNCHANGED", "OLD/null"), calls);
        assertIterableEquals(List.of("a"), diff.modified().identifiers());
        assertIterableEquals(List.of("b", "a"), before.diff(after).modified().identifiers());
    }

    @Test
    void capturesWithStandardKeyEqualityAndRejectsCollisions() {
        var custom = new TreeMap<String, Integer>(String.CASE_INSENSITIVE_ORDER);
        custom.put("A", 1);
        var snapshot = MapSnapshot.capture(custom);
        assertFalse(snapshot.entries().containsKey("a"));
        assertEquals(2L, snapshot.diff(MapSnapshot.capture(Map.of("a", 1))).size());

        var identities = new IdentityHashMap<String, Integer>();
        identities.put(new String("id"), null);
        identities.put(new String("id"), null);
        assertThrows(IllegalArgumentException.class, () -> MapSnapshot.capture(identities));
        var copied = new ArrayList<Integer>();
        assertThrows(IllegalArgumentException.class, () -> MapSnapshot.capture(identities, value -> {
            copied.add(value);
            return null;
        }));
        assertEquals(1, copied.size());
    }

    @Test
    void validatesMissingArgumentsAndPropagatesCopierFailures() {
        assertThrows(NullPointerException.class, () -> MapSnapshot.capture(null));
        var missing = assertThrows(NullPointerException.class, () -> MapSnapshot.capture(null, null));
        assertEquals("source", missing.getMessage());
        assertThrows(NullPointerException.class, () -> MapSnapshot.capture(Map.of(), null));
        var empty = MapSnapshot.capture(Map.of());
        assertThrows(NullPointerException.class, () -> empty.diff(null));
        assertThrows(NullPointerException.class, () -> empty.diff(empty, null));
        var failure = new IllegalStateException();
        assertSame(failure, assertThrows(IllegalStateException.class,
            () -> MapSnapshot.capture(Map.of("key", 1), _ -> {
                throw failure;
            })));
    }
}
