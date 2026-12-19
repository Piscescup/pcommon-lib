package io.github.piscescup.pcommon.config.source;

import io.github.piscescup.pcommon.config.Config;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class OptionalAndPrefixSourceTest {
    @Test
    void onlyMissingFilesAndResourcesAreOptional(@TempDir Path root) throws Exception {
        Path path = root.resolve("app.properties");
        var builder = Config.builder().optionalProperties(path).optionalClasspath("absent-pcommon-resource.properties");
        assertTrue(builder.build().keys().isEmpty());
        try (var loader = new URLClassLoader(new URL[]{root.toUri().toURL()}, null)) {
            var resources = Config.builder().optionalClasspath(loader, "/app.properties");
            assertTrue(resources.build().keys().isEmpty());
            Files.writeString(path, "source=file");
            assertEquals("file", builder.build().effective("source").value());
            assertEquals("file", resources.build().effective("source").value());
            Files.write(path, new byte[]{(byte) 0xff});
            assertThrows(IOException.class, builder::build);
            assertThrows(IOException.class, resources::build);
            assertThrows(IOException.class, () -> Config.builder().optionalProperties(root).build());
            Files.createDirectory(root.resolve("sub"));
            assertThrows(IOException.class, () -> Config.builder().optionalClasspath(loader, "sub").build());
        }
    }

    @Test
    @ResourceLock(Resources.SYSTEM_PROPERTIES)
    void systemPrefixStripsOnlyTheSelectedPrefixAndReloads() {
        String prefix = "pcommon.testing.scoped.";
        String key = prefix + "value";
        String original = System.getProperty(key);
        try {
            System.clearProperty(key);
            var source = SystemPropertiesConfigSource.fromPrefix(prefix);
            assertFalse(source.load().containsKey("value"));
            System.setProperty(key, "ok");
            var entry = source.load().get("value");
            assertEquals("ok", entry.value());
            assertEquals(key, entry.origin().originalKey());
            assertFalse(source.load().containsKey("java.version"));
        } finally {
            if (original == null) System.clearProperty(key);
            else System.setProperty(key, original);
        }
    }

    @Test
    void environmentMappingSeesTheSuffixAndRejectsDuplicateTargets() {
        var names = System.getenv().keySet();
        assumeTrue(names.size() >= 2);
        String name = names.stream().filter(n -> n.length() > 1).findFirst().orElseThrow();
        var source = EnvironmentConfigSource.fromPrefix(name, s -> "key." + s.toLowerCase(Locale.ROOT));
        assertEquals(name, source.load().get("key.").origin().originalKey());
        assertThrows(IllegalArgumentException.class, () -> EnvironmentConfigSource.fromPrefix("", _ -> "same"));
        assertThrows(NullPointerException.class, () -> EnvironmentConfigSource.fromPrefix(name, _ -> null));
        assertEquals(Map.of(), EnvironmentConfigSource.fromPrefix("NO_MATCH_#pcommon#", s -> s).load());
    }
}
