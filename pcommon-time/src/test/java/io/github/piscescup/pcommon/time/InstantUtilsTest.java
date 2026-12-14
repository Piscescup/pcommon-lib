package io.github.piscescup.pcommon.time;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class InstantUtilsTest {
    @ParameterizedTest
    @ValueSource(longs = {Long.MIN_VALUE, -1_000_001, -1_000_000, -1, 0, 1, 1_000_001, Long.MAX_VALUE})
    void epochMicrosRoundTripAcrossTheWholeLongDomain(long micros) {
        Instant instant = InstantUtils.ofEpochMicros(micros);
        assertEquals(micros, InstantUtils.toEpochMicros(instant));
        assertEquals(micros, InstantUtils.toEpochMicros(instant.plusNanos(999)));
    }

    @Test
    void roundsDownAndRejectsOverflow() {
        assertEquals(-1, InstantUtils.toEpochMicros(Instant.EPOCH.minusNanos(1)));
        assertEquals(0, InstantUtils.toEpochMicros(Instant.EPOCH.plusNanos(999)));
        Instant min = InstantUtils.ofEpochMicros(Long.MIN_VALUE);
        Instant max = InstantUtils.ofEpochMicros(Long.MAX_VALUE);
        assertThrows(ArithmeticException.class, () -> InstantUtils.toEpochMicros(min.minusNanos(1)));
        assertThrows(ArithmeticException.class, () -> InstantUtils.toEpochMicros(max.plusNanos(1000)));
    }

    @Test
    void sameDayDependsOnTheZone() {
        Instant first = Instant.EPOCH.minusNanos(1);
        assertFalse(InstantUtils.isSameDay(first, Instant.EPOCH, ZoneOffset.UTC));
        assertTrue(InstantUtils.isSameDay(first, Instant.EPOCH, ZoneOffset.ofHours(8)));
    }
}
