package io.github.piscescup.pcommon.config;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ConfigOriginTest {
    @Test
    void sourceAndDefinitionStayDistinctEvenWithIdenticalLabels() {
        assertTrue(ConfigOrigin.class.isSealed());
        assertTrue(ConfigOrigin.Source.class.isSealed());
        assertTrue(ConfigOrigin.Definition.class.isRecord());

        var fallback = new ConfigOrigin.Definition("server.port");
        var source = ConfigOrigin.source(fallback.sourceName(), "server.port");

        assertEquals("server.port", fallback.definitionName());
        assertNotEquals(fallback, source);
        assertEquals(new ConfigOrigin.Definition("server.port"), fallback);
    }

    @Test
    void keepsOriginalKeyBeforeMapping() {
        var origin = ConfigOrigin.source("Environment", "SERVER_PORT");
        assertEquals("Environment", origin.sourceName());
        assertEquals("SERVER_PORT", origin.originalKey());
        assertEquals(Map.of(), origin.attributes());
        assertEquals(ConfigOrigin.source("Environment", "SERVER_PORT", Map.of()), origin);
    }

    @Test
    void capturesOrderedMetadataWithoutSharingMutableState() {
        var attributes = new LinkedHashMap<String, String>();
        attributes.put("path", "config/app.properties");
        attributes.put("line", "15");
        var origin = ConfigOrigin.source("Properties", "server.port", attributes);

        attributes.clear();
        assertEquals(List.of("path", "line"), List.copyOf(origin.attributes().keySet()));
        assertEquals("15", origin.attributes().get("line"));
        assertThrows(UnsupportedOperationException.class, () -> origin.attributes().put("line", "99"));
        assertThrows(UnsupportedOperationException.class,
            () -> origin.attributes().entrySet().iterator().next().setValue("other"));
    }

    @Test
    void rejectsNullNamesKeysAndMetadata() {
        assertThrows(NullPointerException.class, () -> new ConfigOrigin.Definition(null));
        assertThrows(NullPointerException.class, () -> ConfigOrigin.source(null, "key"));
        assertThrows(NullPointerException.class, () -> ConfigOrigin.source("name", null));
        assertThrows(NullPointerException.class, () -> ConfigOrigin.source("name", "key", null));

        var attributes = new LinkedHashMap<String, String>();
        attributes.put(null, "15");
        assertThrows(NullPointerException.class, () -> ConfigOrigin.source("name", "key", attributes));
        attributes.clear();
        attributes.put("line", null);
        assertThrows(NullPointerException.class, () -> ConfigOrigin.source("name", "key", attributes));
    }
}
