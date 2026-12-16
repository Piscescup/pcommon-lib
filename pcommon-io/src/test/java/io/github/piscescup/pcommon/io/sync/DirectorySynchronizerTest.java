package io.github.piscescup.pcommon.io.sync;

import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.watch.SnapshotMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class DirectorySynchronizerTest {
    @TempDir
    Path parent;
    Path source;
    Path target;

    @BeforeEach
    void createSource() throws IOException {
        source = Files.createDirectory(parent.resolve("source"));
        target = parent.resolve("backup/tree");
    }

    @Test
    void previewsWithoutCreatingParentsAndThenCopiesMissingEntries() throws IOException {
        Files.createDirectories(source.resolve("a/empty"));
        Files.writeString(source.resolve("a/data"), "hello");
        var options = SyncOptions.builder().dryRun(true).build();
        var plan = DirectorySynchronizer.sync(source, target, options);
        assertTrue(plan.dryRun());
        assertEquals(DataSize.ZERO, plan.bytesCopied());
        assertThrows(IllegalArgumentException.class, () -> new SyncResult(plan.changes(), DataSize.ofBytes(1), true));
        assertEquals(Set.of(Path.of("a"), Path.of("a/empty"), Path.of("a/data")), plan.changes().created());
        assertFalse(Files.exists(parent.resolve("backup")));
        var result = DirectorySynchronizer.sync(source, target);
        assertFalse(result.dryRun());
        assertEquals(plan.changes(), result.changes());
        assertEquals(DataSize.ofBytes(5), result.bytesCopied());
        assertTrue(DirectoryComparison.compare(source, target).isIdentical());
        assertTrue(DirectorySynchronizer.sync(source, target).changes().isEmpty());
    }

    @Test
    void preservesExtraEntriesByDefaultAndCopiesOnlyChangedFiles() throws IOException {
        Files.createDirectories(target);
        var first = Files.writeString(source.resolve("changed"), "abc");
        var second = Files.writeString(target.resolve("changed"), "xyz");
        Files.setLastModifiedTime(second, Files.getLastModifiedTime(first));
        Files.writeString(source.resolve("same"), "same");
        var untouched = Files.writeString(target.resolve("same"), "same");
        Files.setLastModifiedTime(untouched, FileTime.fromMillis(600000));
        var timestamp = Files.getLastModifiedTime(untouched);
        var extra = Files.writeString(target.resolve("extra"), "keep");
        var result = DirectorySynchronizer.sync(source, target);
        assertEquals(Set.of(Path.of("changed")), result.changes().modified());
        assertEquals(1, result.changes().size());
        assertEquals(DataSize.ofBytes(3), result.bytesCopied());
        assertEquals("abc", Files.readString(second));
        assertEquals("keep", Files.readString(extra));
        assertEquals(timestamp, Files.getLastModifiedTime(untouched));
        assertTrue(DirectorySynchronizer.sync(source, target).changes().isEmpty());
    }

    @Test
    void removesOnlyExplicitlyRequestedEntriesInChildFirstOrder() throws IOException {
        Files.createDirectories(target.resolve("old/sub"));
        var extra = Files.writeString(target.resolve("old/sub/file"), "orphan");
        var builder = SyncOptions.builder().deleteExtraneous(true);
        var preview = DirectorySynchronizer.sync(source, target, builder.dryRun(true).build());
        assertEquals(3, preview.changes().deleted().size());
        assertEquals("orphan", Files.readString(extra));
        var result = DirectorySynchronizer.sync(source, target, builder.dryRun(false).build());
        assertEquals(preview.changes(), result.changes());
        assertTrue(DirectoryComparison.compare(source, target).isIdentical());
        assertTrue(Files.isDirectory(target));
    }

    @Test
    void preservesModificationTimesForMetadataBasedUpdates() throws IOException {
        var file = Files.writeString(source.resolve("a"), "test");
        Files.setLastModifiedTime(file, FileTime.fromMillis(300000));
        var options = SyncOptions.builder().snapshotMode(SnapshotMode.METADATA).build();
        DirectorySynchronizer.sync(source, target, options);
        assertEquals(Files.getLastModifiedTime(file), Files.getLastModifiedTime(target.resolve("a")));
        assertTrue(DirectorySynchronizer.sync(source, target, options).changes().isEmpty());
    }

    @Test
    void rejectsOverlapsAndInvalidRootsBeforeCreatingAnything() throws IOException {
        Files.writeString(source.resolve("item"), "keep");
        assertThrows(IOException.class, () -> DirectorySynchronizer.sync(source, source));
        assertThrows(IOException.class, () -> DirectorySynchronizer.sync(source, parent));
        assertThrows(IOException.class, () -> DirectorySynchronizer.sync(source, source.resolve("new/deep")));
        assertFalse(Files.exists(source.resolve("new")));
        assertThrows(NotDirectoryException.class, () -> DirectorySynchronizer.sync(source.resolve("item"), target));
        assertThrows(IOException.class, () -> DirectorySynchronizer.sync(source, source.getRoot()));
        assertThrows(IOException.class, () -> DirectorySynchronizer.sync(parent.resolve("missing"), target));
        assertFalse(Files.exists(target));
    }

    @Test
    void fileDirectoryConflictsPreventAllCopiesAndRemovals() throws IOException {
        Files.createDirectories(target.resolve("conflict"));
        Files.createFile(source.resolve("new"));
        Files.createFile(source.resolve("conflict"));
        var extra = Files.writeString(target.resolve("extra"), "keep");
        var options = SyncOptions.builder().deleteExtraneous(true).build();
        assertThrows(IOException.class, () -> DirectorySynchronizer.sync(source, target, options));
        assertTrue(Files.isDirectory(target.resolve("conflict")));
        assertEquals("keep", Files.readString(extra));
        assertFalse(Files.exists(target.resolve("new")));
    }

    @Test
    void rejectsLinksAndAliasesWithoutTouchingTheirTargets() throws IOException {
        Files.createDirectories(target);
        var outside = Files.createDirectory(parent.resolve("outside"));
        var data = Files.writeString(outside.resolve("data"), "keep");
        try {
            Files.createSymbolicLink(target.resolve("alias"), outside);
            Files.createSymbolicLink(parent.resolve("source-link"), source);
        } catch (IOException | UnsupportedOperationException unavailable) {
            assumeTrue(false, "Symbolic links unavailable: " + unavailable);
        }
        var options = SyncOptions.builder().deleteExtraneous(true).build();
        assertThrows(IOException.class, () -> DirectorySynchronizer.sync(source, target, options));
        var inside = parent.resolve("source-link/in");
        var preview = SyncOptions.builder().dryRun(true).build();
        var overlap = assertThrows(FileSystemException.class, () -> DirectorySynchronizer.sync(source, inside, preview));
        assertEquals("Directory trees overlap", overlap.getReason());
        assertThrows(FileSystemException.class, () -> DirectorySynchronizer.sync(source, inside));
        assertTrue(Files.isSymbolicLink(target.resolve("alias")));
        assertFalse(Files.exists(source.resolve("in")));
        assertEquals("keep", Files.readString(data));
    }

    @Test
    void resolvesLinkedParentsButRejectsLinkedRootsAndBrokenLinks() throws IOException {
        var real = Files.createDirectory(parent.resolve("real"));
        Files.createDirectory(real.resolve("existing"));
        Files.writeString(source.resolve("item"), "data");
        var alias = parent.resolve("alias");
        var broken = parent.resolve("broken");
        var fileLink = parent.resolve("file-link");
        try {
            Files.createSymbolicLink(alias, real);
            Files.createSymbolicLink(broken, parent.resolve("missing"));
            Files.createSymbolicLink(fileLink, source.resolve("item"));
        } catch (IOException | UnsupportedOperationException unavailable) {
            assumeTrue(false, "Symbolic links unavailable: " + unavailable);
        }

        var preview = SyncOptions.builder().dryRun(true).build();
        for (String name : Set.of("direct", "existing/deeper")) {
            var destination = alias.resolve(name);
            var plan = DirectorySynchronizer.sync(source, destination, preview);
            assertFalse(Files.exists(real.resolve(name)));
            assertEquals(plan.changes(), DirectorySynchronizer.sync(source, destination).changes());
            assertEquals("data", Files.readString(real.resolve(name).resolve("item")));
        }
        assertThrows(NotDirectoryException.class, () -> DirectorySynchronizer.sync(source, alias));
        assertThrows(NotDirectoryException.class, () -> DirectorySynchronizer.sync(source, broken.resolve("new")));
        // Some providers reject the path as soon as a parent resolves to a regular file.
        assertThrows(FileSystemException.class, () -> DirectorySynchronizer.sync(source, fileLink.resolve("new")));
        assertEquals("data", Files.readString(source.resolve("item")));
        assertFalse(Files.exists(parent.resolve("missing")));
    }

    @Test
    void detectsArchiveNameCollisionsBeforeCreatingTheDestination() throws IOException {
        try (var zip = FileSystems.newFileSystem(parent.resolve("names.zip"), Map.of("create", "true"))) {
            var root = zip.getPath("/");
            Files.createFile(root.resolve("Report"));
            Files.createFile(root.resolve("report"));
            var preview = SyncOptions.builder().dryRun(true).build();
            if (target.resolve("Report").equals(target.resolve("report"))) {
                assertThrows(FileSystemException.class, () -> DirectorySynchronizer.sync(root, target, preview));
            } else {
                assertEquals(2, DirectorySynchronizer.sync(root, target, preview).changes().created().size());
            }
            assertFalse(Files.exists(target));
        }
    }

    @Test
    void copiesFromAnArchiveUsingTargetRelativePaths() throws IOException {
        try (var zip = FileSystems.newFileSystem(parent.resolve("tree.zip"), Map.of("create", "true"))) {
            var root = zip.getPath("/");
            Files.createDirectory(root.resolve("sub"));
            Files.writeString(root.resolve("sub/data"), "content");
            var result = DirectorySynchronizer.sync(root, target);
            assertTrue(result.changes().created().contains(Path.of("sub/data")));
            assertEquals("content", Files.readString(target.resolve("sub/data")));
            assertTrue(DirectoryComparison.compare(root, target).isIdentical());
        }
    }
}
