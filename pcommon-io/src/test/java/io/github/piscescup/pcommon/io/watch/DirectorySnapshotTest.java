package io.github.piscescup.pcommon.io.watch;

import io.github.piscescup.pcommon.contract.Snapshotable;
import io.github.piscescup.pcommon.contract.diff.Diffable;
import io.github.piscescup.pcommon.contract.diff.Difference;
import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.file.FileInfo;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.size.DataSize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class DirectorySnapshotTest {
    @TempDir
    Path root;

    @Test
    void matchingTimestampsAndSizesCannotHideAChangeOfEntryType() {
        var snapshots = List.of(
            new FileInfo(root, DataSize.ZERO, Instant.EPOCH, Instant.EPOCH, true, false),
            new FileInfo(root, DataSize.ZERO, Instant.EPOCH, Instant.EPOCH, false, true),
            new FileInfo(root, DataSize.ZERO, Instant.EPOCH, Instant.EPOCH, false, false),
            new FileInfo(root, DataSize.ZERO, Instant.EPOCH, Instant.EPOCH, false, false, false)
        ).stream().map(info -> new FileSnapshot(info, Optional.empty())).toList();
        for (var left : snapshots) {
            for (var right : snapshots) {
                assertEquals(left.equals(right), left.sameState(right));
            }
        }
    }

    @Test
    void supportsAllThreeContractsAndDiffsInTheExpectedDirection() throws IOException {
        var database = FileUtils.writeUtf8(root.resolve("sub/db.yaml"), "port=80");
        var mail = FileUtils.writeUtf8(root.resolve("mail.yaml"), "enabled");
        FileUtils.writeUtf8(root.resolve("same.yaml"), "ok");
        FileUtils.writeUtf8(root.resolve("target/skip.yaml"), "build");
        var query = FileQuery.from(root).recursive().filesOnly().excludeDirectory("target")
            .extension("yaml").sorted(Comparator.comparing(FileInfo::name));
        Snapshotable<DirectorySnapshot, IOException> source = query;
        var before = source.snapshot();
        assertEquals(root, before.root());
        assertNotNull(before.capturedAt());
        assertEquals(SnapshotMode.METADATA, before.mode());
        assertEquals(List.of(Path.of("sub/db.yaml"), Path.of("mail.yaml"), Path.of("same.yaml")),
            List.copyOf(before.entries().keySet()));
        assertThrows(UnsupportedOperationException.class, before.entries()::clear);

        Files.writeString(database, "port=8080");
        Files.delete(mail);
        Files.writeString(root.resolve("oss.yaml"), "key");
        Files.writeString(root.resolve("ignored.txt"), "notes");
        var after = source.snapshot();
        Files.delete(database);
        Diffable<DirectorySnapshot, FileChangeSet> baseline = before;
        Difference<Path> changes = baseline.diff(after);
        assertTrue(changes.hasChanges());
        assertEquals(Set.of(Path.of("oss.yaml")), changes.created());
        assertEquals(Set.of(Path.of("sub/db.yaml")), changes.modified());
        assertEquals(Set.of(Path.of("mail.yaml")), changes.deleted());
        assertEquals(3, changes.size());
        assertEquals(changes.created(), after.diff(before).deleted());
        assertEquals(changes.deleted(), after.diff(before).created());
        assertEquals(changes.modified(), after.diff(before).modified());
        assertTrue(before.diff(before).isEmpty());
        assertTrue(after.file(Path.of("mail.yaml")).isEmpty());
        assertEquals(DataSize.ofBytes(7), before.file(Path.of("sub/db.yaml")).orElseThrow().info().size());
    }

    @Test
    void digestDetectsChangesWithTheSameLengthAndTimeAndIgnoresTimestampOnlyUpdates() throws IOException {
        var file = Files.writeString(root.resolve("file"), "abc");
        var originalTime = Files.getLastModifiedTime(file);
        var query = FileQuery.from(root);
        var metadata = query.snapshot();
        var hashed = query.snapshot(SnapshotMode.SHA_256);
        var snapshot = FileSnapshot.read(file, SnapshotMode.SHA_256);
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            snapshot.sha256().orElseThrow());
        assertEquals(snapshot, hashed.file(Path.of("file")).orElseThrow());
        var withoutDigest = FileSnapshot.read(file, SnapshotMode.METADATA);
        assertFalse(snapshot.sameState(withoutDigest));
        assertFalse(withoutDigest.sameState(snapshot));

        Files.writeString(file, "xyz");
        Files.setLastModifiedTime(file, originalTime);
        assertTrue(metadata.diff(query.snapshot()).isEmpty());
        var updated = query.snapshot(SnapshotMode.SHA_256);
        assertEquals(Set.of(Path.of("file")), hashed.diff(updated).modified());

        Files.setLastModifiedTime(file, FileTime.from(Instant.parse("2022-02-01T01:00:00Z")));
        assertTrue(updated.diff(query.snapshot(SnapshotMode.SHA_256)).isEmpty());
        assertEquals(Set.of(Path.of("file")), metadata.diff(query.snapshot()).modified());
    }

    @Test
    void failsOnADisappearingEntryInsteadOfSilentlyDroppingItsDigest() throws IOException {
        var file = Files.writeString(root.resolve("item"), "before");
        var query = FileQuery.from(root).filter(info -> {
            try {
                Files.delete(info.path());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return true;
        });
        assertThrows(NoSuchFileException.class, () -> query.snapshot(SnapshotMode.SHA_256));
        assertFalse(Files.exists(file));
    }

    @Test
    void capturesEntriesFromASeparateFileSystem() throws IOException {
        try (var zip = FileSystems.newFileSystem(root.resolve("capture.zip"), Map.of("create", "true"))) {
            var query = FileQuery.from(zip.getPath("/")).recursive().filesOnly();
            var before = query.snapshot();
            FileUtils.writeUtf8(zip.getPath("/src/main.txt"), "hello");
            var change = before.diff(query.snapshot());
            assertEquals(Set.of(zip.getPath("src/main.txt")), change.created());
            var hashed = query.snapshot(SnapshotMode.SHA_256);
            assertTrue(hashed.file(zip.getPath("src/main.txt")).orElseThrow().sha256().isPresent());
            assertThrows(UnsupportedOperationException.class, () -> query.watch().start());
        }
    }

    @Test
    void tracksMembershipAndEntryTypeAndRejectsUnrelatedSnapshots(@TempDir Path other) throws IOException {
        Path item = FileUtils.writeUtf8(root.resolve("item"), "xyz");
        var query = FileQuery.from(root);
        var before = query.snapshot();
        var hashed = query.snapshot(SnapshotMode.SHA_256);
        var selected = query.filesOnly().largerThan(DataSize.ofBytes(1));
        var included = selected.snapshot();
        Files.writeString(item, "x");
        assertEquals(Set.of(Path.of("item")), included.diff(selected.snapshot()).deleted());
        Files.delete(item);
        Files.createDirectory(item);
        assertEquals(Set.of(Path.of("item")), before.diff(query.snapshot()).modified());
        assertTrue(query.snapshot(SnapshotMode.SHA_256).file(Path.of("item")).orElseThrow().sha256().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> before.diff(hashed));
        assertThrows(IllegalArgumentException.class, () -> before.diff(FileQuery.from(other).snapshot()));
        assertThrows(NullPointerException.class, () -> query.snapshot(null));
    }

    @Test
    void observesOnlyDirectoriesThatAreReallyTraversed() throws IOException {
        Files.createDirectories(root.resolve("sub/deep"));
        Files.createDirectories(root.resolve("skip/ignored"));
        var file = Files.createFile(root.resolve("sub/match"));
        var dirs = new ArrayList<Path>();
        var entries = new ArrayList<FileInfo>();
        var query = FileQuery.from(root).maxDepth(2).filesOnly().excludeDirectory("skip");
        query.visit(dirs::add, entries::add);
        assertEquals(List.of(root, root.resolve("sub")), dirs);
        assertEquals(List.of(FileInfo.read(file)), entries);
        var failure = new IOException("registration failed");
        assertSame(failure, assertThrows(IOException.class, () -> query.visit(path -> {
            if (!path.equals(root)) throw failure;
        }, _ -> fail("Must not enter failed directory"))));
        assertEquals(entries, query.list());
    }

    @Test
    void snapshotsDisjointRelativeKeysWithoutAliasing() {
        var keys = new HashSet<>(Set.of(Path.of("a")));
        var set = new FileChangeSet(keys, Set.of(), Set.of());
        keys.clear();
        assertEquals(1, set.size());
        assertThrows(UnsupportedOperationException.class, set.created()::clear);
        assertThrows(IllegalArgumentException.class, () -> new FileChangeSet(set.created(), set.created(), Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new FileChangeSet(set.created(), Set.of(), set.created()));
        assertThrows(IllegalArgumentException.class, () -> new FileChangeSet(Set.of(), set.created(), set.created()));
        for (var invalid : List.of(root, Path.of(""), Path.of(".."), Path.of("x/../a"))) {
            assertThrows(IllegalArgumentException.class, () -> new FileChangeSet(Set.of(invalid), Set.of(), Set.of()));
        }
    }
}
