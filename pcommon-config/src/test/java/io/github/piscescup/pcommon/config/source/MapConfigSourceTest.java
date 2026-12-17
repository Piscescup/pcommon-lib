package io.github.piscescup.pcommon.config.source;

import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;
import org.junit.jupiter.api.Test;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MapConfigSourceTest {
    @Test
    void capturesRawEntriesInEncounterOrderBeforeFirstLoad() {
        var values = new LinkedHashMap<String, String>();
        values.put("server.port", " 8080 ");
        values.put("banner", "");
        values.put("indent", " \t");
        var source = new MapConfigSource("Defaults", values);
        values.clear();
        values.put("server.port", "9090");

        var snapshot = source.load();
        assertEquals("Defaults", source.name());
        assertEquals(List.of("server.port", "banner", "indent"), List.copyOf(snapshot.keySet()));
        assertEquals(new ConfigEntry(" 8080 ", ConfigOrigin.source("Defaults", "server.port")),
            snapshot.get("server.port"));
        assertEquals("", snapshot.get("banner").value());
        assertEquals(" \t", snapshot.get("indent").value());
    }

    @Test
    void returnsTheSameReadOnlySnapshotOnEveryLoad() {
        var source = new MapConfigSource(Map.of("key", "value"));
        var snapshot = source.load();
        assertEquals("Map", source.name());
        assertEquals("Map", snapshot.get("key").origin().sourceName());
        assertSame(snapshot, source.load());
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        assertThrows(UnsupportedOperationException.class,
            () -> snapshot.entrySet().iterator().next().setValue(snapshot.get("key")));
    }

    @Test
    void acceptsEmptyInput() {
        var source = new MapConfigSource(Map.of());
        assertTrue(source.load().isEmpty());
        assertSame(source.load(), source.load());
    }

    @Test
    void rejectsNullsAtConstruction() {
        assertThrows(NullPointerException.class, () -> new MapConfigSource(null, Map.of()));
        assertThrows(NullPointerException.class, () -> new MapConfigSource(null));
        var values = new LinkedHashMap<String, String>();
        values.put(null, "value");
        assertThrows(NullPointerException.class, () -> new MapConfigSource(values));
        values.clear();
        values.put("key", null);
        assertThrows(NullPointerException.class, () -> new MapConfigSource(values));
    }

    @Test
    void rejectsKeysThatCollideUnderStringEquality() {
        var values = new IdentityHashMap<String, String>();
        values.put(new String("port"), "8080");
        values.put(new String("port"), "9090");
        assertThrows(IllegalArgumentException.class, () -> new MapConfigSource(values));
    }

    @Test
    void diagnosticOutputContainsOnlyNameAndSize() {
        var source = new MapConfigSource("Database", Map.of("password", "secret"));
        assertEquals("MapConfigSource[name=Database, size=1]", source.toString());
    }
}
