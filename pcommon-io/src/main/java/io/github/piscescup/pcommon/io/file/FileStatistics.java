package io.github.piscescup.pcommon.io.file;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.util.Optional;

import static java.util.Objects.requireNonNull;

/**
 * Immutable summary of matching directory entries.
 *
 * <p>Only regular files contribute to {@code fileCount}, {@code totalSize},
 * {@code largestFile}, {@code smallestFile}, and {@link #averageSize()}. Hard
 * links are counted once per matching path. Symbolic links and special files
 * contribute to neither count.
 *
 * <p>All reference components must be non-null (a {@code null}
 * {@code totalSize}, {@code largestFile}, or {@code smallestFile} triggers
 * {@link NullPointerException}), and counts must be nonnegative. When
 * {@code fileCount} is {@code 0}, {@code totalSize} must equal
 * {@link DataSize#ZERO} and both extrema must be empty. When {@code fileCount}
 * is positive, both extrema must be present, refer to regular files, and
 * satisfy {@code smallestFile.size() <= largestFile.size() <= totalSize}.
 *
 * <p>Instances are immutable and thread-safe when the contained
 * {@link FileInfo} instances are immutable.
 *
 * <pre>{@code
 * FileStatistics stats = FileQuery.from(directory).recursive().statistics();
 * long files = stats.fileCount();
 * DataSize average = stats.averageSize();
 * Optional<FileInfo> largest = stats.largestFile();
 * }</pre>
 *
 * @param fileCount      the number of regular files
 * @param directoryCount the number of matching directories, excluding the query root
 * @param totalSize      the sum of logical file lengths
 * @param largestFile    the first largest regular file, empty if there are none
 * @param smallestFile   the first smallest regular file, empty if there are none
 * @see FileCollectors#summarizingFiles()
 * @see FileQuery#statistics()
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record FileStatistics(long fileCount, long directoryCount, DataSize totalSize,
                             Optional<FileInfo> largestFile, Optional<FileInfo> smallestFile) {
    /**
     * Checks the counts and the presence of file measurements.
     *
     * @throws IllegalArgumentException for negative counts or inconsistent measurements
     */
    public FileStatistics {
        requireNonNull(totalSize, "totalSize");
        requireNonNull(largestFile, "largestFile");
        requireNonNull(smallestFile, "smallestFile");
        if (fileCount < 0 || directoryCount < 0) throw new IllegalArgumentException("Negative entry count");
        if (fileCount == 0) {
            if (largestFile.isPresent() || smallestFile.isPresent() || !totalSize.equals(DataSize.ZERO)) {
                throw new IllegalArgumentException("Expected empty measurements without files");
            }
        } else {
            var largest = largestFile.orElseThrow(() -> new IllegalArgumentException("Missing largest file"));
            var smallest = smallestFile.orElseThrow(() -> new IllegalArgumentException("Missing smallest file"));
            if (!largest.regularFile() || !smallest.regularFile() || largest.size().compareTo(totalSize) > 0
                || smallest.size().compareTo(largest.size()) > 0) {
                throw new IllegalArgumentException("Invalid regular file extrema");
            }
        }
    }

    /**
     * {@return the mean regular file length rounded down to whole bytes, or zero for no files}
     */
    public DataSize averageSize() {
        return fileCount == 0 ? DataSize.ZERO : totalSize.dividedBy(fileCount);
    }
}
