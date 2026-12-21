package io.github.piscescup.pcommon.io.file;

import io.github.piscescup.pcommon.contract.StatisticsProvider;
import io.github.piscescup.pcommon.io.size.DataSize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileStatisticsTest {
    @TempDir
    Path root;

    @Test
    void countsOnlyMatchesAndKeepsCapturedStatisticsIndependentOfDisk() throws IOException {
        var sub = Files.createDirectory(root.resolve("src"));
        var a = Files.writeString(root.resolve("a.txt"), "a");
        var b = Files.writeString(sub.resolve("b.txt"), "abcd");
        Files.writeString(Files.createDirectory(root.resolve("target")).resolve("x.txt"), "ignored");
        var query = FileQuery.from(root).recursive().excludeDirectory("target");
        StatisticsProvider<FileStatistics, IOException> live = query;
        StatisticsProvider<FileStatistics, RuntimeException> captured = query.snapshot();
        var stats = live.statistics();
        assertEquals(2, stats.fileCount());
        assertEquals(1, stats.directoryCount());
        assertEquals(DataSize.ofBytes(5), stats.totalSize());
        assertEquals(DataSize.ofBytes(2), stats.averageSize());
        assertEquals(a, stats.smallestFile().orElseThrow().path());
        assertEquals(b, stats.largestFile().orElseThrow().path());
        assertEquals(0, query.filesOnly().statistics().directoryCount());
        assertEquals(1, query.directoriesOnly().statistics().directoryCount());
        Files.delete(b);
        Files.delete(a);
        Files.delete(sub);
        assertEquals(stats, captured.statistics());
        var empty = live.statistics();
        assertEquals(new FileStatistics(0, 0, DataSize.ZERO, Optional.empty(), Optional.empty()), empty);
        assertEquals(DataSize.ZERO, empty.averageSize());
    }

    @Test
    void groupsByCaseSensitiveExtensionInOneTraversal() throws IOException {
        Files.writeString(root.resolve("a.txt"), "ab");
        Files.writeString(root.resolve("b.txt"), "abc");
        Files.createFile(root.resolve("c.TXT"));
        Files.createFile(root.resolve("config"));
        Files.createDirectory(root.resolve("dir.json"));
        var visited = new AtomicInteger();
        var query = FileQuery.from(root).filter(info -> visited.incrementAndGet() > 0);
        var groups = query.statisticsByExtension();
        assertEquals(5, visited.get());
        assertEquals(Set.of("", "txt", "TXT"), groups.keySet());
        assertEquals(2, groups.get("txt").fileCount());
        assertEquals(DataSize.ofBytes(5), groups.get("txt").totalSize());
        assertEquals(1, groups.get("").fileCount());
        assertThrows(UnsupportedOperationException.class, groups::clear);
        assertEquals(4, query.filesOnly().collect(Collectors.counting()));
    }

    @Test
    void parallelReductionPreservesTiesAndIgnoresLinksAndSpecialFiles() {
        var first = entry("a.bin", 3);
        var link = new FileInfo(Path.of("link"), DataSize.ofBytes(12), Instant.EPOCH, Instant.EPOCH, false, true);
        var special = new FileInfo(Path.of("dev"), DataSize.ofBytes(99), Instant.EPOCH, Instant.EPOCH,
            false, false, false);
        var files = List.of(first, link, entry("b.bin", 3), special, entry("c.bin", 3));
        var result = files.parallelStream().collect(FileCollectors.summarizingFiles());
        assertEquals(files.stream().collect(FileCollectors.summarizingFiles()), result);
        assertEquals(3, result.fileCount());
        assertEquals(first, result.largestFile().orElseThrow());
        assertEquals(first, result.smallestFile().orElseThrow());
        assertEquals(result, files.parallelStream().collect(FileCollectors.summarizingByExtension()).get("bin"));
    }

    @Test
    void mergingPartitionsPicksBothExtremaEvenWhenTheSmallestFileAppearsLast() {
        var first = entry("first", 10);
        var max = entry("largest", 15);
        var min = entry("smallest", 1);
        var files = List.of(first, max, entry("next", 3), min);
        var expected = new FileStatistics(4, 0, DataSize.ofBytes(29), Optional.of(max), Optional.of(min));
        assertEquals(expected, files.stream().collect(FileCollectors.summarizingFiles()));
        assertEquals(expected, files.parallelStream().collect(FileCollectors.summarizingFiles()));
        assertEquals(DataSize.ofBytes(7), expected.averageSize());
    }

    @Test
    void checksEveryReferenceBeforeValidatingCountsAndExtrema() {
        assertThrows(NullPointerException.class,
            () -> new FileStatistics(-1, 0, null, Optional.empty(), Optional.empty()));
        assertThrows(NullPointerException.class,
            () -> new FileStatistics(-1, 0, DataSize.ZERO, null, Optional.empty()));
        assertThrows(NullPointerException.class,
            () -> new FileStatistics(1, 0, DataSize.ZERO, Optional.empty(), null));
    }

    @Test
    void rejectsExtremaThatDisagreeWithTheCountsOrTotalSize() {
        var file = Optional.of(entry("file", 2));
        var directory = Optional.of(new FileInfo(root, DataSize.ZERO, Instant.EPOCH, Instant.EPOCH, true, false));
        var none = Optional.<FileInfo>empty();
        var total = DataSize.ofBytes(2);
        assertThrows(IllegalArgumentException.class, () -> new FileStatistics(-1, 0, total, file, file));
        assertThrows(IllegalArgumentException.class, () -> new FileStatistics(0, 1, total, none, none));
        assertThrows(IllegalArgumentException.class, () -> new FileStatistics(0, 1, DataSize.ZERO, none, file));
        assertThrows(IllegalArgumentException.class, () -> new FileStatistics(1, 1, total, directory, file));
        assertThrows(IllegalArgumentException.class, () -> new FileStatistics(1, 1, total, file, directory));
        assertThrows(IllegalArgumentException.class, () -> new FileStatistics(1, 0, DataSize.ZERO, file, file));
    }

    @Test
    void rejectsInconsistentMeasurementsAndEntryTypes() {
        var small = Optional.of(entry("small", 1));
        var large = Optional.of(entry("large", 2));
        var total = DataSize.ofBytes(3);
        assertThrows(IllegalArgumentException.class, () -> new FileStatistics(0, 1, total, small, large));
        assertThrows(IllegalArgumentException.class, () -> new FileStatistics(2, -1, total, large, small));
        assertThrows(IllegalArgumentException.class, () -> new FileStatistics(2, 0, total, small, large));
        assertThrows(IllegalArgumentException.class, () -> new FileStatistics(2, 0, total, large, Optional.empty()));
        assertThrows(IllegalArgumentException.class, () -> new FileInfo(root, total, Instant.EPOCH, Instant.EPOCH,
            true, false, true));
        assertThrows(IllegalArgumentException.class, () -> new FileInfo(root, total, Instant.EPOCH, Instant.EPOCH,
            false, true, true));
        assertThrows(IllegalArgumentException.class, () -> new FileInfo(root, total, Instant.EPOCH, Instant.EPOCH,
            true, true, false));
    }

    @Test
    void refusesToWrapAnOverflowingByteTotal() {
        assertThrows(ArithmeticException.class, () -> Stream.of(entry("a", Long.MAX_VALUE), entry("b", 1))
            .collect(FileCollectors.summarizingFiles()));
        assertThrows(IllegalArgumentException.class,
            () -> new FileStatistics(1, 0, DataSize.ZERO, Optional.empty(), Optional.empty()));
    }

    private FileInfo entry(String name, long bytes) {
        return new FileInfo(root.resolve(name), DataSize.ofBytes(bytes), Instant.EPOCH, Instant.EPOCH, false, false);
    }
}
