package io.github.piscescup.pcommon.io.file;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static java.nio.charset.StandardCharsets.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class AtomicFileWriterTest {
    @TempDir
    Path directory;

    @Test
    void leavesTheOldFileVisibleUntilTheCallbackCompletes() throws IOException {
        Path file = Files.writeString(directory.resolve("app.conf"), "old");
        var calls = new AtomicInteger();
        var writer = AtomicFileWriter.to(file);
        assertEquals(file, writer.write(output -> {
            calls.incrementAndGet();
            output.write("new".getBytes(UTF_8));
            output.flush();
            assertEquals("old", Files.readString(file));
            output.write('!');
        }));
        assertEquals(1, calls.get());
        assertEquals("new!", Files.readString(file));
        assertOnlyEntry(file);
    }

    @Test
    void cleansPartialOutputAndKeepsOriginalFailures() throws IOException {
        Path file = Files.writeString(directory.resolve("app.conf"), "old");
        var writer = AtomicFileWriter.to(file).allowNonAtomicFallback();
        var failure = new IOException("Interrupted write");
        var thrown = assertThrows(IOException.class, () -> writer.write(output -> {
            output.write(0);
            throw failure;
        }));
        assertSame(failure, thrown);
        assertEquals("old", Files.readString(file));
        assertOnlyEntry(file);
        var runtime = new IllegalStateException("callback");
        assertSame(runtime, assertThrows(IllegalStateException.class, () -> writer.write(output -> {
            throw runtime;
        })));
        assertOnlyEntry(file);
    }

    @Test
    void retainsTheOriginalExceptionWhenCleanupAlsoFails() throws IOException {
        var writer = AtomicFileWriter.to(directory.resolve("report"));
        var original = new IOException("Write failed");
        var thrown = assertThrows(IOException.class, () -> writer.write(output -> {
            output.close();
            Path staged;
            try (var entries = Files.list(directory)) {
                staged = entries.findFirst().orElseThrow();
            }
            Files.delete(staged);
            Files.createFile(Files.createDirectory(staged).resolve("block-cleanup"));
            throw original;
        }));
        assertSame(original, thrown);
        assertEquals(1, thrown.getSuppressed().length);
        assertInstanceOf(DirectoryNotEmptyException.class, thrown.getSuppressed()[0]);
        assertFalse(Files.exists(directory.resolve("report")));
    }

    @Test
    void replacesTheLinkInsteadOfOverwritingItsTarget() throws IOException {
        Path original = Files.writeString(directory.resolve("original"), "keep");
        Path link = directory.resolve("settings");
        try {
            Files.createSymbolicLink(link, original);
        } catch (IOException | UnsupportedOperationException unavailable) {
            assumeTrue(false, "Symbolic links unavailable: " + unavailable);
        }
        AtomicFileWriter.to(link).write("new");
        assertFalse(Files.isSymbolicLink(link));
        assertEquals("new", Files.readString(link));
        assertEquals("keep", Files.readString(original));
    }

    @Test
    void reportsEncodingErrorsWithoutCreatingADestination() throws IOException {
        var path = directory.resolve("report");
        var writer = AtomicFileWriter.to(path).charset(US_ASCII);
        assertThrows(CharacterCodingException.class, () -> writer.write("汉字"));
        assertFalse(Files.exists(path));
        try (var contents = Files.list(directory)) {
            assertEquals(0, contents.count());
        }
    }

    @Test
    void createsParentsAndRetainsIndependentCharsetSettings() throws IOException {
        Path file = directory.resolve("a/b/x");
        var utf8 = AtomicFileWriter.to(file);
        var utf16 = utf8.allowNonAtomicFallback().charset(UTF_16LE);
        utf16.write("π");
        assertArrayEquals("π".getBytes(UTF_16LE), Files.readAllBytes(file));
        utf8.write("π");
        assertArrayEquals("π".getBytes(UTF_8), Files.readAllBytes(file));
        utf16.write(new byte[]{7});
        assertArrayEquals(new byte[]{7}, Files.readAllBytes(file));
    }

    @Test
    void refusesADirectoryAndLeavesNoStagedFileWhenMovingFails() throws IOException {
        Path target = directory.resolve("target");
        var writer = AtomicFileWriter.to(target);
        assertThrows(IOException.class, () -> writer.write(output -> {
            output.write(7);
            Files.createDirectory(target);
            Files.writeString(target.resolve("keep"), "old");
        }));
        assertOnlyEntry(target);
        assertThrows(IOException.class, () -> writer.allowNonAtomicFallback().write("other"));
        assertEquals("old", Files.readString(target.resolve("keep")));
    }

    @Test
    void requiresExplicitFallbackWhenAtomicMovesAreUnavailable() throws IOException {
        Path target = Files.writeString(directory.resolve("settings"), "old");
        var writer = AtomicFileWriter.to(target);
        // Moving between providers reliably forces ATOMIC_MOVE to fail.
        try (var zip = FileSystems.newFileSystem(directory.resolve("data.zip"), Map.of("create", "true"))) {
            Path staged = Files.writeString(zip.getPath("/staged"), "new");
            assertThrows(AtomicMoveNotSupportedException.class, () -> writer.moveIntoPlace(staged));
            assertEquals("old", Files.readString(target));
            assertEquals("new", Files.readString(staged));

            var folder = Files.createDirectory(directory.resolve("empty"));
            var fallback = AtomicFileWriter.to(folder).allowNonAtomicFallback();
            assertThrows(AtomicMoveNotSupportedException.class, () -> fallback.moveIntoPlace(staged));
            assertTrue(Files.isDirectory(folder));

            writer.allowNonAtomicFallback().moveIntoPlace(staged);
            assertEquals("new", Files.readString(target));
            assertFalse(Files.exists(staged));
        }
    }

    @Test
    void validatesTheTargetAndArgumentsBeforeStaging() throws IOException {
        assertThrows(IllegalArgumentException.class, () -> AtomicFileWriter.to(Path.of("")));
        assertThrows(IllegalArgumentException.class, () -> AtomicFileWriter.to(Path.of(".")));
        assertThrows(IllegalArgumentException.class, () -> AtomicFileWriter.to(Path.of("..")));
        assertThrows(IllegalArgumentException.class, () -> AtomicFileWriter.to(directory.getRoot()));
        var writer = AtomicFileWriter.to(directory.resolve("report"));
        assertThrows(NullPointerException.class, () -> writer.charset(null));
        assertThrows(NullPointerException.class, () -> writer.write((String) null));
        assertThrows(NullPointerException.class, () -> writer.write((byte[]) null));
        try (var contents = Files.list(directory)) {
            assertEquals(0, contents.count());
        }
    }

    private void assertOnlyEntry(Path file) throws IOException {
        try (var contents = Files.list(directory)) {
            assertEquals(List.of(file), contents.toList());
        }
    }
}
