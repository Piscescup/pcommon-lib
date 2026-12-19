package io.github.piscescup.pcommon.io.transfer;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.time.Duration;
import java.util.Optional;

import static java.util.Objects.requireNonNull;

/**
 * Immutable final measurements of a successful byte transfer, excluding any
 * post-copy atomic file replacement.
 *
 * <p>All components must be non-null (a {@code null} {@code elapsed} triggers
 * {@link NullPointerException}), and {@code elapsed} must be nonnegative
 * ({@link IllegalArgumentException}). {@code elapsed} measures wall-clock time
 * across the copy loop including progress callbacks, so
 * {@link #bytesPerSecond()} reflects callback overhead as well as I/O.
 *
 * <p>Instances are immutable and thread-safe.
 *
 * <pre>{@code
 * CopyResult result = FileUtils.copy(source, target,
 *     CopyOptions.builder().digest("SHA-256").build());
 * long bytes = result.transferred().toBytes();
 * double rate = result.bytesPerSecond();
 * Optional<String> sha256 = result.digest();
 * }</pre>
 *
 * @param transferred the total bytes transferred
 * @param elapsed     the time spent copying, including progress callbacks
 * @param digest      the lower-case hexadecimal digest of the copied bytes, empty if disabled
 * @see CopyOptions
 * @see CopyProgress
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record CopyResult(DataSize transferred, Duration elapsed, Optional<String> digest) {
    /**
     * Validates the measurements.
     */
    public CopyResult {
        requireNonNull(transferred, "transferred");
        requireNonNull(digest, "digest");
        if (elapsed.isNegative()) throw new IllegalArgumentException("Negative elapsed time");
    }

    /**
     * Creates measurements for a copy without a digest.
     *
     * @param transferred the number of bytes copied
     * @param elapsed     the time spent copying
     */
    public CopyResult(DataSize transferred, Duration elapsed) {
        this(transferred, elapsed, Optional.empty());
    }

    /**
     * {@return the mean throughput, or zero when no time has elapsed}
     */
    public double bytesPerSecond() {
        return CopyProgress.rate(transferred, elapsed);
    }
}
