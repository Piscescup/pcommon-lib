package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * Paces delivery of bytes to the reader in bounded chunks. Time spent reading
 * counts toward the delay. Skipped bytes are free. An interrupted wait throws
 * {@link java.io.InterruptedIOException} with the number of bytes already read
 * and preserves the interrupt flag.
 *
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
