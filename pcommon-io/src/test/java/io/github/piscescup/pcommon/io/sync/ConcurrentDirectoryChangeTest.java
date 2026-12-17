package io.github.piscescup.pcommon.io.sync;

import io.github.piscescup.pcommon.io.support.FaultFileSystem;
import io.github.piscescup.pcommon.io.watch.SnapshotMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.*;

class ConcurrentDirectoryChangeTest {
    @TempDir
    Path directory;
    Path source;
    Path target;

    @BeforeEach
    void createTrees() throws IOException {
        source = Files.createDirectory(directory.resolve("source")).toRealPath();
        target = Files.createDirectory(directory.resolve("target")).toRealPath();
    }

    @FunctionalInterface
    private interface Change {
        void run() throws IOException;
    }

    // Closing the target root's listing marks the end of scanning. Make the change at this
    // boundary so the test needs neither sleeps nor a race against the synchronizer.
    private final class ChangingTarget extends FaultFileSystem {
        private final Change change;
        private boolean scanned;
        private Path replacement;

        ChangingTarget(Change change) {
            super(target);
            this.change = change;
        }

        @Override
        public DirectoryStream<Path> newDirectoryStream(Path dir, DirectoryStream.Filter<? super Path> filter)
            throws IOException {
            var stream = super.newDirectoryStream(dir, filter);
            if (!unwrap(dir).equals(target)) return stream;
            return new DirectoryStream<>() {
                @Override
                public Iterator<Path> iterator() {
                    return stream.iterator();
                }

                @Override
                public void close() throws IOException {
                    stream.close();
                    if (!scanned) {
                        scanned = true;
                        change.run();
                    }
                }
            };
        }

        @Override
        protected Path realPath(Path path, LinkOption... options) throws IOException {
            if (scanned && replacement != null && unwrap(path).equals(target)) return wrap(replacement);
            return super.realPath(path, options);
        }

        SyncResult synchronize() throws IOException {
            var options = SyncOptions.builder().snapshotMode(SnapshotMode.METADATA).deleteExtraneous(true).build();
            return DirectorySynchronizer.sync(source, wrap(target), options);
        }
    }

    @Test
    void aNewDestinationCreatedAfterScanningIsNeverOverwritten() throws IOException {
        Files.writeString(source.resolve("item"), "incoming");
        Path item = target.resolve("item");
        var fs = new ChangingTarget(() -> Files.writeString(item, "concurrent edit"));
        assertThrows(FileAlreadyExistsException.class, fs::synchronize);
        assertEquals("concurrent edit", Files.readString(item));
    }

    @Test
    void changedDestinationMetadataPreventsReplacement() throws IOException {
        Files.writeString(source.resolve("item"), "incoming");
        var item = Files.writeString(target.resolve("item"), "old");
        var fs = new ChangingTarget(() -> Files.writeString(item, "edited during sync"));
        var failure = assertThrows(FileSystemException.class, fs::synchronize);
        assertEquals("Destination changed during synchronization", failure.getReason());
        assertEquals("edited during sync", Files.readString(item));
    }

    @Test
    void aDirectoryReplacedByAFileCannotBeDeletedAsAnObsoleteDirectory() throws IOException {
        var item = Files.createDirectory(target.resolve("obsolete"));
        var fs = new ChangingTarget(() -> {
            Files.delete(item);
            Files.writeString(item, "keep");
        });
        var failure = assertThrows(FileSystemException.class, fs::synchronize);
        assertEquals("Destination changed during synchronization", failure.getReason());
        assertEquals("keep", Files.readString(item));
    }

    @Test
    void aDirectoryCannotBeCopiedInPlaceOfTheScannedSourceFile() throws IOException {
        var item = Files.writeString(source.resolve("item"), "source");
        var fs = new ChangingTarget(() -> {
            Files.move(item, source.resolve("saved"));
            Files.createDirectory(item);
        });
        var failure = assertThrows(FileSystemException.class, fs::synchronize);
        assertEquals("Source file type changed", failure.getReason());
        assertTrue(Files.notExists(target.resolve("item")));
        assertEquals("source", Files.readString(source.resolve("saved")));
    }

    @Test
    void aRedirectedParentStopsTheCopyBeforeOpeningTheDestination() throws IOException {
        Files.writeString(source.resolve("item"), "incoming");
        var redirected = Files.createDirectory(directory.resolve("other")).toRealPath();
        var fs = new ChangingTarget(() -> {
        });
        fs.replacement = redirected;
        var failure = assertThrows(FileSystemException.class, fs::synchronize);
        assertEquals("Destination parent changed", failure.getReason());
        assertTrue(Files.notExists(target.resolve("item")));
        assertTrue(Files.notExists(redirected.resolve("item")));
    }

    @Test
    void aMissingVolumeHasNoExistingAncestorToUseAsADestination() {
        var disconnected = new FaultFileSystem(directory) {
            @Override
            public <A extends BasicFileAttributes> A readAttributes(Path path, Class<A> type, LinkOption... options)
                throws IOException {
                throw new NoSuchFileException(path.toString());
            }

            @Override
            public void checkAccess(Path path, AccessMode... modes) throws IOException {
                throw new NoSuchFileException(path.toString());
            }
        };
        var failure = assertThrows(NoSuchFileException.class, () ->
            DirectorySynchronizer.sync(source, disconnected.wrap(target.resolve("backup"))));
        assertEquals(target.getRoot().toString(), failure.getFile());
        assertTrue(Files.notExists(target.resolve("backup")));
    }
}
