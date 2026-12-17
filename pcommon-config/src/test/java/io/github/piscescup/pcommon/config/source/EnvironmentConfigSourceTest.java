package io.github.piscescup.pcommon.config.source;

import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;
import org.junit.jupiter.api.Test;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EnvironmentConfigSourceTest {
    @Test
    void capturesMappingsAndReadsOnlySelectedVariablesUsingPlatformLookup() {
        var mappings = new LinkedHashMap<String, String>();
        mappings.put("PATH", "system.path");
        mappings.put("PCOMMON_MISSING_" + UUID.randomUUID(), "missing");
        mappings.put("JAVA_HOME", "java.home");
        mappings.put("path", "lowercase.path");
        var source = new EnvironmentConfigSource(mappings);

        var expected = new LinkedHashMap<String, ConfigEntry>();
        mappings.forEach((variable, key) -> {
            String value = System.getenv(variable);
            if (value != null) {
                expected.put(key, new ConfigEntry(value, ConfigOrigin.source("Environment", variable)));
            }
        });
        mappings.clear();

        var snapshot = source.load();
        assertEquals("Environment", source.name());
        assertEquals(List.copyOf(expected.keySet()), List.copyOf(snapshot.keySet()));
        assertEquals(expected, snapshot);
        assertFalse(snapshot.containsKey("missing"));
        assertNotSame(snapshot, source.load());
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        assertEquals("EnvironmentConfigSource[mappings=4]", source.toString());
    }

    @Test
    void emptySelectionReadsNothing() {
        assertTrue(new EnvironmentConfigSource(Map.of()).load().isEmpty());
    }

    @Test
    void rejectsConflictingMappingsBeforeLookingUpVariables() {
        assertThrows(IllegalArgumentException.class, () -> new EnvironmentConfigSource(
            Map.of("SERVER_PORT", "server.port", "HTTP_PORT", "server.port")));

        var variables = new IdentityHashMap<String, String>();
        variables.put(new String("PORT"), "server.port");
        variables.put(new String("PORT"), "http.port");
        assertThrows(IllegalArgumentException.class, () -> new EnvironmentConfigSource(variables));
    }

    @Test
    void rejectsNullsWhenCapturingMappings() {
        assertThrows(NullPointerException.class, () -> new EnvironmentConfigSource(null));
        var mappings = new LinkedHashMap<String, String>();
        mappings.put(null, "key");
        assertThrows(NullPointerException.class, () -> new EnvironmentConfigSource(mappings));
        mappings.clear();
        mappings.put("VARIABLE", null);
        assertThrows(NullPointerException.class, () -> new EnvironmentConfigSource(mappings));
    }
}
