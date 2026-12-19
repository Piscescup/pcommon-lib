package io.github.piscescup.pcommon.io.archive;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.transfer.CopyProgress;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ZipArchiveTest {
    @TempDir
    Path temp;

    @Test
    void producesStableBytesAcrossTimestampsAndInputOrderAndExtractsEmptyDirectories() throws IOException {
        var root = Files.createDirectory(temp.resolve("source"));
        var empty = Files.createDirectories(root.resolve("sub/empty"));
        var first = Files.writeString(root.resolve("sub/é.txt"), "abc");
        var last = Files.writeString(root.resolve("z"), "1234");
        var zip = root.resolve("result.zip");
        var progress = new ArrayList<CopyProgress>();
        var options = ZipArchiver.builder().compressionLevel(6).maxTotalSize(DataSize.ofBytes(7));
        var writer = options.onProgress(progress::add).build();
        options.compressionLevel(0).maxTotalSize(DataSize.ZERO);
        var written = writer.archive(root, List.of(last, empty, Path.of("sub/é.txt")), zip);
        assertEquals(List.of("sub/empty/", "sub/é.txt", "z"), written.entries());
        assertEquals(DataSize.ofBytes(7), written.uncompressedSize());
        assertFalse(written.dryRun());
        assertThrows(UnsupportedOperationException.class, () -> written.entries().clear());
        assertEquals(100, progress.getLast().percentage().orElseThrow());
        var original = Files.readAllBytes(zip);
        Files.setLastModifiedTime(first, FileTime.fromMillis(10000));
        var query = FileQuery.from(root).recursive().filterName(name -> !name.equals("sub")).sortedBySizeDescending();
        assertEquals(written, writer.archive(query, zip));
        assertArrayEquals(original, Files.readAllBytes(zip));
        try (var jdk = new ZipFile(zip.toFile())) {
            assertEquals(written.entries(), jdk.stream().map(java.util.zip.ZipEntry::getName).toList());
        }

        var target = temp.resolve("new/deep/target");
        var settings = ZipExtractor.builder().maxEntrySize(DataSize.ofBytes(4)).maxEntries(3)
            .maxTotalSize(DataSize.ofBytes(7)).onProgress(progress::add);
        var preview = settings.dryRun(true).build().extract(zip, target);
        assertTrue(preview.dryRun());
        assertEquals(written.entries(), preview.entries());
        assertTrue(Files.notExists(temp.resolve("new")));
        var reader = settings.dryRun(false).build();
        assertEquals(written, reader.extract(zip, target));
        assertTrue(Files.isDirectory(target.resolve("sub/empty")));
        assertEquals("abc", Files.readString(target.resolve("sub/é.txt")));
        assertEquals("1234", Files.readString(target.resolve("z")));
        assertEquals(100, progress.getLast().percentage().orElseThrow());
        assertThrows(FileAlreadyExistsException.class, () -> reader.extract(zip, target));
        assertEquals("1234", Files.readString(target.resolve("z")));

        var existing = Files.createDirectory(temp.resolve("existing"));
        Files.writeString(existing.resolve("other"), "untouched");
        reader.extract(zip, existing);
        assertEquals("abc", Files.readString(existing.resolve("sub/é.txt")));
        assertEquals("untouched", Files.readString(existing.resolve("other")));
        assertTrue(Files.isDirectory(existing.resolve("sub/empty")));
    }

    @Test
    void interruptionAndListenerFailuresLeaveOriginalArchiveAndDestinationIntact() throws IOException {
        var source = Files.createDirectory(temp.resolve("source"));
        byte[] large = new byte[65536];
        new Random(97).nextBytes(large);
        Files.write(source.resolve("binary"), large);
        var query = FileQuery.from(source);
        var zip = Files.writeString(temp.resolve("stable.zip"), "old");
        var stop = new AtomicBoolean();
        var writer = ZipArchiver.builder().cancelWhen(stop::get).onProgress(_ -> stop.set(true)).build();
        assertThrows(InterruptedIOException.class, () -> writer.archive(query, zip));
        assertThrows(InterruptedIOException.class, () -> writer.archive(query, zip));
        var failed = ZipArchiver.builder().onProgress(_ -> { throw new IOException("callback"); }).build();
        assertThrows(IOException.class, () -> failed.archive(query, zip));
        assertEquals("old", Files.readString(zip));
        assertThrows(SizeLimitExceededException.class,
            () -> ZipArchiver.builder().maxTotalSize(DataSize.ofBytes(1)).build().archive(query, zip));

        ZipArchiver.builder().build().archive(query, zip);
        var target = temp.resolve("absent");
        var reader = ZipExtractor.builder().cancelWhen(stop::get).onProgress(_ -> stop.set(true)).build();
        assertThrows(InterruptedIOException.class, () -> reader.extract(zip, target));
        stop.set(false);
        assertThrows(InterruptedIOException.class, () -> reader.extract(zip, target));
        assertTrue(Files.notExists(target));
        try (var children = Files.list(temp)) {
            assertEquals(2, children.count());
        }
        ZipExtractor.builder().build().extract(zip, target);
        assertArrayEquals(large, Files.readAllBytes(target.resolve("binary")));
    }

    @Test
    void rejectsBadSettingsAndInvalidArchiveInputsBeforePublishing() throws IOException {
        var source = Files.createDirectory(temp.resolve("source"));
        var input = Files.writeString(source.resolve("a"), "1");
        var zip = temp.resolve("test.zip");
        var writer = ZipArchiver.builder().build();
        assertThrows(IOException.class, () -> writer.archive(source, List.of(input, input), zip));
        assertThrows(IOException.class, () -> writer.archive(source, List.of(input), input));
        assertThrows(IOException.class, () -> writer.archive(source, List.of(Path.of("../outside")), zip));
        assertThrows(IOException.class, () -> writer.archive(source, List.of(temp), zip));
        assertThrows(IOException.class, () -> writer.archive(source, List.of(input), temp));
        assertThrows(IOException.class, () -> writer.archive(source, List.of(input), temp.getRoot()));
        assertThrows(IOException.class, () -> writer.archive(input, List.of(), zip));
        assertTrue(Files.notExists(zip));
        assertThrows(IllegalArgumentException.class, () -> ZipArchiver.builder().compressionLevel(-2));
        assertThrows(IllegalArgumentException.class, () -> ZipArchiver.builder().compressionLevel(10));
        assertThrows(IllegalArgumentException.class, () -> ZipExtractor.builder().maxEntries(0));
        assertThrows(IllegalArgumentException.class, () -> SizeLimitExceededException.forEntryCount(0));
        assertThrows(IllegalArgumentException.class, () -> ZipExtractor.builder().maxCompressionRatio(0));
        assertThrows(IllegalArgumentException.class, () -> ZipExtractor.builder().maxCompressionRatio(Double.NaN));
        assertThrows(NullPointerException.class, () -> ZipExtractor.builder().duplicatePolicy(null));
        assertThrows(NullPointerException.class, () -> ZipArchiver.builder().cancelWhen(null));
        var empty = writer.archive(source, List.of(), zip);
        assertEquals(empty, ZipExtractor.builder().build().extract(zip, temp.resolve("empty")));
        assertThrows(IOException.class, () -> ZipExtractor.builder().build().extract(zip, temp.getRoot()));
    }

    @Test
    void rejectsDirectoryLinksForArchiveAndExtraction() throws IOException {
        var source = Files.createDirectory(temp.resolve("source"));
        var outside = Files.createDirectory(temp.resolve("outside"));
        var target = Files.createDirectory(temp.resolve("target"));
        var path = Files.writeString(Files.createDirectory(source.resolve("inner")).resolve("child"), "data");
        var writer = ZipArchiver.builder().build();
        var zip = temp.resolve("test.zip");
        writer.archive(source, List.of(path), zip);
        try {
            Files.createSymbolicLink(target.resolve("inner"), outside);
        } catch (IOException | UnsupportedOperationException unavailable) {
            assumeTrue(false, "Symbolic links unavailable: " + unavailable);
        }
        assertThrows(IOException.class, () -> writer.archive(FileQuery.from(target), zip));
        assertThrows(IOException.class, () -> writer.archive(target, List.of(Path.of("inner/child")), zip));
        var extractor = ZipExtractor.builder().build();
        assertThrows(IOException.class, () -> extractor.extract(zip, target));
        assertThrows(IOException.class, () -> extractor.extract(zip, target.resolve("inner/future")));
        assertTrue(Files.notExists(outside.resolve("child")));
    }

    @Test
    void rejectsChangesToLaterInputsAndForeignFileSystemsBeforeReplacingTarget() throws IOException {
        var root = Files.createDirectory(temp.resolve("source"));
        var a = Files.writeString(root.resolve("a"), "one");
        var b = Files.writeString(root.resolve("b"), "two");
        var target = Files.writeString(temp.resolve("target.zip"), "old");
        var changing = ZipArchiver.builder().onProgress(_ -> Files.writeString(b, "changed")).build();
        assertThrows(IOException.class, () -> changing.archive(root, List.of(a, b), target));
        assertEquals("old", Files.readString(target));
        var writer = ZipArchiver.builder().build();
        assertThrows(NoSuchFileException.class,
            () -> writer.archive(temp.resolve("missing"), List.of(), target));
        try (var foreign = FileSystems.newFileSystem(temp.resolve("foreign.zip"), java.util.Map.of("create", "true"))) {
            var file = Files.writeString(foreign.getPath("/file"), "foreign");
            assertThrows(IOException.class, () -> writer.archive(root, List.of(file), target));
        }
    }
}
