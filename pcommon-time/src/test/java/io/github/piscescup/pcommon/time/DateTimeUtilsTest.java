package io.github.piscescup.pcommon.time;

import org.junit.jupiter.api.Test;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class DateTimeUtilsTest {
    private static final ZoneId NEW_YORK = ZoneId.of("America/New_York");

    @Test
    void localAndZonedDayBoundariesMayDiffer() {
        var date = LocalDate.of(2018, 11, 4);
        assertEquals(date.atTime(LocalTime.MIN), DateTimeUtils.startOfDay(date));
        assertEquals(date.atTime(LocalTime.MAX), DateTimeUtils.endOfDay(date));
        var first = DateTimeUtils.startOfDay(date, ZoneId.of("America/Sao_Paulo"));
        assertEquals(date.atTime(1, 0), first.toLocalDateTime());
    }

    @Test
    void resolvesGapsAndOverlapsOnlyWhenRequested() {
        var gap = LocalDateTime.of(2024, 3, 10, 2, 30);
        var overlap = LocalDateTime.of(2024, 11, 3, 1, 30);
        assertEquals(Instant.parse("2024-03-10T07:30:00Z"), DateTimeUtils.toInstant(gap, NEW_YORK));
        assertEquals(Instant.parse("2024-11-03T05:30:00Z"), DateTimeUtils.toInstant(overlap, NEW_YORK));
        assertThrows(DateTimeException.class, () -> DateTimeUtils.toInstantStrict(gap, NEW_YORK));
        assertThrows(DateTimeException.class, () -> DateTimeUtils.toInstantStrict(overlap, NEW_YORK));
        assertEquals(Instant.parse("2024-11-03T07:30:00Z"),
                DateTimeUtils.toInstantStrict(overlap.plusHours(1), NEW_YORK));
    }
}
