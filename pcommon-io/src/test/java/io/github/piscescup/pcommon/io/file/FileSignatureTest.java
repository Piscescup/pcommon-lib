package io.github.piscescup.pcommon.io.file;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class FileSignatureTest {
    @TempDir
    Path directory;

    @Test
    void matchesBytesIndependentlyOfTheFilename() throws IOException {
        var file = Files.write(directory.resolve("wrong.txt"), HexFormat.of().parseHex("cafebabe0000"));
        var shortFile = Files.write(directory.resolve("short.class"), HexFormat.of().parseHex("cafeba"));
        Files.createDirectory(directory.resolve("folder"));
        assertFalse(FileSignature.JAVA_CLASS.matches(directory));
        assertFalse(FileSignature.JAVA_CLASS.matches(shortFile));
        var query = FileQuery.from(directory);
        assertEquals(List.of(FileInfo.read(file)), query.magicNumber("CaFeBabe").list());
        assertEquals(1, query.matchesSignature(FileSignature.JAVA_CLASS).statistics().fileCount());
        assertTrue(query.matchesSignature(FileSignature.PNG).list().isEmpty());
        assertThrows(IOException.class, () -> FileSignature.PNG.matches(directory.resolve("absent")));
    }

    @Test
    void signatureAndChecksumOperationsNeverFollowFinalLinks() throws IOException {
        var file = Files.write(directory.resolve("source"), HexFormat.of().parseHex("cafebabe"));
        var link = directory.resolve("link");
        try {
            Files.createSymbolicLink(link, file);
        } catch (IOException | UnsupportedOperationException unavailable) {
            assumeTrue(false, "Symbolic links unavailable: " + unavailable);
        }
        assertFalse(FileSignature.JAVA_CLASS.matches(link));
        assertThrows(IOException.class, () -> FileChecksums.sha256(link));
        assertThrows(IOException.class, () -> FileChecksums.crc32(link));
        var stats = FileQuery.from(directory).snapshot().statistics();
        assertEquals(1, stats.fileCount());
        assertEquals(4, stats.totalSize().toBytes());
    }

    @Test
    void matchesAtOffsetsAndDefensivelyCopiesPatterns() throws IOException {
        var path = Files.write(directory.resolve("binary"), new byte[] {1, 2, 3});
        var bytes = new byte[] {2, 3};
        var signature = FileSignature.of(1, bytes);
        bytes[0] = 7;
        assertTrue(signature.matches(path));
        assertTrue(FileSignature.ofHex(1, "0203").matches(path));
        assertFalse(FileSignature.ofHex(Long.MAX_VALUE, "01").matches(path));
        assertThrows(IllegalArgumentException.class, () -> FileSignature.ofHex(-1, "00"));
        assertThrows(IllegalArgumentException.class, () -> FileSignature.ofHex(""));
        assertThrows(IllegalArgumentException.class, () -> FileSignature.ofHex("123"));
        assertThrows(IllegalArgumentException.class, () -> FileSignature.ofHex("GH"));
    }

    @Test
    void shortCircuitsCheckedFiltersAndUnwrapsFailuresAtTerminalOperations() throws IOException {
        var file = Files.createFile(directory.resolve("match.dat"));
        Files.createFile(directory.resolve("ignore.txt"));
        var calls = new AtomicInteger();
        var failure = new IOException("filter failed");
        var query = FileQuery.from(directory).extension("dat").filterIO(info -> {
            assertEquals(file, info.path());
            calls.incrementAndGet();
            throw failure;
        });
        assertEquals(0, calls.get());
        assertSame(failure, assertThrows(IOException.class, query::statistics));
        assertSame(failure, assertThrows(IOException.class, query::snapshot));
        assertSame(failure, assertThrows(IOException.class, query::list));
        try (var entries = query.stream()) {
            assertSame(failure, assertThrows(UncheckedIOException.class, entries::count).getCause());
        }
        assertEquals(4, calls.get());
        Files.delete(file);
        assertTrue(query.list().isEmpty());
    }
}
