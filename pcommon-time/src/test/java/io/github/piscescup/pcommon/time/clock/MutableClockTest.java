package io.github.piscescup.pcommon.time.clock;

import org.junit.jupiter.api.Test;

import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.stream.IntStream;

import static java.time.ZoneOffset.UTC;
import static org.junit.jupiter.api.Assertions.*;

class MutableClockTest {
    @Test
    void controlsTimeWithNanosecondPrecisionAndAllowsExplicitRewind() {
        var clock = MutableClock.of(Instant.EPOCH, UTC);
        assertEquals(Instant.EPOCH, Instant.now(clock));
        assertEquals(Instant.EPOCH, clock.advance(Duration.ZERO));
        assertEquals(Instant.ofEpochSecond(1, 2), clock.advance(Duration.ofSeconds(1, 2)));
        assertEquals(1000, clock.millis());
        clock.setInstant(Instant.EPOCH.minusNanos(1));
        assertEquals(-1, clock.millis());
        assertEquals(Instant.EPOCH.minusNanos(1), Instant.now(clock));
    }

    @Test
    void sharesChangesBetweenZoneViewsAndKeepsSeparateClocksIndependent() {
        var clock = MutableClock.of(Instant.EPOCH, UTC);
        var other = MutableClock.of(Instant.EPOCH, UTC);
        var west = clock.withZone(ZoneOffset.ofHours(-1));
        assertSame(clock, clock.withZone(UTC));
        assertEquals(UTC, clock.getZone());
        assertEquals(LocalDate.of(1970, 1, 1), LocalDate.now(clock));
        assertEquals(LocalDate.of(1969, 12, 31), LocalDate.now(west));
        west.advance(Duration.ofHours(1));
        assertEquals(Instant.EPOCH.plusSeconds(3600), clock.instant());
        clock.setInstant(Instant.EPOCH.plusNanos(12));
        assertEquals(clock.instant(), west.instant());
        assertEquals(Instant.EPOCH, other.instant());
    }

    @Test
    void retainsEveryConcurrentAdvanceThroughEitherView() {
        var clock = MutableClock.of(Instant.EPOCH, UTC);
        var east = clock.withZone(ZoneOffset.ofHours(8));
        IntStream.range(0, 1000).parallel().forEach(i ->
                (i % 2 == 0 ? clock : east).advance(Duration.ofNanos(1)));
        assertEquals(Instant.EPOCH.plusNanos(1000), clock.instant());
    }

    @Test
    void concurrentAdvancesOnlyCommitTheRemainingNanoseconds() {
        var start = Instant.MAX.minusNanos(32);
        var clock = MutableClock.of(start, UTC);
        var east = clock.withZone(ZoneOffset.MAX);
        var committed = IntStream.range(0, 128).parallel().mapToObj(i -> {
            try {
                return (i % 2 == 0 ? clock : east).advance(Duration.ofNanos(1));
            } catch (DateTimeException overflow) {
                assertEquals(Instant.MAX, clock.instant());
                return null;
            }
        }).filter(Objects::nonNull).sorted().toList();

        assertEquals(IntStream.rangeClosed(1, 32).mapToObj(start::plusNanos).toList(), committed);
        assertEquals(Instant.MAX, east.instant());
        assertEquals(Instant.MAX, clock.advance(Duration.ZERO));
    }

    @Test
    void rejectsInvalidUpdatesWithoutChangingTime() {
        assertThrows(NullPointerException.class, () -> MutableClock.of(null, UTC));
        assertThrows(NullPointerException.class, () -> MutableClock.of(Instant.EPOCH, null));
        var clock = MutableClock.of(Instant.MAX, UTC);
        assertThrows(NullPointerException.class, () -> clock.withZone(null));
        assertThrows(NullPointerException.class, () -> clock.setInstant(null));
        assertThrows(NullPointerException.class, () -> clock.advance(null));
        assertThrows(IllegalArgumentException.class, () -> clock.advance(Duration.ofNanos(-1)));
        assertThrows(DateTimeException.class, () -> clock.advance(Duration.ofNanos(1)));
        assertEquals(Instant.MAX, clock.instant());
    }
}
