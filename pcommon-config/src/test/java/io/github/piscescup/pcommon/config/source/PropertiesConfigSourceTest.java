package io.github.piscescup.pcommon.config.source;

import io.github.piscescup.pcommon.config.ConfigOrigin;
import io.github.piscescup.pcommon.config.ConfigProperty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.MalformedInputException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class PropertiesConfigSourceTest {
    @Test
    void opensOnLoadAndLeavesEarlierFileSnapshotsUnchanged(@TempDir Path directory) throws IOException {
        Path path = directory.resolve("测试.properties");
        var source = PropertiesConfigSource.fromPath(path);
        assertThrows(NoSuchFileException.class, source::load);

        Files.writeString(path, "\uFEFFserver.port=8080\napp.name=配置\nempty=\nserver.port=8081\n");
        var first = source.load();
        Files.writeString(path, "server.port=9090\n");
        var second = source.load();

        assertEquals("Properties", source.name());
        assertEquals("PropertiesConfigSource[name=Properties]", source.toString());
        assertEquals(List.of("server.port", "app.name", "empty"), List.copyOf(first.keySet()));
        assertEquals("8081", first.get("server.port").value());
        assertEquals("配置", first.get("app.name").value());
        assertEquals("", first.get("empty").value());
        assertEquals(ConfigOrigin.source(source.name(), "server.port", Map.of("path", path.toString())),
            first.get("server.port").origin());
        assertEquals(1, second.size());
        assertEquals("9090", second.get("server.port").value());
        assertThrows(UnsupportedOperationException.class, first::clear);
        assertThrows(UnsupportedOperationException.class,
            () -> first.entrySet().iterator().next().setValue(second.get("server.port")));
    }

    @Test
    void usesPropertiesEscapingContinuationsAndDecodedKeys(@TempDir Path directory) throws IOException {
        Path path = directory.resolve("app.properties");
        Files.writeString(path, "# comment\r\n! ignored\r\n"
            + "a\\:b: \\ leading\\tand trailing  \r\n"
            + "server.port=8080\r\n"
            + "a\\ key = \\u4F60\\u597D\\\r\n  !\r\n"
            + "server\\u002eport=9090\r\n"
            + "bare\n");
        var entries = PropertiesConfigSource.fromPath(path).load();
        assertEquals(List.of("a:b", "server.port", "a key", "bare"), List.copyOf(entries.keySet()));
        assertEquals(" leading\tand trailing  ", entries.get("a:b").value());
        assertEquals("你好!", entries.get("a key").value());
        assertEquals("a key", entries.get("a key").origin().originalKey());
        assertEquals("9090", entries.get("server.port").value());
        assertEquals("", entries.get("bare").value());
    }

    @Test
    void acceptsEmptyFilesAndStripsExactlyOneLeadingBom(@TempDir Path directory) throws IOException {
        Path path = directory.resolve("empty.properties");
        var source = PropertiesConfigSource.fromPath(path);
        Files.createFile(path);
        assertTrue(source.load().isEmpty());
        Files.writeString(path, "\uFEFF");
        assertTrue(source.load().isEmpty());
        Files.writeString(path, "\uFEFF\uFEFFkey=a\uFEFFb");
        assertEquals("a\uFEFFb", source.load().get("\uFEFFkey").value());
    }

    @Test
    void readsFromAJarAndKeepsBundledAndExternalAssignmentsSeparate(@TempDir Path directory) throws IOException {
        Path jar = directory.resolve("bundled config.jar");
        String resource = "conf/配置.properties";
        try (var out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry(resource));
            out.write("\uFEFFserver.port=8080\n".getBytes(UTF_8));
            out.closeEntry();
        }
        Path external = directory.resolve("app.properties");
        Files.writeString(external, "server.port=8081\nserver.port=9090\n");
        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        try (var loader = new URLClassLoader(new URL[]{jar.toUri().toURL()}, null)) {
            thread.setContextClassLoader(loader);
            var bundled = PropertiesConfigSource.fromClasspath("/" + resource);
            thread.setContextClassLoader(previous);

            var port = bundled.load().get("server.port");
            assertEquals("Classpath Properties", bundled.name());
            assertEquals(ConfigOrigin.source(bundled.name(), "server.port", Map.of("resource", "/" + resource)),
                port.origin());
            var explicit = PropertiesConfigSource.fromClasspath(loader, resource);
            assertEquals("8080", explicit.load().get("server.port").value());
            var file = PropertiesConfigSource.fromPath(external);
            var property = new ConfigProperty("server.port", List.of(port, file.load().get("server.port")));
            assertEquals("9090", property.value());
            assertEquals(List.of(port), property.overridden());
            assertEquals("8080", property.overridden().getFirst().value());
        } finally {
            thread.setContextClassLoader(previous);
        }
        Files.delete(jar);
    }

    @Test
    void closesEveryStreamOnSuccessAndOnMalformedInput() throws IOException {
        class Resource extends ByteArrayInputStream {
            boolean closed;

            Resource(byte[] content) {
                super(content);
            }

            @Override
            public void close() {
                closed = true;
            }
        }
        var loader = new ClassLoader() {
            byte[] content = "key=valid".getBytes(UTF_8);
            Resource last;

            @Override
            public Resource getResourceAsStream(String name) {
                return last = new Resource(content);
            }
        };
        var source = PropertiesConfigSource.fromClasspath(loader, "test.properties");
        assertNull(loader.last);
        var original = source.load();
        assertTrue(loader.last.closed);
        loader.content = new byte[]{(byte) 0xC3, 0x28};
        var decoding = assertThrows(IOException.class, source::load);
        assertInstanceOf(MalformedInputException.class, decoding.getCause());
        assertTrue(loader.last.closed);
        loader.content = "key=secret\\u00XX".getBytes(UTF_8);
        var escape = assertThrows(IOException.class, source::load);
        assertInstanceOf(IllegalArgumentException.class, escape.getCause());
        assertTrue(escape.getMessage().contains("test.properties"));
        assertFalse(escape.getMessage().contains("secret"));
        assertTrue(loader.last.closed);
        loader.content = "key=updated".getBytes(UTF_8);
        assertEquals("updated", source.load().get("key").value());
        assertEquals("valid", original.get("key").value());
        assertTrue(loader.last.closed);
    }

    @Test
    void reportsMissingResourceWithNullContextLoader() {
        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        try {
            thread.setContextClassLoader(null);
            var missing = PropertiesConfigSource.fromClasspath("pcommon-missing/config.properties");
            var failure = assertThrows(FileNotFoundException.class, missing::load);
            assertTrue(failure.getMessage().contains("pcommon-missing/config.properties"));
        } finally {
            thread.setContextClassLoader(previous);
        }
    }

    @Test
    void rejectsInvalidLocationsBeforeLoading() {
        assertThrows(NullPointerException.class, () -> PropertiesConfigSource.fromPath(null));
        assertThrows(NullPointerException.class, () -> PropertiesConfigSource.fromClasspath(null));
        assertThrows(NullPointerException.class, () -> PropertiesConfigSource.fromClasspath(null, "app.properties"));
        assertThrows(IllegalArgumentException.class, () -> PropertiesConfigSource.fromClasspath(""));
        assertThrows(IllegalArgumentException.class, () -> PropertiesConfigSource.fromClasspath("/"));
    }
}
