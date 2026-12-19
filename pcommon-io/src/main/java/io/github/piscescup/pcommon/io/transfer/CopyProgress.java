package io.github.piscescup.pcommon.io.transfer;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.time.Duration;
import java.util.Optional;
import java.util.OptionalDouble;

import static java.util.Objects.requireNonNull;

/**
 * Immutable point-in-time measurement of a byte copy passed to a
 * {@link ProgressListener}.
 *
 * <p>All components must be non-null (a {@code null} {@code elapsed} triggers
 * {@link NullPointerException}), and {@code elapsed} must be nonnegative
 * ({@link IllegalArgumentException}). Because {@code total} records the initial
 * expected length, it may be smaller than {@code transferred} if a source file
 * grows during transfer. In that case {@link #percentage()} clamps at
 * {@code 100.0} and {@link #estimatedRemaining()} returns
 * {@link Duration#ZERO}.
 *
 * <p>Instances are immutable and thread-safe.
 *
 * <pre>{@code
 * ProgressListener listener = progress ->
 *     progress.percentage().ifPresent(pct ->
 *         System.out.printf("%.1f%% (%s)%n", pct, progress.transferred()));
 * }</pre>
 *
 * @param transferred the bytes already written
 * @param total       the initial file size, empty for an input stream of unknown length
 * @param elapsed     the elapsed time since copying began
 * @see ProgressListener
 * @see CopyResult
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record CopyProgress(DataSize transferred, Optional<DataSize> total, Duration elapsed) {
    /**
     * Validates the measurements.
     */
    public CopyProgress {
        requireNonNull(transferred, "transferred");
        requireNonNull(total, "total");
        if (elapsed.isNegative()) throw new IllegalArgumentException("Negative elapsed time");
    }

    /**
     * {@return completion from zero to 100, empty for an unknown total and 100 for a known empty source}
     */
    public OptionalDouble percentage() {
        if (total.isEmpty()) return OptionalDouble.empty();
        long bytes = total.orElseThrow().toBytes();
        return OptionalDouble.of(bytes == 0 ? 100 : Math.min(100, 100.0 * transferred.toBytes() / bytes));
    }

    /**
     * {@return the mean throughput so far, or zero when no time has elapsed}
     */
    public double bytesPerSecond() {
        return rate(transferred, elapsed);
    }

    static double rate(DataSize size, Duration duration) {
        double seconds = duration.getSeconds() + duration.getNano() / 1_000_000_000.0;
        return seconds == 0 ? 0 : size.toBytes() / seconds;
    }

    /**
     * Estimates the time left using the mean rate, capped at {@link Long#MAX_VALUE} nanoseconds.
     *
     * @return zero if complete, otherwise an estimate when the total and rate are known
     */
    public Optional<Duration> estimatedRemaining() {
        if (total.isEmpty()) return Optional.empty();
        long left = total.orElseThrow().toBytes() - transferred.toBytes();
        if (left <= 0) return Optional.of(Duration.ZERO);
        double rate = bytesPerSecond();
        if (rate == 0) return Optional.empty();
        return Optional.of(Duration.ofNanos((long) Math.ceil(left * 1_000_000_000.0 / rate)));
    }
}
