package io.github.piscescup.pcommon.config;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ConfigEntryTest {
    @Test
    void keepsOnlyTheRawValueAndSourceOrigin() {
        assertTrue(ConfigEntry.class.isRecord());
        var components = ConfigEntry.class.getRecordComponents();
        assertEquals(2, components.length);
        assertEquals(String.class, components[0].getType());
        assertEquals(ConfigOrigin.Source.class, components[1].getType());

        var origin = ConfigOrigin.source("Environment", "SERVER_PORT");
        for (String raw : List.of("", "  \t", " 9090 ")) {
            var entry = new ConfigEntry(raw, origin);
            assertEquals(raw, entry.value());
            assertEquals(origin, entry.origin());
        }
    }

    @Test
    void rejectsNullComponents() {
        var origin = ConfigOrigin.source("Map", "key");
        assertThrows(NullPointerException.class, () -> new ConfigEntry(null, origin));
        assertThrows(NullPointerException.class, () -> new ConfigEntry("value", null));
    }

    @Test
    void hidesTheValueAndSourceMetadataInDiagnosticOutput() {
        var origin = ConfigOrigin.source("Environment", "DB_PASSWORD", Map.of("path", "private-path"));
        String text = new ConfigEntry("secret-value", origin).toString();

        assertEquals("ConfigEntry[value=<redacted>]", text);
    }
}
