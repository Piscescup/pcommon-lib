package io.github.piscescup.pcommon.time;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class TimeUtilsTest {
    @Test
    void dailyWindowIncludesItsStartButExcludesItsEnd() {
        var start = LocalTime.of(9, 0);
        var end = LocalTime.of(17, 0);
        assertFalse(TimeUtils.isBetween(start.minusNanos(1), start, end));
        assertTrue(TimeUtils.isBetween(start, start, end));
        assertFalse(TimeUtils.isBetween(end, start, end));
        assertFalse(TimeUtils.isBetween(start, start, start));
        assertEquals(Duration.ofHours(8), TimeUtils.until(start, end));
        assertEquals(Duration.ZERO, TimeUtils.until(start, start));
    }

    @Test
    void overnightWindowWrapsOnce() {
        var start = LocalTime.of(22, 0);
        var end = LocalTime.of(6, 0);
        assertTrue(TimeUtils.isBetween(start, start, end));
        assertTrue(TimeUtils.isBetween(LocalTime.MIDNIGHT, start, end));
        assertFalse(TimeUtils.isBetween(end, start, end));
        assertEquals(Duration.ofHours(8), TimeUtils.until(start, end));
        assertEquals(Duration.ofNanos(1), TimeUtils.until(LocalTime.MAX, LocalTime.MIN));
    }
}
