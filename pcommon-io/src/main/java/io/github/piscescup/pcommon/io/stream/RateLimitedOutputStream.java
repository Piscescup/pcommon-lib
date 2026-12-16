package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.time.Duration;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * Paces output in small chunks. Each chunk waits for its budget before writing.
 * An interrupted wait throws {@link java.io.InterruptedIOException} reporting
 * the bytes already written by the current call and preserves the interrupt flag.
 *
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
