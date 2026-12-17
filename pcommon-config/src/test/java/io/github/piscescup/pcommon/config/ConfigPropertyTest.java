package io.github.piscescup.pcommon.config;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigPropertyTest {
    private static final ConfigEntry FILE = new ConfigEntry("8080",
        ConfigOrigin.source("Properties", "server.port"));
    private static final ConfigEntry ENV = new ConfigEntry("9090",
        ConfigOrigin.source("Environment", "SERVER_PORT"));

    @Test
    void singleEntryNeedsNoEarlierSource() {
        var property = new ConfigProperty("server.port", List.of(ENV));

        assertTrue(ConfigProperty.class.isRecord());
        assertEquals("server.port", property.key());
        assertEquals(ENV, property.effective());
        assertEquals("9090", property.value());
        assertEquals(ENV.origin(), property.origin());
        assertFalse(property.hasOverrides());
        assertEquals(0, property.overrideCount());
        assertTrue(property.overridden().isEmpty());
    }

    @Test
    void snapshotsHistoryAndCountsOverridesEvenWhenValuesMatch() {
        var last = new ConfigEntry(ENV.value(), ConfigOrigin.source("System", "server.port"));
        var entries = new ArrayList<>(List.of(FILE, ENV, last));
        var property = new ConfigProperty("server.port", entries);
        entries.clear();

        assertEquals(List.of(FILE, ENV, last), property.entries());
        assertEquals(List.of(FILE, ENV), property.overridden());
        assertEquals(last, property.effective());
        assertEquals(last.origin(), property.origin());
        assertEquals("9090", property.value());
        assertTrue(property.hasOverrides());
        assertEquals(2, property.overrideCount());
        assertThrows(UnsupportedOperationException.class, () -> property.entries().clear());
        assertThrows(UnsupportedOperationException.class, () -> property.overridden().clear());
    }

    @Test
    void reversingTheListChangesWhichEntryIsEffective() {
        var entries = List.of(FILE, ENV);
        var environmentLast = new ConfigProperty("server.port", entries);
        var fileLast = new ConfigProperty("server.port", entries.reversed());

        assertEquals(ENV, environmentLast.effective());
        assertEquals(List.of(FILE), environmentLast.overridden());
        assertEquals(FILE, fileLast.effective());
        assertEquals(List.of(ENV), fileLast.overridden());
        assertNotEquals(environmentLast, fileLast);
    }

    @Test
    void keepsRepeatedSourcesAndIdenticalAssignments() {
        var updated = new ConfigEntry("8888", FILE.origin());
        var property = new ConfigProperty("server.port", List.of(FILE, updated, updated));

        assertEquals(List.of(FILE, updated, updated), property.entries());
        assertEquals(List.of(FILE, updated), property.overridden());
        assertEquals(2, property.overrideCount());
        assertEquals("8888", property.value());
    }

    @Test
    void rejectsNullsAndEmptyHistories() {
        assertThrows(NullPointerException.class, () -> new ConfigProperty(null, List.of(FILE)));
        assertThrows(NullPointerException.class, () -> new ConfigProperty("server.port", null));
        assertThrows(NullPointerException.class,
            () -> new ConfigProperty("server.port", Arrays.asList(FILE, null)));
        assertThrows(IllegalArgumentException.class, () -> new ConfigProperty("server.port", List.of()));
    }

    @Test
    void equalityIncludesHistoryButPrintedOutputHidesRawValues() {
        var property = new ConfigProperty("server.port", List.of(FILE, ENV));
        assertEquals(new ConfigProperty("server.port", List.of(FILE, ENV)), property);
        assertNotEquals(new ConfigProperty("server.port", List.of(ENV)), property);
        assertFalse(property.toString().contains(FILE.value()));
        assertFalse(property.toString().contains(ENV.value()));
    }
}
