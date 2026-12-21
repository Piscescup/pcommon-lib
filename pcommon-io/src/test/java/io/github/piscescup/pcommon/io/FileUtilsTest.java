package io.github.piscescup.pcommon.io;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.size.DataSize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.file.*;
import java.time.Instant;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class FileUtilsTest {
    @TempDir
    Path directory;

    @Test
    void writesAppendsAndTruncatesUtf8WithoutChangingLineEndings() throws IOException {
        Path path = directory.resolve("config/子目录/文件.txt");
        assertEquals(path, FileUtils.appendUtf8(path, "你好\r\n"));
        assertEquals(path, FileUtils.appendUtf8(path, "π"));
        assertEquals("你好\r\nπ", FileUtils.readUtf8(path));
        assertEquals(path, FileUtils.writeUtf8(path, "新"));
        assertEquals("新", FileUtils.readUtf8(path, DataSize.ofBytes(3)));
        assertThrows(SizeLimitExceededException.class, () -> FileUtils.readUtf8(path, DataSize.ofBytes(2)));
        assertThrows(NoSuchFileException.class, () -> FileUtils.readUtf8(directory.resolve("missing")));
    }

    @Test
    void validatesLimitsAndTextBeforeCreatingFiles() {
        Path path = directory.resolve("missing/file");
        assertThrows(NullPointerException.class, () -> FileUtils.readBytes(path, null));
        assertThrows(NullPointerException.class, () -> FileUtils.readUtf8(path, null));
        assertThrows(NullPointerException.class, () -> FileUtils.writeBytes(path, null));
        assertThrows(NullPointerException.class, () -> FileUtils.writeUtf8(path, null));
        assertThrows(NullPointerException.class, () -> FileUtils.appendUtf8(path, null));
        assertThrows(NullPointerException.class, () -> FileUtils.touch(path, null));
        assertFalse(Files.exists(path.getParent()));
    }

    @Test
    void readsAndComparesBinaryFilesAndRejectsMalformedText() throws IOException {
        byte[] data = {0, 1, 2, (byte) 0xFF};
        var left = FileUtils.writeBytes(directory.resolve("a/bytes.bin"), data);
        var right = FileUtils.writeBytes(directory.resolve("b/bytes.bin"), data);
        assertArrayEquals(data, FileUtils.readBytes(left));
        assertArrayEquals(data, FileUtils.readBytes(left, DataSize.ofBytes(4)));
        assertThrows(SizeLimitExceededException.class, () -> FileUtils.readBytes(left, DataSize.ofBytes(3)));
        assertThrows(MalformedInputException.class, () -> FileUtils.readUtf8(left));
        assertTrue(FileUtils.contentEquals(left, right));
        assertFalse(FileUtils.isEmpty(left));
        FileUtils.writeBytes(right, new byte[]{0, 1});
        assertFalse(FileUtils.contentEquals(left, right));
        FileUtils.writeBytes(right, new byte[0]);
        assertTrue(FileUtils.isEmpty(right));
    }

    @Test
    void createsOnlyParentsAndTouchesWithoutTruncating() throws IOException {
        Path file = directory.resolve("a/b/data");
        assertEquals(file, FileUtils.ensureParentDirectory(file));
        assertTrue(FileUtils.isEmpty(file.getParent()));
        assertFalse(Files.exists(file));
        assertEquals(file, FileUtils.touch(file));
        assertTrue(FileUtils.isEmpty(file));
        assertFalse(FileUtils.isEmpty(file.getParent()));
        FileUtils.writeUtf8(file, "contents");
        var time = Instant.parse("2025-01-02T12:00:00Z");
        FileUtils.touch(file, time);
        assertEquals(time, Files.getLastModifiedTime(file).toInstant());
        assertEquals("contents", FileUtils.readUtf8(file));
        assertThrows(IOException.class, () -> FileUtils.touch(file.getParent()));
        assertThrows(IOException.class, () -> FileUtils.ensureParentDirectory(file.resolve("child")));
        assertEquals(Path.of("single"), FileUtils.ensureParentDirectory(Path.of("single")));
    }

    @Test
    void touchRefusesALinkToARegularFileWithoutChangingItsTarget() throws IOException {
        var target = Files.writeString(directory.resolve("regular"), "keep");
        var before = Files.getLastModifiedTime(target);
        var link = directory.resolve("alias");
        try {
            Files.createSymbolicLink(link, target);
        } catch (IOException | UnsupportedOperationException unavailable) {
            assumeTrue(false, "Symbolic links unavailable: " + unavailable);
        }
        assertThrows(IOException.class, () -> FileUtils.touch(link, Instant.EPOCH));
        assertEquals(before, Files.getLastModifiedTime(target));
    }

    @Test
    void copiesCountsAndRemovesAWholeTreeIncludingEmptyDirectories() throws IOException {
        var source = Files.createDirectory(directory.resolve("source"));
        assertEquals(DataSize.ZERO, FileUtils.directorySize(source));
        Files.createDirectories(source.resolve("nested/empty"));
        var text = FileUtils.writeUtf8(source.resolve("nested/文件.txt"), "你好");
        FileUtils.writeBytes(source.resolve("data"), new byte[]{1, 2, 3});
        var copy = directory.resolve("dest/child");
        assertEquals(copy, FileUtils.copyRecursively(source, copy));
        assertTrue(Files.isDirectory(copy.resolve("nested/empty")));
        assertTrue(FileUtils.contentEquals(text, copy.resolve("nested/文件.txt")));
        assertEquals(DataSize.ofBytes(9), FileUtils.directorySize(source));
        assertEquals(FileUtils.directorySize(source), FileUtils.directorySize(copy));
        assertThrows(NotDirectoryException.class, () -> FileUtils.directorySize(text));
        assertTrue(FileUtils.deleteRecursively(copy));
        assertFalse(Files.exists(copy));
        assertFalse(FileUtils.deleteRecursively(copy));
        assertTrue(Files.exists(text));
    }

    @Test
    void deletesNestedSiblingsAfterTheirChildrenAndLeavesNeighboursAlone() throws IOException {
        var tree = Files.createDirectory(directory.resolve("tree"));
        for (String path : new String[]{"a/b/c", "a/d", "e/f", "g", "h/i/j/k"}) {
            var folder = Files.createDirectories(tree.resolve(path));
            Files.createDirectory(folder.resolve("empty"));
            Files.writeString(folder.resolve("file"), path);
        }
        var neighbour = Files.writeString(directory.resolve("tree-backup"), "keep");
        assertTrue(FileUtils.deleteRecursively(tree));
        assertFalse(Files.exists(tree, NOFOLLOW_LINKS));
        assertEquals("keep", Files.readString(neighbour));
    }

    @Test
    void copiesSingleFilesAndRefusesToOverwriteOrRecurseIntoTheCopy() throws IOException {
        Path source = Files.createDirectory(directory.resolve("src"));
        Path file = FileUtils.writeUtf8(source.resolve("a"), "source");
        Path other = FileUtils.copyRecursively(file, directory.resolve("outside/b"));
        assertEquals("source", FileUtils.readUtf8(other));
        FileUtils.writeUtf8(other, "existing");
        assertThrows(FileAlreadyExistsException.class, () -> FileUtils.copyRecursively(file, other));
        assertEquals("existing", FileUtils.readUtf8(other));
        assertThrows(IOException.class, () -> FileUtils.copyRecursively(source, source.resolve("nested/copy")));
        assertFalse(Files.exists(source.resolve("nested")));
        assertThrows(IOException.class, () -> FileUtils.copyRecursively(source, source));
        assertTrue(FileUtils.deleteRecursively(other));
        assertFalse(Files.exists(other));
    }

    @Test
    void copiesBetweenDirectoryAndZipFileSystems(@TempDir Path dest) throws IOException {
        FileUtils.writeUtf8(directory.resolve("nested/item.txt"), "data");
        try (var zip = FileSystems.newFileSystem(dest.resolve("data.zip"), Map.of("create", "true"))) {
            var archive = FileUtils.copyRecursively(directory, zip.getPath("/archive"));
            assertArrayEquals("data".getBytes(UTF_8), FileUtils.readBytes(archive.resolve("nested/item.txt")));
            var unpacked = FileUtils.copyRecursively(archive, dest.resolve("unpacked"));
            assertEquals("data", FileUtils.readUtf8(unpacked.resolve("nested/item.txt")));
            assertEquals(DataSize.ofBytes(4), FileUtils.directorySize(archive));
            assertTrue(FileUtils.deleteRecursively(archive));
            assertFalse(Files.exists(archive));
            assertTrue(Files.exists(unpacked.resolve("nested/item.txt")));
        }
    }

    @Test
    void doesNotFollowDirectoryLinksDuringRecursiveOperations() throws IOException {
        Path external = Files.createDirectory(directory.resolve("external"));
        Path protectedFile = FileUtils.writeUtf8(external.resolve("keep.txt"), "keep");
        Path root = Files.createDirectory(directory.resolve("tree"));
        Path link = root.resolve("link");
        try {
            Files.createSymbolicLink(link, external);
        } catch (IOException | UnsupportedOperationException unavailable) {
            assumeTrue(false, "Symbolic links unavailable: " + unavailable);
        }
        assertTrue(Files.isSymbolicLink(link));
        assertEquals(DataSize.ZERO, FileUtils.directorySize(root));
        assertThrows(IOException.class, () -> FileUtils.isEmpty(link));
        assertThrows(IOException.class, () -> FileUtils.copyRecursively(external, link.resolve("child")));
        assertFalse(Files.exists(external.resolve("child")));
        Path copy = FileUtils.copyRecursively(root, directory.resolve("copy"));
        assertTrue(Files.isSymbolicLink(copy.resolve("link")));
        assertTrue(FileUtils.deleteRecursively(root));
        assertFalse(Files.exists(link, NOFOLLOW_LINKS));
        assertTrue(FileUtils.deleteRecursively(copy));
        assertEquals("keep", FileUtils.readUtf8(protectedFile));
    }

    @Test
    void rejectsDotAndDotDotBeforeDeleting() throws IOException {
        var child = Files.createDirectory(directory.resolve("nested"));
        assertThrows(IllegalArgumentException.class, () -> FileUtils.deleteRecursively(child.resolve(".")));
        assertThrows(IllegalArgumentException.class, () -> FileUtils.deleteRecursively(child.resolve("..")));
        assertTrue(Files.isDirectory(child));
    }

    @Test
    void atomicallyReplacesTextAndBinaryData() throws IOException {
        var path = directory.resolve("data/current");
        assertEquals(path, FileUtils.writeAtomically(path, "配置"));
        assertEquals("配置", FileUtils.readUtf8(path));
        byte[] replacement = {1, 2, 3};
        assertEquals(path, FileUtils.writeAtomically(path, replacement));
        assertArrayEquals(replacement, FileUtils.readBytes(path));
    }
}
