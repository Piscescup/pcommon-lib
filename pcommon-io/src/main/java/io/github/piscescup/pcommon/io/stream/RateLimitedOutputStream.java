package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.time.Duration;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * An {@link OutputStream} decorator that paces writes created via
 * {@link #of(OutputStream, DataSize, Duration)}. Unlike
 * {@link RateLimitedInputStream}, each {@link #write(int)} call and each chunk
 * of {@link #write(byte[], int, int)} waits for its pacing interval
 * <em>before</em> forwarding bytes to the underlying destination; time spent
 * inside the underlying write is not credited toward the delay.
 *
 * <p>{@link #write(byte[], int, int)} validates array bounds first and returns
 * immediately without pausing or calling the underlying stream when
 * {@code length} is zero. Nonempty writes loop until all requested bytes have
 * been forwarded in bounded chunks or an exception is thrown.
 *
 * <p>If waiting is interrupted (or the thread is already interrupted when the
 * wait check runs), {@link java.io.InterruptedIOException} is thrown with
 * {@link java.io.InterruptedIOException#bytesTransferred} set to the number of
 * bytes already written by the current call ({@code 0} for
 * {@link #write(int)}) and the current thread's interrupt status preserved.
 * Flushing and closing are inherited from {@link FilterOutputStream} and
 * propagate to the underlying destination (closing flushes first).
 *
 * <pre>{@code
 * try (var throttled = RateLimitedOutputStream.of(
 *         destination, DataSize.ofKilobytes(512), Duration.ofSeconds(1))) {
 *     source.transferTo(throttled);
 * }
 * }</pre>
 *
 * @apiNote No unused credit accumulates while idle, and each write paces
 * independently without coordinating a shared aggregate rate across concurrent
 * callers.
 * @implNote Chunk sizes are clamped between {@code 1} and {@code 8192} bytes,
 * targeting roughly 50 milliseconds of delay per chunk when at least one byte
 * fits within that window.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class RateLimitedOutputStream extends FilterOutputStream {
    private final RateLimiter limiter;

    RateLimitedOutputStream(OutputStream output, RateLimiter limiter) {
        super(requireNonNull(output, "output"));
        this.limiter = limiter;
    }

    /**
     * Configures a maximum output rate.
     *
     * @param output the destination
     * @param amount the positive data size per period
     * @param period the positive time interval
     * @return a paced output stream
     * @throws IllegalArgumentException for a zero rate or nonpositive period
     * @throws ArithmeticException      if the period overflows a nanosecond count
     */
    public static RateLimitedOutputStream of(OutputStream output, DataSize amount, Duration period) {
        return new RateLimitedOutputStream(output, new RateLimiter(amount, period));
    }

    @Override
    public void write(int value) throws IOException {
        limiter.pace(limiter.now(), 1, 0);
        out.write(value);
    }

    @Override
    public void write(byte[] bytes, int offset, int length) throws IOException {
        checkFromIndexSize(offset, length, bytes.length);
        for (int written = 0; written < length; ) {
            int n = limiter.chunk(length - written);
            limiter.pace(limiter.now(), n, written);
            out.write(bytes, offset + written, n);
            written += n;
        }
    }
}
