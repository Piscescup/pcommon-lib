package io.github.piscescup.pcommon.time.range;

import io.github.piscescup.pcommon.lang.range.Range;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class DateTimeRangesTest {
    @Test
    void convertsIncludedDaysToWholeLocalDays() {
        var first = LocalDate.of(2024, 2, 28);
        var leapDay = first.plusDays(1);
        var expected = Range.closedOpen(leapDay.atStartOfDay(), leapDay.plusDays(1).atStartOfDay());
        assertEquals(expected, DateTimeRanges.dayOf(leapDay));
        assertEquals(expected, DateTimeRanges.atStartOfDay(Range.openClosed(first, leapDay)));
        assertTrue(DateTimeRanges.atStartOfDay(Range.open(first, leapDay)).isEmpty());
        assertTrue(DateTimeRanges.atZone(Range.empty(), ZoneOffset.UTC).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> DateTimeRanges.atStartOfDay(Range.all()));
        assertThrows(NullPointerException.class, () -> DateTimeRanges.atZone(Range.empty(), null));
    }

    @Test
    void dayLengthFollowsZoneTransitions() {
        ZoneId zone = ZoneId.of("America/New_York");
        var spring = DateTimeRanges.dayOf(LocalDate.of(2024, 3, 10), zone);
        var autumn = DateTimeRanges.dayOf(LocalDate.of(2024, 11, 3), zone);
        assertEquals(Duration.ofHours(23), Duration.between(spring.getLowerEndpoint(), spring.getUpperEndpoint()));
        assertEquals(Duration.ofHours(25), Duration.between(autumn.getLowerEndpoint(), autumn.getUpperEndpoint()));
        assertFalse(spring.contains(spring.getUpperEndpoint()));

        var skipped = DateTimeRanges.dayOf(LocalDate.of(2011, 12, 30), ZoneId.of("Pacific/Apia"));
        assertTrue(skipped.isEmpty());
    }

    @Test
    void midnightRollbackKeepsConsecutiveIntervalsContiguous() {
        var zone = ZoneId.of("America/St_Johns");
        var date = LocalDate.of(2010, 11, 7);
        var previous = DateTimeRanges.dayOf(date.minusDays(1), zone);
        var day = DateTimeRanges.dayOf(date, zone);
        var repeated = Instant.parse("2010-11-07T03:00:00Z");
        assertEquals(date.minusDays(1), LocalDate.ofInstant(repeated, zone));
        assertEquals(previous.getUpperEndpoint(), day.getLowerEndpoint());
        assertTrue(day.contains(repeated));
        assertFalse(previous.contains(repeated));
    }

    @Test
    void includesTheLastNanosecondOfTheLastDate() {
        var max = LocalDateTime.MAX;
        var local = DateTimeRanges.dayOf(LocalDate.MAX);
        var utc = DateTimeRanges.dayOf(LocalDate.MAX, ZoneOffset.UTC);
        assertEquals(Range.closed(LocalDate.MAX.atStartOfDay(), max), local);
        assertTrue(utc.contains(max.toInstant(ZoneOffset.UTC)));
        assertFalse(utc.contains(max.toInstant(ZoneOffset.UTC).plusNanos(1)));
    }
}
