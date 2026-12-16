package io.github.piscescup.pcommon.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PathUtilsTest {
    @Test
    void comparesWholePathComponentsWithoutAccessingFiles() {
        var parent = Path.of("root", "dir");
        assertTrue(PathUtils.isSubPath(parent, parent.resolve("a/b/../c")));
        assertFalse(PathUtils.isSubPath(parent, parent.resolve(".")));
        assertFalse(PathUtils.isSubPath(parent, parent.resolve("../other")));
        assertFalse(PathUtils.isSubPath(parent, Path.of("root", "dir2")));
        Path absolute = parent.toAbsolutePath();
        assertEquals(absolute, PathUtils.commonAncestor(parent, absolute).orElseThrow());
        assertEquals(absolute, PathUtils.commonAncestor(parent.resolve("a/b"), parent.resolve("c")).orElseThrow());
        assertEquals(absolute, PathUtils.commonAncestor(parent.resolve("a"), absolute).orElseThrow());
        if (absolute.getFileSystem().getSeparator().equals("\\")) {
            assertTrue(PathUtils.commonAncestor(Path.of("C:/folder"), Path.of("D:/folder")).isEmpty());
        }
    }

    @Test
    void preservesTheOriginalProviderAndRejectsUnrelatedRoots(@TempDir Path temp) throws IOException {
        try (var zip = FileSystems.newFileSystem(temp.resolve("archive.zip"), Map.of("create", "true"))) {
            var path = zip.getPath("/a.txt");
            assertFalse(PathUtils.isSubPath(temp, path));
            assertTrue(PathUtils.commonAncestor(temp, path).isEmpty());
            assertEquals(zip.getPath("/a.md"), PathUtils.replaceExtension(path, "md"));
            assertEquals(zip.getPath("/"), PathUtils.commonAncestor(path, zip.getPath("/b")).orElseThrow());
        }
    }

    @Test
    void resolvesOnlyNormalizedRelativeEntriesAcrossProviders(@TempDir Path temp) throws IOException {
        var child = Path.of("sub", "data.txt");
        assertEquals(temp.resolve(child), PathUtils.resolveRelative(temp, child));
        for (var entry : List.of(temp, Path.of(""), Path.of("."), Path.of("../file"), Path.of("sub/../file"))) {
            assertThrows(IllegalArgumentException.class, () -> PathUtils.resolveRelative(temp, entry));
        }
        try (var zip = FileSystems.newFileSystem(temp.resolve("mapping.zip"), Map.of("create", "true"))) {
            var root = zip.getPath("/");
            var relative = zip.getPath("sub/data.txt");
            assertEquals(root.resolve(relative), PathUtils.resolveRelative(root, child));
            assertEquals(temp.resolve(child), PathUtils.resolveRelative(temp, relative));
            if (temp.getFileSystem().getSeparator().equals("\\")) {
                assertThrows(IOException.class, () -> PathUtils.resolveRelative(temp, zip.getPath("a:b")));
                assertThrows(IOException.class, () -> PathUtils.resolveRelative(temp, zip.getPath("a?b")));
            } else {
                assertThrows(IOException.class, () -> PathUtils.resolveRelative(root, Path.of("a\\b")));
            }
        }
    }

    @Test
    void preservesDirectoriesAndInsertsSuffixBeforeTheLastExtension() {
        var file = Path.of("a.b", "archive.tar.gz");
        assertEquals(Path.of("a.b", "archive.tar.bak"), PathUtils.replaceExtension(file, ".bak"));
        assertEquals(Path.of("a.b", "archive.tar-1.gz"), PathUtils.appendSuffix(file, "-1"));
        assertEquals(Path.of(".env-backup"), PathUtils.appendSuffix(Path.of(".env"), "-backup"));
        assertEquals(Path.of("notes.txt"), PathUtils.resolveSibling(Path.of("file"), "notes.txt"));
        assertEquals(Path.of("a.b", "x"), PathUtils.resolveSibling(file, "x"));
    }

    @Test
    void rejectsInvalidSiblingNamesAndRootPaths() {
        for (String name : List.of("", ".", "..", "sub/name", "sub\\name", "../new", "/other", "other/", "other\\")) {
            assertThrows(IllegalArgumentException.class, () -> PathUtils.resolveSibling(Path.of("file"), name));
        }
        var root = Path.of("").toAbsolutePath().getRoot();
        for (Path path : List.of(root, Path.of(""), Path.of("."), Path.of(".."))) {
            assertThrows(IllegalArgumentException.class, () -> PathUtils.replaceExtension(path, "txt"));
        }
        assertThrows(IllegalArgumentException.class, () -> PathUtils.appendSuffix(Path.of("test"), "/x"));
        assertThrows(NullPointerException.class, () -> PathUtils.appendSuffix(Path.of("test"), null));
    }

    @Test
    void exposesTheConfiguredDirectories() {
        assertEquals(Path.of(System.getProperty("user.home")), PathUtils.homeDirectory());
        assertEquals(Path.of(System.getProperty("java.io.tmpdir")), PathUtils.tempDirectory());
        assertEquals(Path.of("").toAbsolutePath().normalize(), PathUtils.workingDirectory());
    }
}
