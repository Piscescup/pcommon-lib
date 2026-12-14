package io.github.piscescup.pcommon.time.range;

import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.time.TimeUtils;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TimeRangesTest {
    @Test
    void hourAndMinuteBoundariesIncludeTheLastNanosecondOfTheDay() {
        var time = LocalTime.of(10, 15, 30);
        assertEquals(Range.closedOpen(LocalTime.of(10, 0), LocalTime.of(11, 0)), TimeRanges.hourOf(time));
        assertEquals(Range.closedOpen(LocalTime.of(10, 15), LocalTime.of(10, 16)), TimeRanges.minuteOf(time));
        assertEquals(Range.closed(LocalTime.of(23, 0), LocalTime.MAX), TimeRanges.hourOf(LocalTime.MAX));
        assertEquals(Range.closed(LocalTime.of(23, 59), LocalTime.MAX), TimeRanges.minuteOf(LocalTime.MAX));
    }

    @Test
    void splitsOnlyAtMidnightAndKeepsTraversalOrder() {
        var start = LocalTime.of(22, 0);
        var end = LocalTime.of(6, 0);
        var late = Range.closed(start, LocalTime.MAX);
        var early = Range.closedOpen(LocalTime.MIN, end);
        var overnight = TimeRanges.splitAtMidnight(start, end);
        assertEquals(List.of(late, early), overnight);
        assertEquals(List.of(late), TimeRanges.splitAtMidnight(start, LocalTime.MIDNIGHT));
        assertEquals(List.of(early), TimeRanges.splitAtMidnight(LocalTime.MIDNIGHT, end));
        assertTrue(TimeRanges.splitAtMidnight(start, start).isEmpty());
        assertThrows(UnsupportedOperationException.class, overnight::clear);
        for (int hour = 0; hour < 24; hour++) {
            var time = LocalTime.of(hour, 0);
            assertEquals(TimeUtils.isBetween(time, start, end), overnight.stream().anyMatch(r -> r.contains(time)));
        }
    }
}
