package io.github.piscescup.pcommon.io.transfer;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.time.Duration;
import java.util.Optional;

import static java.util.Objects.requireNonNull;

/**
 * Final measurements of a successful transfer, excluding file replacement.
 *
 * @param transferred the total bytes transferred
 * @param elapsed     the time spent copying, including progress callbacks
 * @param digest      the lower-case hexadecimal digest of the copied bytes, empty if disabled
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
