package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * An {@link InputStream} decorator that paces bytes delivered by
 * {@link #read()} and {@link #read(byte[], int, int)} to a configured rate
 * created via {@link #of(InputStream, DataSize, Duration)}. Time spent inside
 * the underlying read counts toward the pacing delay for that call, and EOF
 * ({@code -1}) is not delayed.
 *
 * <p>{@link #read(byte[], int, int)} validates array bounds before checking for
 * zero length, returns {@code 0} immediately for a zero-length request, and
 * caps each underlying read to a bounded chunk size so individual waits remain
 * short. Callers that require an exact byte count should loop or use
 * {@link InputStream#readNBytes(int)}. Skipped bytes via
 * {@link FilterInputStream#skip(long)} are not paced.
 *
 * <p>If waiting is interrupted (or the thread is already interrupted when the
 * wait check runs), {@link java.io.InterruptedIOException} is thrown with
 * {@link java.io.InterruptedIOException#bytesTransferred} set to the number of
 * bytes already read by that call and the current thread's interrupt status
 * preserved. Closing this stream closes the underlying source.
 *
 * <pre>{@code
 * try (var throttled = RateLimitedInputStream.of(
 *         source, DataSize.ofMebibytes(5), Duration.ofSeconds(1))) {
 *     throttled.transferTo(destination);
 * }
 * }</pre>
 *
 * @apiNote No unused credit accumulates while idle, and each read paces
 * independently without coordinating a shared aggregate rate across concurrent
 * callers. See {@link RateLimitedOutputStream} for pacing writes.
 * @implNote Chunk sizes are clamped between {@code 1} and {@code 8192} bytes,
 * targeting roughly 50 milliseconds of delay per chunk when at least one byte
 * fits within that window.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class RateLimitedInputStream extends FilterInputStream {
    private final RateLimiter limiter;

    RateLimitedInputStream(InputStream input, RateLimiter limiter) {
        super(requireNonNull(input, "input"));
        this.limiter = limiter;
    }

    /**
     * Sets a rate such as five mebibytes per second.
     *
     * @param input  the source
     * @param amount the positive data size per period
     * @param period the positive time interval
     * @return a paced input stream
     * @throws IllegalArgumentException for a zero rate or nonpositive period
     * @throws ArithmeticException      if the period overflows a nanosecond count
     */
    public static RateLimitedInputStream of(InputStream input, DataSize amount, Duration period) {
        return new RateLimitedInputStream(input, new RateLimiter(amount, period));
    }

    @Override
    public int read() throws IOException {
        long start = limiter.now();
        int value = in.read();
        if (value >= 0) limiter.pace(start, 1, 1);
        return value;
    }

    @Override
    public int read(byte[] bytes, int offset, int length) throws IOException {
        checkFromIndexSize(offset, length, bytes.length);
        if (length == 0) return 0;
        long start = limiter.now();
        int n = in.read(bytes, offset, limiter.chunk(length));
        if (n > 0) limiter.pace(start, n, n);
        return n;
    }
}
