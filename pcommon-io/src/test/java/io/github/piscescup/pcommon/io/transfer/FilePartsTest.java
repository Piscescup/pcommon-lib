package io.github.piscescup.pcommon.io.transfer;

import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.support.FaultFileSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class FilePartsTest {
    @TempDir
    Path directory;

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 8192, 8193, 16384, 200000})
    void roundTripsBinaryInputWithoutTrailingEmptyParts(int length) throws IOException {
        byte[] data = new byte[length];
        new Random(123).nextBytes(data);
        var source = Files.write(directory.resolve("data.bin"), data);
        var parts = FileSplitter.split(source, directory.resolve("parts"), DataSize.ofKibibytes(8));
        assertEquals(Math.ceilDiv(length, 8192), parts.size());
        for (int i = 0; i < parts.size(); i++) {
            assertEquals(Math.min(8192, length - i * 8192), Files.size(parts.get(i)));
        }
        assertThrows(UnsupportedOperationException.class, () -> parts.add(source));
        var target = FileMerger.merge(parts, directory.resolve("nested/result"));
        assertArrayEquals(data, Files.readAllBytes(target));
        assertArrayEquals(data, Files.readAllBytes(source));
    }

    @Test
    void rollbackContinuesAfterAnUndeletablePartAndRetainsTheCollisionAsPrimary() throws IOException {
        var source = Files.writeString(directory.resolve("input"), "abc");
        var blocked = directory.resolve("input.part000001");
        var existing = Files.writeString(directory.resolve("input.part000003"), "keep");
        var cleanup = new IOException("delete denied");
        var fs = new FaultFileSystem(directory) {
            @Override
            public void delete(Path path) throws IOException {
                if (unwrap(path).equals(blocked)) throw cleanup;
                super.delete(path);
            }
        };
        var failure = assertThrows(FileAlreadyExistsException.class, () ->
            FileSplitter.split(source, fs.wrap(directory), DataSize.ofBytes(1)));
        assertArrayEquals(new Throwable[]{cleanup}, failure.getSuppressed());
        assertEquals("a", Files.readString(blocked));
        assertTrue(Files.notExists(directory.resolve("input.part000002")));
        assertEquals("keep", Files.readString(existing));
        assertEquals("abc", Files.readString(source));
    }

    @Test
    void collisionsNeverReplaceOldPartsAndRemoveNewOnes() throws IOException {
        var source = Files.writeString(directory.resolve("input"), "12345");
        var existing = Files.writeString(directory.resolve("input.part000002"), "keep");
        assertThrows(IllegalArgumentException.class, () -> FileSplitter.split(source, directory, DataSize.ZERO));
        assertThrows(FileAlreadyExistsException.class,
            () -> FileSplitter.split(source, directory, DataSize.ofBytes(2)));
        assertFalse(Files.exists(directory.resolve("input.part000001")));
        assertEquals("keep", Files.readString(existing));
    }

    @Test
    void honorsCallerOrderAndPreservesTheTargetOnMissingInput() throws IOException {
        var a = Files.writeString(directory.resolve("a"), "one");
        var b = Files.writeString(directory.resolve("b"), "two");
        var target = FileMerger.merge(List.of(b, a, b), directory.resolve("out"));
        assertEquals("twoonetwo", Files.readString(target));
        assertThrows(IOException.class, () -> FileMerger.merge(List.of(a, directory.resolve("missing")), target));
        assertEquals("twoonetwo", Files.readString(target));
    }
}
