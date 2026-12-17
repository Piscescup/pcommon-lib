package io.github.piscescup.pcommon.config.source;

import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@ResourceLock(Resources.SYSTEM_PROPERTIES)
class SystemPropertiesConfigSourceTest {
    private static final String PORT = "pcommon.test.port";
    private static final String EMPTY = "pcommon.test.empty";
    private static final String OTHER = "pcommon.test.other";

    @Test
    void capturesSelectionButRereadsValuesAndPreservesEarlierSnapshots() {
        var keys = new LinkedHashSet<>(List.of(EMPTY, OTHER, PORT));
        var source = new SystemPropertiesConfigSource(keys);
        keys.clear();

        Properties original = System.getProperties();
        try {
            System.setProperties((Properties) original.clone());
            System.setProperty(PORT, " 8080 ");
            System.setProperty(EMPTY, "");
            System.clearProperty(OTHER);
            var first = source.load();
            System.setProperty(PORT, "9090");
            System.clearProperty(EMPTY);
            var second = source.load();

            assertEquals("System Properties", source.name());
            assertEquals(List.of(EMPTY, PORT), List.copyOf(first.keySet()));
            assertEquals("", first.get(EMPTY).value());
            assertEquals(new ConfigEntry(" 8080 ", ConfigOrigin.source(source.name(), PORT)), first.get(PORT));
            assertEquals(Set.of(PORT), second.keySet());
            assertEquals("9090", second.get(PORT).value());
            assertThrows(UnsupportedOperationException.class, first::clear);
            assertEquals("SystemPropertiesConfigSource[keys=3]", source.toString());
        } finally {
            System.setProperties(original);
        }
    }

    @Test
    void readsAllStringPropertiesIncludingDefaultsAndIgnoresNonStringEntries() {
        var source = new SystemPropertiesConfigSource();
        Properties original = System.getProperties();
        var defaults = new Properties();
        defaults.setProperty(PORT, "8080");
        var properties = new Properties(defaults);
        properties.putAll(original);
        properties.remove(PORT);
        properties.setProperty(EMPTY, "");
        properties.put(OTHER, 123);
        properties.put(42, "non-string key");
        try {
            System.setProperties(properties);
            var snapshot = source.load();
            assertEquals(properties.stringPropertyNames(), snapshot.keySet());
            assertEquals("8080", snapshot.get(PORT).value());
            assertEquals("", snapshot.get(EMPTY).value());
            assertFalse(snapshot.containsKey(OTHER));
            assertTrue(new SystemPropertiesConfigSource(Set.of(OTHER)).load().isEmpty());
            assertThrows(UnsupportedOperationException.class, snapshot::clear);
            assertEquals("SystemPropertiesConfigSource[keys=all]", source.toString());
        } finally {
            System.setProperties(original);
        }
    }

    @Test
    void emptySelectionReadsNothing() {
        assertTrue(new SystemPropertiesConfigSource(Set.of()).load().isEmpty());
    }

    @Test
    void rejectsNullsAndEquivalentPropertyNames() {
        assertThrows(NullPointerException.class, () -> new SystemPropertiesConfigSource(null));
        assertThrows(NullPointerException.class,
            () -> new SystemPropertiesConfigSource(Collections.singleton(null)));
        var keys = Collections.newSetFromMap(new IdentityHashMap<String, Boolean>());
        keys.add(new String(PORT));
        keys.add(new String(PORT));
        assertThrows(IllegalArgumentException.class, () -> new SystemPropertiesConfigSource(keys));
    }
}
