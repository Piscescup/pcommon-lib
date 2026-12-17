package io.github.piscescup.pcommon.io.file;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collector;
import java.util.stream.Collectors;

/**
 * Single-pass collectors over captured file metadata. No files are opened.
 * Partial summaries can be combined in encounter order for parallel streams.
 * Counts and byte totals use exact arithmetic and fail on overflow.
 *
 * <pre>{@code
 * var summaries = snapshot.entries().values().stream()
 *     .collect(FileCollectors.summarizingByExtension());
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class FileCollectors {
    private FileCollectors() {
    }

    /**
     * Counts matching directories and summarizes regular files in constant
     * space per accumulator. Ties select the first entry in encounter order.
     *
     * @return a collector for regular file sizes, extrema and entry counts
     */
    public static Collector<FileInfo, ?, FileStatistics> summarizingFiles() {
        return Collector.of(Accumulator::new, Accumulator::accept, Accumulator::combine, Accumulator::finish);
    }

    /**
     * Groups regular files by their case-sensitive final extension. Files
     * without an extension use the empty string. Other entries are ignored.
     *
     * @return a collector yielding an unmodifiable map in first encounter order
     */
    public static Collector<FileInfo, ?, Map<String, FileStatistics>> summarizingByExtension() {
        var groups = Collectors.groupingBy(FileInfo::extension,
            LinkedHashMap::new, summarizingFiles());
        return Collectors.collectingAndThen(Collectors.filtering(FileInfo::regularFile, groups),
            Collections::unmodifiableMap);
    }

    private static final class Accumulator {
        private long files;
        private long directories;
        private long bytes;
        private FileInfo largest;
        private FileInfo smallest;

        void accept(FileInfo entry) {
            if (entry.directory()) {
                directories = Math.incrementExact(directories);
            } else if (entry.regularFile()) {
                files = Math.incrementExact(files);
                bytes = Math.addExact(bytes, entry.size().toBytes());
                updateExtrema(entry, entry);
            }
        }

        private void updateExtrema(FileInfo min, FileInfo max) {
            if (smallest == null || min.size().compareTo(smallest.size()) < 0) smallest = min;
            if (largest == null || max.size().compareTo(largest.size()) > 0) largest = max;
        }

        Accumulator combine(Accumulator other) {
            files = Math.addExact(files, other.files);
            directories = Math.addExact(directories, other.directories);
            bytes = Math.addExact(bytes, other.bytes);
            if (other.files > 0) updateExtrema(other.smallest, other.largest);
            return this;
        }

        FileStatistics finish() {
            return new FileStatistics(files, directories, DataSize.ofBytes(bytes),
                Optional.ofNullable(largest), Optional.ofNullable(smallest));
        }
    }
}
