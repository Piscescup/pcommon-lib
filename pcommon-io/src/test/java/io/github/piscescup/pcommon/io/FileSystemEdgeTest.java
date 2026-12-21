package io.github.piscescup.pcommon.io;

import io.github.piscescup.pcommon.io.support.FaultFileSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.*;
import java.nio.file.attribute.FileAttribute;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FileSystemEdgeTest {
    @TempDir
    Path directory;

    @Test
    void aNameThatResolvesToTheVolumeRootIsRejectedBeforeDeletion() throws IOException {
        var alias = Files.writeString(directory.resolve("mount"), "keep");
        var fs = new FaultFileSystem(directory) {
            @Override
            protected Path absolutePath(Path path) {
                return unwrap(path).equals(alias) ? wrap(alias.getRoot()) : super.absolutePath(path);
            }

            @Override
            public void delete(Path path) {
                fail("no deletion should be attempted");
            }
        };
        assertThrows(IllegalArgumentException.class, () -> FileUtils.deleteRecursively(fs.wrap(alias)));
        assertEquals("keep", Files.readString(alias));
    }

    @Test
    void losingAllDestinationAncestorsDoesNotAttemptToCopyTheSource() throws IOException {
        var source = Files.createDirectory(directory.resolve("source"));
        var original = Files.writeString(source.resolve("item"), "keep");
        var target = directory.resolve("offline/copy");
        var fs = new FaultFileSystem(directory) {
            boolean checkedRoot;

            @Override
            public void checkAccess(Path path, AccessMode... modes) throws IOException {
                if (unwrap(path).equals(directory.getRoot())) checkedRoot = true;
                throw new NoSuchFileException(path.toString());
            }

            @Override
            public void createDirectory(Path path, FileAttribute<?>... attrs) throws IOException {
                assertTrue(checkedRoot);
                assertEquals(target.getParent(), unwrap(path));
                throw new NoSuchFileException(path.toString());
            }
        };
        assertThrows(FileSystemException.class, () -> FileUtils.copyRecursively(fs.wrap(source), fs.wrap(target)));
        assertTrue(fs.checkedRoot);
        assertTrue(Files.notExists(target.getParent()));
        assertEquals("keep", Files.readString(original));
    }

    @Test
    void rejectsANormalizedParentAliasBeforeCreatingMissingDirectories() throws IOException {
        var source = Files.createDirectory(directory.resolve("source"));
        var alias = Files.createDirectory(directory.resolve("alias"));
        var missing = directory.resolve("missing");
        var target = missing.resolve("../alias/copy");
        var fs = new FaultFileSystem(directory) {
            @Override
            public void checkAccess(Path path, AccessMode... modes) throws IOException {
                if (unwrap(path).startsWith(missing)) throw new NoSuchFileException(path.toString());
                super.checkAccess(path, modes);
            }

            @Override
            protected Path realPath(Path path, LinkOption... options) throws IOException {
                return unwrap(path).equals(alias) ? wrap(source.toRealPath()) : super.realPath(path, options);
            }
        };
        assertThrows(FileSystemException.class, () -> FileUtils.copyRecursively(fs.wrap(source), fs.wrap(target)));
        assertTrue(Files.notExists(missing));
        assertTrue(Files.notExists(alias.resolve("copy")));
    }

    @Test
    void anExistingParentUsesItsRealPathEvenIfNormalizationWouldPointInsideTheSource() throws IOException {
        var source = Files.createDirectory(directory.resolve("source"));
        Files.writeString(source.resolve("item"), "keep");
        var alias = Files.createDirectory(directory.resolve("alias"));
        var bridge = Files.createDirectory(directory.resolve("bridge"));
        var target = bridge.resolve("../alias/copy");
        var fs = new FaultFileSystem(directory) {
            @Override
            protected Path realPath(Path path, LinkOption... options) throws IOException {
                // A link followed by ".." need not resolve to the link's lexical parent.
                return unwrap(path).equals(alias) ? wrap(source.toRealPath()) : super.realPath(path, options);
            }
        };
        FileUtils.copyRecursively(fs.wrap(source), fs.wrap(target));
        assertEquals("keep", Files.readString(target.resolve("item")));
        assertTrue(Files.notExists(source.resolve("copy")));
    }

    @Test
    void checksTheActualParentAgainAfterItIsCreated() throws IOException {
        var source = Files.createDirectory(directory.resolve("source"));
        var parent = directory.resolve("parent");
        var target = parent.resolve("copy");
        var fs = new FaultFileSystem(directory) {
            @Override
            protected Path realPath(Path path, LinkOption... options) throws IOException {
                if (unwrap(path).equals(parent) && Files.exists(parent)) return wrap(source.toRealPath());
                return super.realPath(path, options);
            }
        };
        assertThrows(FileSystemException.class, () -> FileUtils.copyRecursively(fs.wrap(source), fs.wrap(target)));
        assertTrue(Files.notExists(target));
    }

    @Test
    void touchPropagatesAnExistingDirectoryCollisionInsteadOfUpdatingItsTimestamp() throws IOException {
        var folder = Files.createDirectory(directory.resolve("folder"));
        var before = Files.getLastModifiedTime(folder);
        var collision = new FileAlreadyExistsException(folder.toString());
        var fs = new FaultFileSystem(directory) {
            @Override
            public SeekableByteChannel newByteChannel(Path path, Set<? extends OpenOption> options,
                                                      FileAttribute<?>... attrs) throws IOException {
                if (unwrap(path).equals(folder)) throw collision;
                return super.newByteChannel(path, options, attrs);
            }
        };
        assertSame(collision, assertThrows(FileAlreadyExistsException.class,
            () -> FileUtils.touch(fs.wrap(folder), before.toInstant().minusSeconds(3600))));
        assertEquals(before, Files.getLastModifiedTime(folder));
    }

    @Test
    void translatingASingleComponentMustNeitherSplitNorRenameIt() throws IOException {
        var fs = new FaultFileSystem(directory) {
            @Override
            protected Path parse(String first, String... more) {
                return switch (first) {
                    case "split+name" -> super.parse("split", "name");
                    case "normalized" -> super.parse("NORMALIZED");
                    case "absolute" -> wrap(directory.getRoot());
                    default -> super.parse(first, more);
                };
            }
        };
        var target = fs.wrap(directory);
        for (var name : Set.of("split+name", "normalized", "absolute")) {
            var error = assertThrows(IOException.class, () -> PathUtils.resolveRelative(target, Path.of("sub", name)));
            assertTrue(error.getMessage().contains(name));
        }
        assertEquals(fs.wrap(directory.resolve("sub/file")), PathUtils.resolveRelative(target, Path.of("sub/file")));
    }
}
