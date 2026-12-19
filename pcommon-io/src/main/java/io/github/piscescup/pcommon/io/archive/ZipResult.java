package io.github.piscescup.pcommon.io.archive;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.util.List;
import java.util.Objects;

/**
 * Immutable summary of a successful ZIP operation. Entry names use the
 * archive's forward slashes, including a trailing slash for directories.
 *
 * <p>For extraction, the names identify selected outputs. The byte count
 * includes all validated entries, even duplicates skipped by the policy.
 * A dry run reads and verifies the contents without creating any output.
 *
 * <pre>{@code
 * var result = ZipExtractor.builder().dryRun(true).build().extract(zip, output);
 * List<String> names = result.entries();
 * long bytes = result.uncompressedSize().toBytes();
 * }</pre>
 *
 * @implNote The result has no dependency on an open archive or stream.
 * @param entries          the selected names in archive order
 * @param uncompressedSize the total number of uncompressed bytes processed
 * @param dryRun           whether the operation was a preview
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record ZipResult(List<String> entries, DataSize uncompressedSize, boolean dryRun) {
    /**
     * Takes an immutable copy of the supplied names.
     *
     * @param entries          the selected names in archive order
     * @param uncompressedSize the amount of uncompressed data processed
     * @param dryRun           whether the operation only previewed the output
     * @throws NullPointerException if the names, a name or the byte count is null
     */
    public ZipResult {
        entries = List.copyOf(entries);
        Objects.requireNonNull(uncompressedSize, "uncompressedSize");
    }
}
