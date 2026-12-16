package io.github.piscescup.pcommon.io.sync;

import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.watch.SnapshotMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DirectoryComparisonTest {
    @TempDir
    Path left;
    @TempDir
    Path right;

    @Test
    void comparesAllFourGroupsByRelativePathAndIgnoresDirectoryTimes() throws IOException {
        Files.createDirectories(left.resolve("sub/empty"));
        Files.createDirectories(right.resolve("sub/empty"));
        Files.writeString(left.resolve("sub/same"), "one");
        Files.writeString(right.resolve("sub/same"), "one");
        Files.writeString(left.resolve("new"), "left");
        Files.writeString(right.resolve("extra"), "right");
        Files.writeString(left.resolve("changed"), "abc");
        Files.writeString(right.resolve("changed"), "xyz");
        Files.setLastModifiedTime(left.resolve("sub"), FileTime.fromMillis(500000));
        var result = DirectoryComparison.compare(left, right);
        assertFalse(result.isIdentical());
        assertEquals(Set.of(Path.of("new")), result.onlyInLeft());
        assertEquals(Set.of(Path.of("extra")), result.onlyInRight());
        assertEquals(Set.of(Path.of("changed")), result.modified());
        assertEquals(Set.of(Path.of("sub"), Path.of("sub/empty"), Path.of("sub/same")), result.unchanged());
        assertEquals(result.onlyInLeft(), result.changes().deleted());
        assertEquals(result.onlyInRight(), result.changes().created());
        assertThrows(UnsupportedOperationException.class, () -> result.unchanged().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.modified().clear());
    }

    @Test
    void metadataAndContentModesDetectDifferentEdits() throws IOException {
        var first = Files.writeString(left.resolve("a"), "abc");
        var second = Files.writeString(right.resolve("a"), "def");
        Files.setLastModifiedTime(second, Files.getLastModifiedTime(first));
        assertTrue(DirectoryComparison.compare(left, right, SnapshotMode.METADATA).isIdentical());
        assertFalse(DirectoryComparison.compare(left, right).isIdentical());
        Files.writeString(second, "abc");
        Files.setLastModifiedTime(second, FileTime.fromMillis(500000));
        assertTrue(DirectoryComparison.compare(left, right).isIdentical());
        assertFalse(DirectoryComparison.compare(left, right, SnapshotMode.METADATA).isIdentical());
    }

    @Test
    void comparesFilteredSnapshotsWithoutReopeningFilesOrWeakeningDiff() throws IOException {
        var first = Files.writeString(left.resolve("a.txt"), "abc");
        Files.writeString(right.resolve("a.txt"), "abc");
        Files.createDirectory(right.resolve("other"));
        var a = FileQuery.from(left).filesOnly().snapshot(SnapshotMode.SHA_256);
        var b = FileQuery.from(right).filesOnly().snapshot(SnapshotMode.SHA_256);
        Files.delete(first);
        assertTrue(DirectoryComparison.compare(a, b).isIdentical());
        assertThrows(IllegalArgumentException.class, () -> a.diff(b));
        assertThrows(IllegalArgumentException.class,
            () -> DirectoryComparison.compare(a, FileQuery.from(right).snapshot()));
    }

    @Test
    void mapsNamesAcrossFileSystemsAndReportsTypeChanges() throws IOException {
        Files.createDirectory(left.resolve("sub"));
        Files.writeString(left.resolve("sub/name"), "content");
        try (var zip = FileSystems.newFileSystem(right.resolve("tree.zip"), Map.of("create", "true"))) {
            var root = zip.getPath("/");
            Files.createDirectory(root.resolve("sub"));
            Files.createDirectory(root.resolve("sub/name"));
            assertEquals(Set.of(zip.getPath("sub/name")), DirectoryComparison.compare(left, root).modified());
            assertEquals(Set.of(Path.of("sub/name")), DirectoryComparison.compare(root, left).modified());
        }
    }
}
