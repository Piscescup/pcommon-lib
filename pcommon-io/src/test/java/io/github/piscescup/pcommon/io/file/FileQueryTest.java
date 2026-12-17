package io.github.piscescup.pcommon.io.file;

import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.lang.range.Range;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class FileQueryTest {
    @TempDir
    Path directory;

    @Test
    void aFailingDownstreamActionClosesTheTraversalAndLeavesTheQueryReusable() throws IOException {
        var child = Files.createDirectory(directory.resolve("sub"));
        Files.createFile(child.resolve("file"));
        Files.createFile(child.resolve("another"));
        var query = FileQuery.from(directory).recursive().filesOnly();
        var failure = new IllegalStateException("downstream");
        try (var entries = query.stream()) {
            var iterator = entries.spliterator();
            assertNull(iterator.trySplit());
            assertSame(failure, assertThrows(IllegalStateException.class, () ->
                iterator.tryAdvance(info -> {
                    throw failure;
                })));
            assertFalse(iterator.tryAdvance(info -> fail("traversal should have closed")));
        }
        assertEquals(2, query.list().size());
    }

    @Test
    void checksTheRootWhenEvaluatedAndExcludesItFromResults() throws IOException {
        Path folder = directory.resolve("new");
        var query = FileQuery.from(folder);
        assertThrows(NoSuchFileException.class, query::list);
        Files.createDirectory(folder);
        assertTrue(query.list().isEmpty());
        Path file = Files.createFile(folder.resolve("item"));
        assertEquals(List.of(FileInfo.read(file)), query.list());
        assertThrows(NotDirectoryException.class, () -> FileQuery.from(file).list());
        assertThrows(NotDirectoryException.class, () -> FileQuery.from(file).maxDepth(0).list());
    }

    @Test
    void distinguishesFilterConditionsFromTraversalDepth() throws IOException {
        Path sub = Files.createDirectory(directory.resolve("sub"));
        Path nested = Files.createDirectory(sub.resolve("nested"));
        Path a = Files.createFile(directory.resolve("a.txt"));
        Path b = Files.createFile(sub.resolve("b.txt"));
        Path c = Files.createFile(nested.resolve("c.txt"));
        var query = FileQuery.from(directory);
        assertEquals(Set.of(sub, a), paths(query));
        assertEquals(Set.of(), paths(query.maxDepth(0)));
        assertEquals(Set.of(a, b), paths(query.maxDepth(2).filesOnly()));
        assertEquals(Set.of(a, b, c), paths(query.recursive().filterName(n -> n.endsWith(".txt"))));
        assertEquals(Set.of(sub, nested), paths(query.recursive().directoriesOnly()));
        assertEquals(Set.of(a), paths(query.recursive().maxDepth(1).filesOnly()));
        assertEquals(Set.of(sub, a), paths(query));
    }

    @Test
    void skipsExcludedSubtreesButRetainsRegularFilesWithTheSameName() throws IOException {
        var target = FileUtils.writeUtf8(directory.resolve("a/target/skip.java"), "1");
        var nested = FileUtils.writeUtf8(directory.resolve("a/b/.git/skip.java"), "2");
        var keep = FileUtils.writeUtf8(directory.resolve("a/keep.java"), "3");
        var regular = Files.createFile(directory.resolve("target"));
        String[] excluded = {"target"};
        var all = FileQuery.from(directory).recursive();
        var filtered = all.excludeDirectory(excluded).excludeDirectory(".git", ".git");
        excluded[0] = "other";
        assertEquals(Set.of(keep, regular), paths(filtered.filesOnly()));
        assertEquals(Set.of(directory.resolve("a"), directory.resolve("a/b")), paths(filtered.directoriesOnly()));
        assertEquals(Set.of(target, nested, keep), paths(all.extension("java")));
    }

    @Test
    void comparesFinalExtensionsAndFullNamesCaseSensitively() throws IOException {
        var java = Files.createFile(directory.resolve("Main.java"));
        var hidden = Files.createFile(directory.resolve(".env"));
        var upper = Files.createFile(directory.resolve("Other.JAVA"));
        var query = FileQuery.from(directory);
        assertEquals(Set.of(java), paths(query.extension(".java")));
        assertEquals(Set.of(upper), paths(query.extension("JAVA")));
        assertEquals(Set.of(hidden), paths(query.extension("")));
        assertEquals(Set.of(java), paths(query.filterName("Main.java"::equals)));
        assertEquals(Set.of(), paths(query.filter(info -> info.name().startsWith("x"))));
    }

    @Test
    void sortsBySizeThenPathAndHonorsOpenAndClosedBounds() throws IOException {
        Path a = FileUtils.writeUtf8(directory.resolve("a"), "xx");
        Path b = FileUtils.writeUtf8(directory.resolve("b"), "yy");
        Path c = FileUtils.writeUtf8(directory.resolve("c"), "中");
        Path d = FileUtils.touch(directory.resolve("d"));
        var query = FileQuery.from(directory).filesOnly();
        var two = DataSize.ofBytes(2);
        assertEquals(Set.of(c), paths(query.largerThan(two)));
        assertEquals(Set.of(d), paths(query.smallerThan(two)));
        assertEquals(Set.of(a, b), paths(query.sizeBetween(Range.closedOpen(two, DataSize.ofBytes(3)))));
        assertEquals(Set.of(), paths(query.sizeBetween(Range.empty())));
        var sorted = query.sortedBySizeDescending().list();
        assertEquals(List.of(c, a, b, d), sorted.stream().map(FileInfo::path).toList());
        assertThrows(UnsupportedOperationException.class, sorted::clear);
        var names = query.sortedBySizeDescending().sorted(Comparator.comparing(FileInfo::name)).list();
        assertEquals(List.of("a", "b", "c", "d"), names.stream().map(FileInfo::name).toList());
    }

    @Test
    void usesAnInclusiveClockWindowAndRejectsFutureTimestamps() throws IOException {
        var end = Instant.parse("2026-01-02T12:00:00Z");
        var start = end.minus(Duration.ofDays(1));
        var clock = Clock.fixed(end, ZoneOffset.UTC);
        var lower = FileUtils.touch(directory.resolve("lower"), start);
        var upper = FileUtils.touch(directory.resolve("upper"), end);
        FileUtils.touch(directory.resolve("before"), start.minusSeconds(2));
        FileUtils.touch(directory.resolve("future"), end.plusSeconds(2));
        var query = FileQuery.from(directory);
        assertEquals(Set.of(lower, upper), paths(query.modifiedWithin(Duration.ofDays(1), clock)));
        assertEquals(Set.of(upper), paths(query.modifiedWithin(Duration.ZERO, clock)));
        assertEquals(Set.of(lower), paths(query.modifiedBetween(Range.closedOpen(start, end))));
        assertEquals(Set.of(), paths(query.modifiedBetween(Range.empty())));
        assertTrue(FileQuery.from(Files.createDirectory(directory.resolve("empty")))
            .modifiedWithin(Duration.ofHours(1)).list().isEmpty());
    }

    @Test
    void opensChildrenLazilyAndClosesOnEarlyTermination() throws IOException {
        Path child = Files.createDirectory(directory.resolve("child"));
        Files.createFile(child.resolve("file"));
        var visited = new AtomicInteger();
        var query = FileQuery.from(directory).recursive().filter(info -> {
            visited.incrementAndGet();
            return true;
        });
        try (var entries = query.stream()) {
            assertEquals(0, visited.get());
            assertFalse(entries.isParallel());
            assertEquals(child, entries.findFirst().orElseThrow().path());
            assertEquals(1, visited.get());
        }
        assertTrue(FileUtils.deleteRecursively(child));
        assertTrue(query.list().isEmpty());
    }

    @Test
    void reportsTraversalFailuresInTheFormExpectedByEachTerminalOperation() throws IOException {
        Path child = Files.createDirectory(directory.resolve("child"));
        var query = FileQuery.from(directory).recursive();
        try (var entries = query.stream()) {
            var iterator = entries.iterator();
            assertEquals(child, iterator.next().path());
            Files.delete(child);
            var failure = assertThrows(UncheckedIOException.class, iterator::hasNext);
            assertInstanceOf(NoSuchFileException.class, failure.getCause());
        }
        Files.createDirectory(child);
        assertThrows(NoSuchFileException.class, () -> query.forEach(info -> Files.delete(info.path())));
        var failure = new IOException("metadata");
        Files.createDirectory(child);
        assertSame(failure, assertThrows(IOException.class, () -> query.filter(info -> {
            throw new UncheckedIOException(failure);
        }).list()));
    }

    @Test
    void processesCheckedCallbacksInOrderAndPropagatesTheOriginalFailure() throws IOException {
        Files.createFile(directory.resolve("b"));
        Files.createFile(directory.resolve("a"));
        var names = new ArrayList<String>();
        var query = FileQuery.from(directory).sorted(Comparator.comparing(FileInfo::name));
        query.forEach(info -> names.add(info.name()));
        assertEquals(List.of("a", "b"), names);
        var failure = new IOException("processing");
        assertSame(failure, assertThrows(IOException.class, () -> query.forEach(info -> {
            throw failure;
        })));
        var runtime = new IllegalStateException("predicate");
        assertSame(runtime, assertThrows(IllegalStateException.class, () -> query.filter(info -> {
            throw runtime;
        }).list()));
        assertEquals(2, query.list().size());
    }

    @Test
    void returnsLinkMetadataWithoutFollowingDirectoryLinks() throws IOException {
        Path sub = Files.createDirectory(directory.resolve("real"));
        Path file = Files.createFile(sub.resolve("file"));
        Path link = directory.resolve("alias");
        createLink(link, sub);
        var query = FileQuery.from(directory).recursive();
        assertEquals(Set.of(sub, file, link), paths(query));
        assertEquals(Set.of(file), paths(query.filesOnly()));
        assertEquals(Set.of(sub), paths(query.directoriesOnly()));
        assertTrue(FileInfo.read(link).symbolicLink());
        assertThrows(NotDirectoryException.class, () -> FileQuery.from(link).list());
    }

    @Test
    void rechecksADirectoryAfterAVisitorReplacesItWithALink(@TempDir Path outside) throws IOException {
        Files.createFile(outside.resolve("external.txt"));
        Path child = Files.createDirectory(directory.resolve("child"));
        Path replacement = outside.resolve("replacement");
        createLink(replacement, outside);
        var query = FileQuery.from(directory).recursive().filesOnly();
        assertThrows(NotDirectoryException.class, () -> query.visit(path -> {
            if (path.equals(child)) {
                Files.delete(path);
                Files.move(replacement, path);
            }
        }, _ -> fail("Visited a link target")));
    }

    @Test
    void rejectsALinkSubstitutedBeforeDescending(@TempDir Path outside) throws IOException {
        Files.createFile(outside.resolve("external.txt"));
        Path child = Files.createDirectory(directory.resolve("child"));
        try (var entries = FileQuery.from(directory).recursive().stream()) {
            var iterator = entries.iterator();
            assertEquals(child, iterator.next().path());
            Files.delete(child);
            createLink(child, outside);
            var failure = assertThrows(UncheckedIOException.class, iterator::hasNext);
            assertInstanceOf(NotDirectoryException.class, failure.getCause());
        }
    }

    private static void createLink(Path link, Path target) {
        try {
            Files.createSymbolicLink(link, target);
        } catch (IOException | UnsupportedOperationException unavailable) {
            assumeTrue(false, "Symbolic links unavailable: " + unavailable);
        }
    }

    @Test
    void rejectsInvalidFiltersBeforeOpeningTheDirectory() {
        var query = FileQuery.from(directory.resolve("missing"));
        assertThrows(NullPointerException.class, () -> FileQuery.from(null));
        assertThrows(IllegalArgumentException.class, () -> query.maxDepth(-1));
        assertThrows(IllegalArgumentException.class, () -> query.modifiedWithin(Duration.ofNanos(-1)));
        assertThrows(NullPointerException.class, () -> query.modifiedWithin(Duration.ZERO, null));
        assertThrows(NullPointerException.class, () -> query.filter(null));
        assertThrows(NullPointerException.class, () -> query.filterName(null));
        assertThrows(NullPointerException.class, () -> query.extension(null));
        assertThrows(NullPointerException.class, () -> query.sizeBetween(null));
        assertThrows(NullPointerException.class, () -> query.modifiedBetween(null));
        assertThrows(NullPointerException.class, () -> query.sorted(null));
        assertThrows(NullPointerException.class, () -> query.forEach(null));
        assertThrows(NullPointerException.class, () -> query.excludeDirectory("valid", null));
        for (String invalid : List.of("", "a/b", "a\\b")) {
            assertThrows(IllegalArgumentException.class, () -> query.excludeDirectory(invalid));
        }
    }

    private static Set<Path> paths(FileQuery query) throws IOException {
        return query.list().stream().map(FileInfo::path).collect(Collectors.toSet());
    }
}
