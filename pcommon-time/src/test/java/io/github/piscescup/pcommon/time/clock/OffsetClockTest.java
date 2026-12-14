package io.github.piscescup.pcommon.time.clock;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.stream.IntStream;

import static java.time.ZoneOffset.UTC;
import static org.junit.jupiter.api.Assertions.*;

class OffsetClockTest {
    @Test
    void tracksTheBaseClockAndChangesItsShiftWithoutMutatingTheBase() {
        var base = MutableClock.of(Instant.EPOCH, UTC);
        var clock = OffsetClock.of(base, Duration.ofSeconds(-1));
        assertEquals(Instant.EPOCH.minusSeconds(1), Instant.now(clock));
        base.advance(Duration.ofSeconds(2));
        assertEquals(1000, clock.millis());
        assertEquals(Duration.ofNanos(3), clock.adjust(Duration.ofSeconds(1, 3)));
        assertEquals(Instant.ofEpochSecond(2, 3), clock.instant());
        assertEquals(Instant.ofEpochSecond(2), base.instant());
        clock.setOffset(Duration.ZERO);
        assertEquals(base.instant(), clock.instant());
    }

    @Test
    void sharesTheOffsetAcrossZonesEvenWhenInitiallyZero() {
        var base = Clock.fixed(Instant.EPOCH, UTC);
        var clock = OffsetClock.of(base, Duration.ZERO);
        var other = OffsetClock.of(base, Duration.ZERO);
        var zone = ZoneOffset.ofHours(8);
        var east = clock.withZone(zone);
        assertSame(clock, clock.withZone(UTC));
        assertEquals(UTC, clock.getZone());
        assertEquals(zone, east.getZone());
        east.adjust(Duration.ofSeconds(-2));
        assertEquals(Duration.ofSeconds(-2), clock.offset());
        clock.setOffset(Duration.ofNanos(5));
        assertEquals(Instant.EPOCH.plusNanos(5), east.instant());
        assertEquals(Duration.ZERO, other.offset());
    }

    @Test
    void retainsConcurrentAdjustmentsThroughBothViews() {
        var clock = OffsetClock.of(Clock.fixed(Instant.EPOCH, UTC), Duration.ZERO);
        var east = clock.withZone(ZoneOffset.ofHours(8));
        IntStream.range(0, 1000).parallel().forEach(i ->
                (i % 2 == 0 ? clock : east).adjust(Duration.ofNanos(1)));
        assertEquals(Duration.ofNanos(1000), clock.offset());
    }

    @Test
    void handlesOverflowAtUpdateAndReadTimeSeparately() {
        var maximum = Duration.ofSeconds(Long.MAX_VALUE);
        var clock = OffsetClock.of(Clock.fixed(Instant.MAX, UTC), maximum);
        assertThrows(ArithmeticException.class, () -> clock.adjust(Duration.ofSeconds(1)));
        assertEquals(maximum, clock.offset());
        clock.setOffset(Duration.ofNanos(1));
        assertThrows(DateTimeException.class, clock::instant);
        clock.setOffset(Duration.ZERO);
        assertEquals(Instant.MAX, clock.instant());
    }

    @Test
    void rejectsNullClocksOffsetsAndZones() {
        var base = Clock.fixed(Instant.EPOCH, UTC);
        assertThrows(NullPointerException.class, () -> OffsetClock.of(null, Duration.ZERO));
        assertThrows(NullPointerException.class, () -> OffsetClock.of(base, null));
        var clock = OffsetClock.of(base, Duration.ZERO);
        assertThrows(NullPointerException.class, () -> clock.withZone(null));
        assertThrows(NullPointerException.class, () -> clock.setOffset(null));
        assertThrows(NullPointerException.class, () -> clock.adjust(null));
        assertEquals(Duration.ZERO, clock.offset());
    }
}
