package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.size.DataSize;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class RateLimitedStreamTest {
    @Test
    void pacesBothDirectionsWithAMonotonicClockAndShortWaits() throws IOException {
        var clock = new AtomicLong();
        var limiter = new RateLimiter(DataSize.ofBytes(100), Duration.ofSeconds(1), clock::get,
            nanos -> clock.addAndGet(Math.min(nanos, 8_000_000)));
        byte[] bytes = {1, 2, 3, 4, 5, 6, 7, 8};
        var input = new RateLimitedInputStream(new ByteArrayInputStream(bytes), limiter);
        assertEquals(0, input.read(new byte[0]));
        assertEquals(1, input.read());
        assertEquals(10_000_000, clock.get());
        assertEquals(5, input.read(new byte[20]));
        assertArrayEquals(new byte[]{7, 8}, input.readAllBytes());
        assertEquals(-1, input.read());
        assertEquals(80_000_000, clock.get());

        var destination = new ByteArrayOutputStream();
        var output = new RateLimitedOutputStream(destination, limiter);
        output.write(1);
        output.write(bytes, 1, 7);
        assertArrayEquals(bytes, destination.toByteArray());
        assertEquals(160_000_000, clock.get());
    }

    @Test
    void interruptsWithoutWaitingForTheFullPeriodOrWritingAPartialChunk() {
        var sink = new ByteArrayOutputStream();
        var output = RateLimitedOutputStream.of(sink, DataSize.ofBytes(1), Duration.ofDays(1));
        Thread.currentThread().interrupt();
        try {
            var failure = assertThrows(InterruptedIOException.class, () -> output.write(1));
            assertEquals(0, failure.bytesTransferred);
            assertTrue(Thread.currentThread().isInterrupted());
            assertEquals(0, sink.size());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void validatesRatesAndSupportsProductionTiming() throws IOException {
        var input = InputStream.nullInputStream();
        var output = OutputStream.nullOutputStream();
        var one = DataSize.ofBytes(1);
        assertThrows(IllegalArgumentException.class,
            () -> RateLimitedInputStream.of(input, DataSize.ZERO, Duration.ofSeconds(1)));
        assertThrows(IllegalArgumentException.class, () -> RateLimitedOutputStream.of(output, one, Duration.ZERO));
        assertThrows(ArithmeticException.class,
            () -> RateLimitedInputStream.of(input, one, Duration.ofDays(1_000_000)));
        try (var paced = RateLimitedInputStream.of(new NullInputStream(one), one, Duration.ofMillis(1))) {
            assertEquals(0, paced.read());
            assertEquals(-1, paced.read());
        }
    }
}
