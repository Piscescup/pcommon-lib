package io.github.piscescup.pcommon.io.sync;

import io.github.piscescup.pcommon.io.file.FileChecksums;
import io.github.piscescup.pcommon.io.size.DataSize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class FilteredSyncTest {
    @TempDir
    Path temp;

    @Test
    void previewsAndAppliesOneSelectionOnBothSidesPreservingExcludedParents() throws IOException {
        Path source = Files.createDirectory(temp.resolve("source"));
        Path target = Files.createDirectory(temp.resolve("target"));
        Files.writeString(Files.createDirectories(source.resolve("a/b")).resolve("add.txt"), "add");
        Files.writeString(source.resolve("a/b/skip.tmp"), "excluded");
        Files.writeString(source.resolve("same.txt"), "unchanged");
        Files.writeString(target.resolve("same.txt"), "unchanged");
        Files.writeString(target.resolve("lost.txt"), "remove");
        Files.writeString(Files.createDirectories(target.resolve("other/sub")).resolve("keep.tmp"), "survive");
        Files.writeString(target.resolve("other/sub/lost.txt"), "remove");
        Files.writeString(Files.createDirectories(target.resolve("cache")).resolve("cached.txt"), "cached");

        var options = SyncOptions.builder().deleteExtraneous(true);
        var seen = new HashSet<Path>();
        Predicate<Path> include = relative -> {
            assertTrue(seen.add(relative));
            assertFalse(relative.isAbsolute());
            return !relative.startsWith("cache") && !relative.toString().endsWith(".tmp");
        };
        var preview = DirectorySynchronizer.sync(source, target, options.dryRun(true).build(), include);
        assertEquals(Set.of(Path.of("lost.txt"), Path.of("other/sub/lost.txt")), preview.changes().deleted());
        assertEquals(Set.of(Path.of("a"), Path.of("a/b"), Path.of("a/b/add.txt")), preview.changes().created());
        assertTrue(Files.notExists(target.resolve("a")));
        seen.clear();
        var result = DirectorySynchronizer.sync(source, target, options.dryRun(false).build(), include);
        assertEquals(preview.changes(), result.changes());
        assertEquals("add", Files.readString(target.resolve("a/b/add.txt")));
        assertEquals("survive", Files.readString(target.resolve("other/sub/keep.tmp")));
        assertEquals("cached", Files.readString(target.resolve("cache/cached.txt")));
        assertTrue(Files.notExists(target.resolve("a/b/skip.tmp")));
        assertTrue(Files.notExists(target.resolve("lost.txt")));
        assertEquals(DataSize.ofBytes(3), result.bytesCopied());
    }

    @Test
    void admitsFileOnlyPredicatesWithoutRemovingUnselectedDirectories() throws IOException {
        Path source = Files.createDirectory(temp.resolve("source"));
        Path target = temp.resolve("target");
        Path text = Files.writeString(Files.createDirectories(source.resolve("a/b")).resolve("x.txt"), "text");
        Files.writeString(source.resolve("a/b/y.log"), "log");
        var options = SyncOptions.builder().deleteExtraneous(true).build();
        Predicate<Path> include = path -> path.toString().endsWith(".txt");
        DirectorySynchronizer.sync(source, target, options, include);
        assertEquals("text", Files.readString(target.resolve("a/b/x.txt")));
        assertTrue(Files.notExists(target.resolve("a/b/y.log")));
        Files.delete(text);
        DirectorySynchronizer.sync(source, target, options, include);
        assertTrue(Files.isDirectory(target.resolve("a/b")));
        assertTrue(Files.notExists(target.resolve("a/b/x.txt")));
        assertThrows(NullPointerException.class, () -> DirectorySynchronizer.sync(source, target, options, null));
    }

    @Test
    void preservesUnselectedExistingParentsOnBothSidesOfAFilteredMirror() throws IOException {
        Path source = Files.createDirectory(temp.resolve("source"));
        Path target = Files.createDirectory(temp.resolve("target"));
        Files.writeString(Files.createDirectory(source.resolve("shared")).resolve("keep.txt"), "source");
        Files.createDirectory(target.resolve("shared"));
        Files.writeString(Files.createDirectory(target.resolve("extra")).resolve("old.txt"), "old");
        var options = SyncOptions.builder().deleteExtraneous(true).build();
        Predicate<Path> selected = relative -> relative.toString().endsWith(".txt");
        var result = DirectorySynchronizer.sync(source, target, options, selected);
        assertEquals(Set.of(Path.of("shared/keep.txt")), result.changes().created());
        assertEquals(Set.of(Path.of("extra/old.txt")), result.changes().deleted());
        assertEquals("source", Files.readString(target.resolve("shared/keep.txt")));
        assertTrue(Files.isDirectory(target.resolve("extra")));
        assertTrue(Files.notExists(target.resolve("extra/old.txt")));
        assertFalse(DirectorySynchronizer.sync(source, target, options, selected).changes().hasChanges());
    }

    @Test
    void verifiesDecodedBytesAndDistinguishesInvalidHexFromMismatches() throws IOException {
        var file = Files.writeString(temp.resolve("hello"), "hello");
        String hash = FileChecksums.sha256(file);
        assertTrue(FileChecksums.verify(file, "SHA-256", hash.toUpperCase(java.util.Locale.ROOT)));
        assertFalse(FileChecksums.verify(file, "SHA-256", "00"));
        assertFalse(FileChecksums.verify(file, "SHA-256", "00".repeat(32)));
        assertThrows(IllegalArgumentException.class, () -> FileChecksums.verify(file, "SHA-256", "1"));
        assertThrows(IllegalArgumentException.class, () -> FileChecksums.verify(file, "unavailable", "00"));
        assertThrows(IOException.class, () -> FileChecksums.verify(temp, "SHA-256", hash));
    }

    @Test
    void identifiesAnExcludedFileBlockingARequiredParentDuringPreview() throws IOException {
        var source = Files.createDirectory(temp.resolve("source"));
        var target = Files.createDirectory(temp.resolve("target"));
        Files.writeString(Files.createDirectory(source.resolve("item")).resolve("data.txt"), "source");
        var blocker = Files.writeString(target.resolve("item"), "protected");
        var options = SyncOptions.builder().dryRun(true).deleteExtraneous(true).build();
        assertThrows(IOException.class, () -> DirectorySynchronizer.sync(source, target, options,
            path -> path.toString().endsWith(".txt")));
        assertEquals("protected", Files.readString(blocker));
    }
}
