package io.github.piscescup.pcommon.config;

import io.github.piscescup.pcommon.config.source.ConfigSource;
import io.github.piscescup.pcommon.config.source.MapConfigSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceAccessMode;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ConfigTest {
    private static final String PORT = "server.port";

    @Test
    void buildsInRegistrationOrderKeepingDuplicatesAndFirstKeyPositions() throws IOException {
        var defaults = new LinkedHashMap<String, String>();
        defaults.put(PORT, "8080");
        defaults.put("host", "localhost");
        var repeated = new MapConfigSource("local", Map.of(PORT, "9090"));
        var builder = Config.builder().defaults(defaults).source(repeated).source(repeated);
        defaults.clear();
        var first = builder.build();
        var second = builder.map("last", Map.of("banner", "", PORT, "10000")).build();

        assertEquals(List.of(PORT, "host"), List.copyOf(first.keys()));
        assertThrows(UnsupportedOperationException.class, first.keys()::clear);
        assertEquals(List.of(PORT, "host", "banner"), List.copyOf(second.keys()));
        assertEquals("9090", first.trace(PORT).value());
        assertEquals(2, first.trace(PORT).overrideCount());
        assertSame(repeated.load().get(PORT), first.trace(PORT).effective());
        assertEquals(first.trace(PORT).entries(), second.trace(PORT).overridden());
        assertEquals("10000", second.trace(PORT).value());
        assertEquals("last", second.trace(PORT).origin().sourceName());
        assertEquals("Defaults", second.trace("host").origin().sourceName());
        assertEquals("", second.get(ConfigDefinition.string("banner")));
        assertEquals("Config[size=3]", second.toString());
    }

    @Test
    void defaultsHaveOnlyTheirRegistrationPriority() throws IOException {
        var config = Config.builder()
            .map("user", Map.of(PORT, "8080"))
            .defaults(Map.of(PORT, "9090"))
            .build();
        assertEquals("Defaults", config.trace(PORT).origin().sourceName());
        assertEquals(9090, config.get(ConfigDefinition.integer(PORT).withDefault(10000)));
    }

    @Test
    void usesEachRegistrationOnceAndNeverReloadsForReads() throws IOException {
        var origin = ConfigOrigin.source("Environment", "SERVER_PORT", Map.of("location", "test"));
        var source = new ConfigSource() {
            int loads;

            @Override
            public String name() {
                return "custom";
            }

            @Override
            public Map<String, ConfigEntry> load() {
                return Map.of(PORT, new ConfigEntry(Integer.toString(++loads), origin));
            }
        };
        var builder = Config.builder().source(source).source(source);
        assertEquals(0, source.loads);
        var config = builder.build();
        var definition = ConfigDefinition.integer(PORT);
        assertSame(origin, config.trace(PORT).origin());
        assertEquals(2, config.get(definition));
        assertEquals(2, config.resolve(definition).getOrThrow());
        assertEquals(2, source.loads);
        assertEquals(4, builder.build().get(definition));
        assertEquals(2, config.get(definition));
    }

    @Test
    void preservesEarlierSnapshotsAfterFailedBuildsAndRetriesFromScratch(@TempDir Path directory) throws IOException {
        var file = directory.resolve("application.properties");
        var builder = Config.builder().defaults(Map.of(PORT, "8080")).properties(file);
        assertThrows(NoSuchFileException.class, builder::build);
        Files.writeString(file, "server.port=8081");
        var first = builder.build();
        Files.writeString(file, "server.port=\\uZZZZ");
        assertThrows(IOException.class, builder::build);
        Files.writeString(file, "server.port=9090");
        var second = builder.build();
        assertEquals("8081", first.trace(PORT).value());
        assertEquals("9090", second.trace(PORT).value());
        assertEquals(1, second.trace(PORT).overrideCount());
        assertEquals(file.toString(), second.trace(PORT).origin().attributes().get("path"));
    }

    @Test
    @ResourceLock(value = Resources.SYSTEM_PROPERTIES, mode = ResourceAccessMode.READ)
    void capturesClassLoadersAndReadsSelectedEnvironmentAndJvmKeys(@TempDir Path directory) throws IOException {
        String resource = "pcommon-config-test.properties";
        Files.writeString(directory.resolve(resource), "java.version=from-resource");
        Thread thread = Thread.currentThread();
        var previous = thread.getContextClassLoader();
        Config config;
        try (var loader = new URLClassLoader(new URL[]{directory.toUri().toURL()}, null)) {
            thread.setContextClassLoader(loader);
            var builder = Config.builder().classpath(resource).classpath(loader, resource)
                .environment(Map.of("PATH", "path")).systemProperties(Set.of("java.version"));
            thread.setContextClassLoader(previous);
            config = builder.build();
        } finally {
            thread.setContextClassLoader(previous);
        }
        var version = config.trace("java.version");
        assertEquals(System.getProperty("java.version"), version.value());
        assertEquals(List.of("from-resource", "from-resource"),
            version.overridden().stream().map(ConfigEntry::value).toList());
        assertEquals(resource, version.entries().getFirst().origin().attributes().get("resource"));
        assertEquals(System.getenv("PATH") != null, config.keys().contains("path"));
        assertFalse(config.keys().contains("java.home"));
        assertEquals(System.getProperty("java.home"), Config.builder().systemProperties().build()
            .trace("java.home").value());
    }

    @Test
    void emptySnapshotDoesNotGainKeysFromDefinitionDefaults() throws IOException {
        var config = Config.builder().build();
        assertTrue(config.keys().isEmpty());
        assertEquals(8080, config.get(ConfigDefinition.integer(PORT).withDefault(8080)));
        var missing = assertThrows(NoSuchElementException.class, () -> config.trace(PORT));
        assertTrue(missing.getMessage().contains(PORT));
        assertTrue(config.keys().isEmpty());
    }

    @Test
    void rejectsNullInputsAndInvalidCustomSourceResults() throws IOException {
        var config = Config.builder().build();
        assertThrows(NullPointerException.class, () -> config.trace(null));
        assertThrows(NullPointerException.class, () -> config.resolve(null));
        assertThrows(NullPointerException.class, () -> config.get(null));
        assertThrows(NullPointerException.class, () -> Config.builder().source(null));
        var entry = new ConfigEntry("8080", ConfigOrigin.source("custom", PORT));
        assertThrows(NullPointerException.class, () -> Config.builder().source(new Custom(null)).build());
        assertThrows(NullPointerException.class, () -> Config.builder()
            .source(new Custom(Collections.singletonMap(null, entry))).build());
        assertThrows(NullPointerException.class, () -> Config.builder()
            .source(new Custom(Collections.singletonMap(PORT, null))).build());

        var collisions = new IdentityHashMap<String, ConfigEntry>();
        collisions.put(new String(PORT), entry);
        collisions.put(new String(PORT), entry);
        var duplicate = assertThrows(IllegalArgumentException.class,
            () -> Config.builder().source(new Custom(collisions)).build());
        assertTrue(duplicate.getMessage().contains("custom"));
    }

    private record Custom(Map<String, ConfigEntry> entries) implements ConfigSource {
        @Override
        public String name() {
            return "custom";
        }

        @Override
        public Map<String, ConfigEntry> load() {
            return entries;
        }
    }
}
