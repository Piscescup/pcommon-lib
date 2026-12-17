package io.github.piscescup.pcommon.io.file;

import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.size.DataSize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class FileInfoTest {
    @Test
    void specialDirectoriesAreNotTraversableEvenWhenTheProviderAlsoSetsTheDirectoryFlag() {
        // Exercise Windows junction metadata on non-Windows CI as well.
        record Attributes(FileTime lastModifiedTime, FileTime lastAccessTime, FileTime creationTime,
                          boolean isRegularFile, boolean isDirectory, boolean isSymbolicLink,
                          boolean isOther, long size, Object fileKey) implements BasicFileAttributes {
        }

        var time = FileTime.from(Instant.EPOCH);
        var junction = new Attributes(time, time, time, false, true, false, true, 0, null);
        var info = FileInfo.from(Path.of("link"), junction);
        assertFalse(info.directory());
        assertFalse(info.symbolicLink());
        assertFalse(info.regularFile());
    }

    @Test
    void retainsASnapshotAcrossReplacementAndDeletion(@TempDir Path directory) throws IOException {
        var time = Instant.parse("2024-03-01T12:00:00Z");
        var path = FileUtils.writeUtf8(directory.resolve("backup.tar.gz"), "中");
        FileUtils.touch(path, time);
        var snapshot = FileInfo.read(path);
        assertEquals(snapshot, FileQuery.from(directory).list().getFirst());
        FileUtils.writeUtf8(path, "changed");
        assertNotEquals(snapshot.size(), FileInfo.read(path).size());
        Files.delete(path);
        assertEquals("backup.tar.gz", snapshot.name());
        assertEquals("gz", snapshot.extension());
        assertEquals(path, snapshot.path());
        assertEquals(DataSize.ofBytes(3), snapshot.size());
        assertEquals(time, snapshot.lastModifiedTime());
        assertNotNull(snapshot.creationTime());
        assertFalse(snapshot.directory());
        assertFalse(snapshot.symbolicLink());
        assertThrows(NoSuchFileException.class, () -> FileInfo.read(path));
    }

    @Test
    void recognizesDirectoriesAndHandlesRootNames(@TempDir Path directory) throws IOException {
        var info = FileInfo.read(directory);
        assertTrue(info.directory());
        assertFalse(info.symbolicLink());
        var root = new FileInfo(directory.getRoot(), DataSize.ZERO, Instant.EPOCH, Instant.EPOCH, true, false);
        assertEquals("", root.name());
        assertEquals("", root.extension());
    }
}
