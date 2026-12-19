package io.github.piscescup.pcommon.time.range;

import io.github.piscescup.pcommon.lang.range.Range;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RangeAlgebraTest {
    @Test
    void normalizesCalendarDaysBeforeMergingSubtractingAndFindingGaps() {
        LocalDate a = LocalDate.of(2024, 2, 28);
        LocalDate b = a.plusDays(1);
        LocalDate c = b.plusDays(1);
        LocalDate d = c.plusDays(1);
        LocalDate e = d.plusDays(1);
        var covered = List.of(Range.closed(c, c), Range.closed(a, b), Range.open(d, e), Range.<LocalDate>empty());
        var merged = DateRanges.merge(covered);
        assertEquals(List.of(Range.closedOpen(a, d)), merged);
        assertThrows(UnsupportedOperationException.class, merged::clear);
        assertEquals(List.of(Range.closedOpen(d, e)), DateRanges.gaps(Range.closedOpen(b, e), covered));
        assertEquals(List.of(Range.closedOpen(a, b), Range.closedOpen(d, e)),
            DateRanges.subtract(Range.closed(a, d), Range.openClosed(a, c)));
        assertTrue(DateRanges.subtract(Range.closed(b, c), Range.closed(a, d)).isEmpty());
        assertEquals(List.of(Range.closed(LocalDate.MAX, LocalDate.MAX)),
            DateRanges.merge(List.of(Range.closed(LocalDate.MAX, LocalDate.MAX))));
        assertThrows(IllegalArgumentException.class, () -> DateRanges.merge(List.of(Range.atLeast(a))));
    }

    @Test
    void preservesOpenBoundariesAndHandlesZonedAndLocalRanges() {
        Instant start = Instant.EPOCH;
        Instant mid = start.plusSeconds(10);
        Instant end = mid.plusSeconds(10);
        var left = Range.closedOpen(start, mid);
        var right = Range.openClosed(mid, end);
        var selected = List.of(right, left);
        assertEquals(List.of(left, right), DateTimeRanges.merge(selected));
        assertEquals(List.of(Range.closed(mid, mid)), DateTimeRanges.gaps(Range.closed(start, end), selected));
        assertEquals(List.of(left, right), DateTimeRanges.subtract(Range.closed(start, end), Range.closed(mid, mid)));
        var date = LocalDate.of(2026, 3, 8);
        var zone = ZoneId.of("America/New_York");
        var day = DateTimeRanges.dayOf(date, zone);
        var next = DateTimeRanges.dayOf(date.plusDays(1), zone);
        assertEquals(List.of(day.span(next)), DateTimeRanges.merge(List.of(day, next)));
        var time = LocalDateTime.of(2025, 6, 1, 0, 0);
        assertEquals(List.of(Range.lessThan(time)),
            DateTimeRanges.subtract(Range.all(), Range.atLeast(time)));
    }
}
