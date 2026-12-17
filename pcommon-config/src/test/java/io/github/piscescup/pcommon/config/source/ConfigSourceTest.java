package io.github.piscescup.pcommon.config.source;

import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;
import io.github.piscescup.pcommon.config.ConfigProperty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ConfigSourceTest {
    private record PortFile(Path path) implements ConfigSource {
        @Override
        public String name() {
            return path.getFileName().toString();
        }

        @Override
        public Map<String, ConfigEntry> load() throws IOException {
            var origin = ConfigOrigin.source(name(), "port", Map.of("path", path.toString()));
            return Map.of("server.port", new ConfigEntry(Files.readString(path), origin));
        }
    }

    @Test
    void reusesLoadedEntriesWithoutChangingTheirOrigins(@TempDir Path directory) throws IOException {
        var path = directory.resolve("port.txt");
        ConfigSource source = new PortFile(path);
        assertThrows(NoSuchFileException.class, source::load);

        Files.writeString(path, " 8080 ");
        var first = source.load();
        Files.writeString(path, "9090");
        var second = source.load();

        var property = new ConfigProperty("server.port",
            List.of(first.get("server.port"), second.get("server.port")));
        assertEquals(" 8080 ", property.overridden().getFirst().value());
        assertEquals("9090", property.value());
        assertEquals(source.name(), property.origin().sourceName());
        assertEquals("port", property.origin().originalKey());
        assertEquals(path.toString(), property.origin().attributes().get("path"));
        assertEquals(property.overridden().getFirst().origin(), property.origin());
    }
}
