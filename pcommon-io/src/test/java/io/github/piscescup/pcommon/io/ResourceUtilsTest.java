package io.github.piscescup.pcommon.io;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.size.DataSize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.MalformedInputException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class ResourceUtilsTest {
    @Test
    void opensAPackageRelativeOrAbsoluteResource() throws IOException {
        try (var relative = ResourceUtils.open(ResourceUtilsTest.class, "ResourceUtilsTest.class");
             var absolute = ResourceUtils.open(ResourceUtilsTest.class,
                 "/io/github/piscescup/pcommon/io/ResourceUtilsTest.class")) {
            assertArrayEquals(relative.readAllBytes(), absolute.readAllBytes());
        }
        assertThrows(FileNotFoundException.class, () -> ResourceUtils.open(ResourceUtilsTest.class, "missing"));
        assertThrows(FileNotFoundException.class, () -> ResourceUtils.open("missing/io-test.txt"));
    }

    @Test
    void readsResourcesInsideAnActualJar(@TempDir Path directory) throws IOException {
        Path archive = directory.resolve("data files.jar");
        String name = "data/问候.txt";
        byte[] bytes = "你好".getBytes(UTF_8);
        try (var output = new JarOutputStream(Files.newOutputStream(archive))) {
            output.putNextEntry(new JarEntry(name));
            output.write(bytes);
            output.closeEntry();
        }
        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        try (var loader = new URLClassLoader(new URL[]{archive.toUri().toURL()}, null)) {
            thread.setContextClassLoader(loader);
            var limit = DataSize.ofBytes(bytes.length);
            assertArrayEquals(bytes, ResourceUtils.readBytes(name));
            assertArrayEquals(bytes, ResourceUtils.readBytes("/" + name, limit));
            assertEquals("你好", ResourceUtils.readUtf8(name));
            assertEquals("你好", ResourceUtils.readUtf8("/" + name, limit));
            assertEquals("你好", ResourceUtils.readString(name, UTF_8, limit));
            assertThrows(SizeLimitExceededException.class, () -> ResourceUtils.readBytes(name, DataSize.ZERO));
            try (var input = ResourceUtils.open(loader, name)) {
                assertArrayEquals(bytes, input.readAllBytes());
            }
        } finally {
            thread.setContextClassLoader(previous);
        }
        Files.delete(archive);
    }

    @Test
    void closesOnDecodeAndSizeFailureButLeavesOpenResultsToTheCaller() throws IOException {
        class Resource extends ByteArrayInputStream {
            boolean closed;

            Resource() {
                super(new byte[]{(byte) 0xE9});
            }

            @Override
            public void close() {
                closed = true;
            }
        }
        var loader = new ClassLoader() {
            Resource last;

            @Override
            public Resource getResourceAsStream(String name) {
                return last = new Resource();
            }
        };
        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        try {
            thread.setContextClassLoader(loader);
            assertEquals("é", ResourceUtils.readString("word", ISO_8859_1));
            assertTrue(loader.last.closed);
            assertThrows(MalformedInputException.class, () -> ResourceUtils.readUtf8("word"));
            assertTrue(loader.last.closed);
            assertThrows(SizeLimitExceededException.class,
                () -> ResourceUtils.readUtf8("word", DataSize.ZERO));
            assertTrue(loader.last.closed);
            try (var input = ResourceUtils.open("word")) {
                assertFalse(loader.last.closed);
                assertEquals(0xE9, input.read());
            }
            assertTrue(loader.last.closed);
            thread.setContextClassLoader(null);
            try (var input = ResourceUtils.open("/java/lang/Object.class")) {
                assertNotEquals(-1, input.read());
            }
        } finally {
            thread.setContextClassLoader(previous);
        }
    }
}
