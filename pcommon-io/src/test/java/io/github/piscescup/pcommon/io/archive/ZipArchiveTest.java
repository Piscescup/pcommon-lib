package io.github.piscescup.pcommon.io.archive;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.support.FaultFileSystem;
import io.github.piscescup.pcommon.io.transfer.CopyProgress;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.*;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipException;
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
    void stagesInsideAnExistingWritableDestinationAndCleansUpOnFailure() throws IOException {
        var source = Files.createDirectory(temp.resolve("source"));
        Files.writeString(source.resolve("data"), "content");
        var zip = temp.resolve("input.zip");
        ZipArchiver.builder().build().archive(FileQuery.from(source), zip);
        var target = Files.createDirectory(temp.resolve("target"));
        var fs = new FaultFileSystem(temp) {
            @Override
            public void createDirectory(Path path, FileAttribute<?>... attrs) throws IOException {
                if (unwrap(path).getParent().equals(temp)) throw new AccessDeniedException(path.toString());
                super.createDirectory(path, attrs);
            }
        };
        var destination = fs.wrap(target);
        var failure = new IOException("stop");
        var failing = ZipExtractor.builder().onProgress(_ -> { throw failure; }).build();
        assertSame(failure, assertThrows(IOException.class, () -> failing.extract(zip, destination)));
        try (var entries = Files.list(target)) {
            assertEquals(0, entries.count());
        }
        ZipExtractor.builder().build().extract(zip, destination);
        try (var entries = Files.list(target)) {
            assertEquals(List.of(target.resolve("data")), entries.toList());
        }
        assertEquals("content", Files.readString(target.resolve("data")));
    }

    @Test
    void anEntryCannotBePublishedInsideTheTemporaryStagingTree() throws IOException {
        var source = Files.createDirectory(temp.resolve("source"));
        Files.writeString(Files.createDirectory(source.resolve("reserved")).resolve("data"), "content");
        var zip = temp.resolve("input.zip");
        ZipArchiver.builder().build().archive(FileQuery.from(source).recursive(), zip);
        var target = Files.createDirectory(temp.resolve("target"));
        var fs = new FaultFileSystem(temp) {
            @Override
            protected Path parse(String first, String... more) {
                // Force the otherwise random staging name to collide with an entry.
                return super.parse(first.startsWith(".pcommon-zip-") ? "reserved" : first, more);
            }
        };
        var reader = ZipExtractor.builder().build();
        assertThrows(ZipException.class, () -> reader.extract(zip, fs.wrap(target)));
        assertTrue(Files.notExists(target.resolve("reserved")));
    }

    @Test
    void explicitArchiveInputsUseTheSourceFileSystemsPathEquality() throws IOException {
        var source = Files.createDirectory(temp.resolve("source"));
        var lower = Files.writeString(source.resolve("a.txt"), "one");
        var upper = source.resolve("A.txt");
        var zip = temp.resolve("input.zip");
        var writer = ZipArchiver.builder().build();
        var paths = List.of(Path.of("a.txt"), upper);
        if (lower.equals(upper)) {
            assertThrows(ZipException.class, () -> writer.archive(source, paths, zip));
            assertTrue(Files.notExists(zip));
        } else {
            assumeTrue(Files.notExists(upper), "File store is case-insensitive despite distinct Path keys");
            Files.writeString(upper, "two");
            assertEquals(List.of("A.txt", "a.txt"), writer.archive(source, paths, zip).entries());
        }
    }

    @Test
    void publishesFilesAndEmptyDirectoriesInsideNewAndExistingZipFileSystemTrees() throws IOException {
        var source = Files.createDirectory(temp.resolve("source"));
        Files.createDirectories(source.resolve("sub/empty"));
        Files.writeString(source.resolve("sub/file.txt"), "payload");
        Files.writeString(source.resolve("a.txt"), "abcdef");
        var input = temp.resolve("source.zip");
        var writer = ZipArchiver.builder().build();
        var expected = writer.archive(FileQuery.from(source).recursive(), input);
        var empty = temp.resolve("empty.zip");
        writer.archive(source, List.of(), empty);
        var output = temp.resolve("output.zip");
        var extractor = ZipExtractor.builder().build();
        try (var fs = FileSystems.newFileSystem(output, Map.of("create", "true"))) {
            var fresh = fs.getPath("/new/deep");
            var existing = Files.createDirectory(fs.getPath("/existing"));
            var preview = ZipExtractor.builder().dryRun(true).build().extract(input, fresh);
            assertEquals(expected.entries(), preview.entries());
            assertTrue(Files.notExists(fresh.getParent()));
            assertEquals(expected, extractor.extract(input, fresh));
            assertEquals(expected, extractor.extract(input, existing));
            extractor.extract(empty, fs.getPath("/empty"));
        }
        try (var fs = FileSystems.newFileSystem(output)) {
            for (var path : List.of(fs.getPath("/new/deep"), fs.getPath("/existing"))) {
                assertEquals("abcdef", Files.readString(path.resolve("a.txt")));
                assertEquals("payload", Files.readString(path.resolve("sub/file.txt")));
                assertTrue(Files.isDirectory(path.resolve("sub/empty")));
                assertThrows(FileAlreadyExistsException.class, () -> extractor.extract(input, path));
            }
            assertTrue(Files.isDirectory(fs.getPath("/empty")));
            try (var paths = Files.walk(fs.getPath("/"))) {
                assertFalse(paths.anyMatch(path -> path.toString().contains(".pcommon-zip-")));
            }
        }
    }

    @Test
    void archivesIntoASelectedDirectoryWithoutIncludingStagingOrThePreviousArchive() throws IOException {
        var source = Files.createDirectory(temp.resolve("source"));
        Files.writeString(source.resolve("a.txt"), "abc");
        var backup = Files.createDirectory(source.resolve("backup"));
        Files.writeString(backup.resolve("keep.txt"), "keep");
        var target = backup.resolve("out.zip");
        var query = FileQuery.from(source).recursive();
        var writer = ZipArchiver.builder().build();
        var old = FileTime.fromMillis(1_000_000_000_000L);
        Files.setLastModifiedTime(backup, old);
        var first = writer.archive(query, target);
        assertEquals(List.of("a.txt", "backup/", "backup/keep.txt"), first.entries());
        var bytes = Files.readAllBytes(target);
        Files.setLastModifiedTime(backup, old);
        assertEquals(first, writer.archive(query, target));
        assertArrayEquals(bytes, Files.readAllBytes(target));
        Files.setLastModifiedTime(backup, old);
        assertEquals(first, writer.archive(source, List.of(Path.of("a.txt"), Path.of("backup"),
            Path.of("backup/keep.txt")), backup.resolve("new/deep/another.zip")));
    }

    @Test
    void canRepeatANestedBackupEvenOnZipFsWithoutFileKeys() throws IOException {
        var container = temp.resolve("container.zip");
        try (var fs = FileSystems.newFileSystem(container, Map.of("create", "true"))) {
            var root = Files.createDirectory(fs.getPath("/source"));
            Files.writeString(root.resolve("a.txt"), "abc");
            var output = Files.createDirectory(root.resolve("backup")).resolve("out.zip");
            var query = FileQuery.from(root).recursive();
            var writer = ZipArchiver.builder().build();
            var expected = writer.archive(query, output);
            assertEquals(List.of("a.txt", "backup/"), expected.entries());
            var bytes = Files.readAllBytes(output);
            assertEquals(expected, writer.archive(query, output));
            assertArrayEquals(bytes, Files.readAllBytes(output));
            assertEquals(expected, ZipExtractor.builder().build().extract(output, fs.getPath("/copy")));
        }
        try (var fs = FileSystems.newFileSystem(container)) {
            assertEquals("abc", Files.readString(fs.getPath("/copy/a.txt")));
            assertTrue(Files.isDirectory(fs.getPath("/copy/backup")));
        }
    }

    @Test
    void stillDetectsDirectoryChangesAfterCreatingTheStagedArchive() throws IOException {
        var source = Files.createDirectory(temp.resolve("source"));
        Files.writeString(source.resolve("a.txt"), "abc");
        var backup = Files.createDirectory(source.resolve("backup"));
        var target = Files.writeString(backup.resolve("out.zip"), "old");
        var changed = new AtomicBoolean();
        var writer = ZipArchiver.builder().onProgress(_ -> {
            Files.setLastModifiedTime(backup, FileTime.fromMillis(1_000_000_000_000L));
            changed.set(true);
        }).build();
        assertThrows(ZipException.class, () -> writer.archive(FileQuery.from(source).recursive(), target));
        assertTrue(changed.get());
        assertEquals("old", Files.readString(target));
    }

    @Test
    void rejectsAStagingDirectoryReplacedBetweenPlanningAndWriting() throws IOException {
        var source = Files.createDirectory(temp.resolve("source"));
        var backup = Files.createDirectory(source.resolve("backup"));
        var target = Files.writeString(backup.resolve("out.zip"), "old");
        var original = temp.resolve("original");
        var fs = new FaultFileSystem(temp) {
            @Override
            public SeekableByteChannel newByteChannel(Path path, Set<? extends OpenOption> options,
                                                      FileAttribute<?>... attrs) throws IOException {
                if (options.contains(StandardOpenOption.CREATE_NEW)) {
                    Files.move(backup, original);
                    Files.createDirectory(backup);
                }
                return super.newByteChannel(path, options, attrs);
            }
        };
        var writer = ZipArchiver.builder().build();
        assertThrows(ZipException.class,
            () -> writer.archive(FileQuery.from(fs.wrap(source)).recursive(), fs.wrap(target)));
        assertEquals("old", Files.readString(original.resolve("out.zip")));
        try (var children = Files.list(backup)) {
            assertEquals(0, children.count());
        }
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
        try (var foreign = FileSystems.newFileSystem(temp.resolve("foreign.zip"), Map.of("create", "true"))) {
            var file = Files.writeString(foreign.getPath("/file"), "foreign");
            assertThrows(IOException.class, () -> writer.archive(root, List.of(file), target));
        }
    }
}
