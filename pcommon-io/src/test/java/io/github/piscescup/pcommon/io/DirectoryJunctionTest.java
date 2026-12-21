package io.github.piscescup.pcommon.io;

import io.github.piscescup.pcommon.io.file.FileInfo;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.sync.DirectorySynchronizer;
import io.github.piscescup.pcommon.io.sync.SyncOptions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@EnabledOnOs(OS.WINDOWS)
class DirectoryJunctionTest {
    @TempDir
    Path root;
    Path tree;
    Path link;
    Path outside;
    Path data;

    @BeforeEach
    void createJunction() throws Exception {
        tree = Files.createDirectory(root.resolve("tree"));
        link = tree.resolve("link");
        outside = Files.createDirectory(root.resolve("outside"));
        data = Files.writeString(outside.resolve("data"), "keep");

        // Java has no junction creation API. Both names are fixed and local to this fixture.
        var process = new ProcessBuilder("cmd.exe", "/d", "/c", "mklink", "/J", "tree\\link", "outside")
            .directory(root.toFile()).redirectErrorStream(true).start();
        String output = process.inputReader().readAllAsString();
        assumeTrue(process.waitFor() == 0, () -> "Junctions unavailable: " + output);
        assertTrue(Files.isSameFile(link, outside));
    }

    @AfterEach
    void detachJunctionBeforeTempDirectoryCleanup() throws IOException {
        if (link != null) Files.deleteIfExists(link);
    }

    @Test
    void junctionAncestorsAreResolvedBeforeTestingForOverlappingTrees() throws IOException {
        var inside = link.resolve("nested/backup");
        assertThrows(IOException.class, () -> DirectorySynchronizer.sync(outside, inside));
        assertThrows(IOException.class, () -> FileUtils.copyRecursively(outside, inside));
        var indirect = tree.resolve("missing/../link/backup");
        assertThrows(IOException.class, () -> FileUtils.copyRecursively(outside, indirect));
        assertFalse(Files.exists(tree.resolve("missing")));
        assertFalse(Files.exists(outside.resolve("backup")));
        assertFalse(Files.exists(outside.resolve("nested")));
        assertEquals("keep", Files.readString(data));
    }

    @Test
    void queriesReportTheEntryAsSpecialWithoutEnteringIt() throws IOException {
        var info = FileInfo.read(link);
        assertFalse(info.directory());
        assertFalse(info.regularFile());
        assertEquals(List.of(info), FileQuery.from(tree).recursive().list());
        assertThrows(IOException.class, () -> FileQuery.from(link).list());
    }

    @Test
    void sizesAndCopiesDoNotVisitTheTarget() throws IOException {
        assertEquals(DataSize.ZERO, FileUtils.directorySize(tree));
        assertThrows(IOException.class, () -> FileUtils.directorySize(link));
        assertThrows(IOException.class, () -> FileUtils.isEmpty(link));
        var copy = root.resolve("copy");
        assertThrows(IOException.class, () -> FileUtils.copyRecursively(tree, copy));
        assertFalse(Files.exists(copy.resolve("link"), NOFOLLOW_LINKS));
    }

    @Test
    void deletingTheTreeRemovesOnlyTheJunction() throws IOException {
        assertTrue(FileUtils.deleteRecursively(tree));
        assertFalse(Files.exists(tree, NOFOLLOW_LINKS));
        assertEquals("keep", Files.readString(data));
    }

    @Test
    void deletingTheJunctionItselfKeepsTheTargetIntact() throws IOException {
        assertTrue(FileUtils.deleteRecursively(link));
        assertFalse(Files.exists(link, NOFOLLOW_LINKS));
        assertEquals("keep", Files.readString(data));
    }

    @Test
    void canRemoveADanglingJunction() throws IOException {
        Files.delete(data);
        Files.delete(outside);
        assertEquals(DataSize.ZERO, FileUtils.directorySize(tree));
        assertTrue(FileUtils.deleteRecursively(tree));
        assertFalse(Files.exists(tree, NOFOLLOW_LINKS));
    }

    @Test
    void synchronizationRejectsJunctionsInEitherTreeAndAtEitherRoot() throws IOException {
        var other = Files.createDirectory(root.resolve("other"));
        var preview = SyncOptions.builder().dryRun(true).deleteExtraneous(true).build();
        for (var path : List.of(tree, link)) {
            assertThrows(IOException.class, () -> DirectorySynchronizer.sync(other, path, preview));
            assertThrows(IOException.class, () -> DirectorySynchronizer.sync(path, other, preview));
            assertThrows(IOException.class, () -> DirectorySynchronizer.sync(other, path));
            assertThrows(IOException.class, () -> DirectorySynchronizer.sync(path, other));
        }
        assertTrue(FileUtils.isEmpty(other));
        assertEquals("keep", Files.readString(data));
    }
}
