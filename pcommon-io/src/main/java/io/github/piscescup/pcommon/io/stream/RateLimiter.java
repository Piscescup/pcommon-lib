package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.InterruptedIOException;
import java.time.Duration;
import java.util.concurrent.locks.LockSupport;
import java.util.function.LongConsumer;
import java.util.function.LongSupplier;

import static java.util.Objects.requireNonNull;

/**
 * Paces small chunks without accumulating unused credit while idle.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
final class RateLimiter {
    private final double nanosPerByte;
    private final int chunkSize;
    private final LongSupplier clock;
    private final LongConsumer pause;

    RateLimiter(DataSize amount, Duration period) {
        this(amount, period, System::nanoTime, LockSupport::parkNanos);
    }

    RateLimiter(DataSize amount, Duration period, LongSupplier clock, LongConsumer pause) {
        long bytes = requireNonNull(amount, "amount").toBytes();
        if (bytes == 0 || !requireNonNull(period, "period").isPositive()) {
            throw new IllegalArgumentException("Rate and period must be positive");
        }
        nanosPerByte = (double) period.toNanos() / bytes;
        // Bound a single delay to about 50 ms when at least one byte fits.
        chunkSize = Math.clamp((long) (50_000_000 / nanosPerByte), 1, 8192);
        this.clock = clock;
        this.pause = pause;
    }

    int chunk(int length) {
        return Math.min(length, chunkSize);
    }

    long now() {
        return clock.getAsLong();
    }

    void pace(long start, int bytes, int transferred) throws InterruptedIOException {
        long delay = (long) Math.ceil(bytes * nanosPerByte);
        while (true) {
            if (Thread.currentThread().isInterrupted()) {
                var failure = new InterruptedIOException("Rate limit wait interrupted");
                failure.bytesTransferred = transferred;
                throw failure;
            }
            long remaining = delay - (now() - start);
            if (remaining <= 0) return;
            pause.accept(remaining);
        }
    }
}
