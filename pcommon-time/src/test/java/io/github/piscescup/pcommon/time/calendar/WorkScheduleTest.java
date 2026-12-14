package io.github.piscescup.pcommon.time.calendar;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class WorkScheduleTest {
    private static final LocalDate FRIDAY = LocalDate.of(2024, 3, 1);
    private static final LocalDate SATURDAY = FRIDAY.plusDays(1);
    private static final LocalDate MONDAY = FRIDAY.plusDays(3);
    private static final BusinessCalendar CALENDAR = BusinessCalendar.builder()
            .addWorkday(SATURDAY).addHoliday(MONDAY).build();
    private static final WorkSchedule SCHEDULE = WorkSchedule.builder(CALENDAR)
            .addPeriod(LocalTime.of(13, 0), LocalTime.of(17, 0))
            .addPeriod(LocalTime.of(9, 0), LocalTime.NOON)
            .build();

    @Test
    void checksBusinessDaysAndHalfOpenPeriods() {
        assertFalse(SCHEDULE.isWorkingTime(FRIDAY.atTime(9, 0).minusNanos(1)));
        assertTrue(SCHEDULE.isWorkingTime(FRIDAY.atTime(9, 0)));
        assertTrue(SCHEDULE.isWorkingTime(FRIDAY.atTime(12, 0).minusNanos(1)));
        assertFalse(SCHEDULE.isWorkingTime(FRIDAY.atTime(12, 0)));
        assertTrue(SCHEDULE.isWorkingTime(FRIDAY.atTime(13, 0)));
        assertFalse(SCHEDULE.isWorkingTime(FRIDAY.atTime(17, 0)));
        assertTrue(SCHEDULE.isWorkingTime(SATURDAY.atTime(10, 0)));
        assertFalse(SCHEDULE.isWorkingTime(SATURDAY.plusDays(1).atTime(10, 0)));
        assertFalse(SCHEDULE.isWorkingTime(MONDAY.atTime(10, 0)));
    }

    @Test
    void countsOnlyWorkingTimeAcrossBreaksAndPartialDays() {
        var start = FRIDAY.atTime(11, 30);
        var end = FRIDAY.atTime(14, 0).plusNanos(1);
        var duration = Duration.ofMinutes(90).plusNanos(1);
        assertEquals(duration, SCHEDULE.workingDurationBetween(start, end));
        assertEquals(duration.negated(), SCHEDULE.workingDurationBetween(end, start));
        assertEquals(Duration.ZERO, SCHEDULE.workingDurationBetween(start, start));
        assertEquals(Duration.ZERO, SCHEDULE.workingDurationBetween(FRIDAY.atTime(12, 0), FRIDAY.atTime(13, 0)));
        assertEquals(Duration.ofHours(7), SCHEDULE.workingDurationBetween(FRIDAY.atStartOfDay(), SATURDAY.atStartOfDay()));
    }

    @Test
    void includesExceptionalWorkdaysAndSkipsHolidaysAndWeekends() {
        var start = FRIDAY.atTime(16, 0);
        var end = MONDAY.plusDays(1).atTime(10, 0);
        // Friday 1 hour, Saturday 7, Sunday and Monday 0, Tuesday 1.
        assertEquals(Duration.ofHours(9), SCHEDULE.workingDurationBetween(start, end));
        assertEquals(Duration.ofHours(-9), SCHEDULE.workingDurationBetween(end, start));
        assertEquals(Duration.ZERO, SCHEDULE.workingDurationBetween(SATURDAY.atTime(17, 0), MONDAY.atTime(14, 0)));
        assertEquals(Duration.ofHours(1), SCHEDULE.workingDurationBetween(MONDAY.atTime(15, 0), end));
    }

    @Test
    void allowsAdjacentPeriodsWithoutDoubleCountingAndSnapshotsEachBuild() {
        var builder = WorkSchedule.builder(CALENDAR).addPeriod(LocalTime.MIN, LocalTime.NOON);
        var morning = builder.build();
        var both = builder.addPeriod(LocalTime.NOON, LocalTime.MAX).build();
        var noon = FRIDAY.atTime(LocalTime.NOON);
        assertFalse(morning.isWorkingTime(noon));
        assertTrue(both.isWorkingTime(noon));
        assertEquals(Duration.ofNanos(2), both.workingDurationBetween(noon.minusNanos(1), noon.plusNanos(1)));
        assertEquals(Duration.ofDays(1).minusNanos(1),
                both.workingDurationBetween(FRIDAY.atStartOfDay(), SATURDAY.atStartOfDay()));
    }

    @Test
    void rejectsMissingOverlappingEmptyOrOvernightPeriods() {
        assertThrows(NullPointerException.class, () -> WorkSchedule.builder(null));
        var builder = WorkSchedule.builder(CALENDAR);
        assertThrows(IllegalStateException.class, builder::build);
        assertThrows(IllegalArgumentException.class, () -> builder.addPeriod(LocalTime.NOON, LocalTime.NOON));
        assertThrows(IllegalArgumentException.class, () -> builder.addPeriod(LocalTime.NOON, LocalTime.MIDNIGHT));
        assertThrows(NullPointerException.class, () -> builder.addPeriod(LocalTime.NOON, null));
        builder.addPeriod(LocalTime.of(9, 0), LocalTime.NOON);
        assertThrows(IllegalArgumentException.class, () -> builder.addPeriod(LocalTime.of(11, 0), LocalTime.of(13, 0)));
        assertThrows(IllegalArgumentException.class, () -> builder.addPeriod(LocalTime.of(9, 0), LocalTime.NOON));
        assertThrows(IllegalArgumentException.class, () -> builder.addPeriod(LocalTime.MIN, LocalTime.MAX));
    }
}
