package io.github.piscescup.pcommon.time.calendar;

import org.junit.jupiter.api.Test;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;

import static java.time.DayOfWeek.*;
import static org.junit.jupiter.api.Assertions.*;

class BusinessCalendarTest {
    private static final LocalDate FRIDAY_DATE = LocalDate.of(2024, 3, 1);
    private static final LocalDate SATURDAY_DATE = FRIDAY_DATE.plusDays(1);
    private static final LocalDate MONDAY_DATE = FRIDAY_DATE.plusDays(3);

    @Test
    void defaultsToMondayThroughFridayAndExcludesTheStartingDay() {
        var calendar = BusinessCalendar.builder().build();
        assertTrue(calendar.isBusinessDay(FRIDAY_DATE));
        assertTrue(calendar.isWeekend(SATURDAY_DATE));
        assertFalse(calendar.isBusinessDay(SATURDAY_DATE));
        assertFalse(calendar.isHoliday(SATURDAY_DATE));
        assertEquals(MONDAY_DATE, calendar.nextBusinessDay(FRIDAY_DATE));
        assertEquals(MONDAY_DATE, calendar.nextBusinessDay(SATURDAY_DATE));
        assertEquals(FRIDAY_DATE, calendar.previousBusinessDay(MONDAY_DATE));
        assertEquals(LocalDate.of(2024, 2, 29), calendar.previousBusinessDay(FRIDAY_DATE));
    }

    @Test
    void workdayOverridesBothHolidaySourcesAndTheWeekendRule() {
        HolidayProvider newYear = date -> date.getDayOfYear() == 1;
        var newYearsDay = LocalDate.of(2023, 1, 1);
        var monday = newYearsDay.plusDays(1);
        var builder = BusinessCalendar.builder().holidayProvider(newYear).addHoliday(monday);
        var before = builder.build();
        var after = builder.addWorkday(newYearsDay).addHoliday(newYearsDay).addWorkday(monday).build();

        assertTrue(before.isHoliday(newYearsDay));
        assertFalse(before.isBusinessDay(newYearsDay));
        assertTrue(before.isHoliday(monday));
        assertEquals(monday.plusDays(1), before.nextBusinessDay(newYearsDay.minusDays(2)));
        assertTrue(after.isWeekend(newYearsDay));
        assertFalse(after.isHoliday(newYearsDay));
        assertFalse(after.isHoliday(monday));
        assertTrue(after.isBusinessDay(newYearsDay));
        assertTrue(after.isBusinessDay(monday));
        assertFalse(after.isBusinessDay(LocalDate.of(2024, 1, 1)));
    }

    @Test
    void snapshotsWeekendRulesAndSupportsEveryDayOfTheWeek() {
        DayOfWeek[] days = { FRIDAY, SATURDAY };
        var builder = BusinessCalendar.builder().weekends(days);
        days[0] = MONDAY;
        var fridayWeekend = builder.build();
        var everyDay = builder.weekends().build();

        assertTrue(fridayWeekend.isWeekend(FRIDAY_DATE));
        assertEquals(FRIDAY_DATE.plusDays(2), fridayWeekend.nextBusinessDay(FRIDAY_DATE));
        assertEquals(SATURDAY_DATE, everyDay.nextBusinessDay(FRIDAY_DATE));
        assertEquals(7, everyDay.businessDaysBetween(FRIDAY_DATE, FRIDAY_DATE.plusWeeks(1)));
    }

    @Test
    void movesInBothDirectionsAndLeavesZeroOffsetsUnchanged() {
        var calendar = BusinessCalendar.builder().addWorkday(SATURDAY_DATE).addHoliday(MONDAY_DATE).build();
        var tuesday = MONDAY_DATE.plusDays(1);
        assertEquals(tuesday, calendar.plusBusinessDays(FRIDAY_DATE, 2));
        assertEquals(tuesday, calendar.minusBusinessDays(FRIDAY_DATE, -2));
        assertEquals(FRIDAY_DATE, calendar.minusBusinessDays(tuesday, 2));
        assertEquals(FRIDAY_DATE, calendar.plusBusinessDays(tuesday, -2));
        assertEquals(MONDAY_DATE, calendar.plusBusinessDays(MONDAY_DATE, 0));
        assertEquals(MONDAY_DATE, calendar.minusBusinessDays(MONDAY_DATE, 0));
    }

    @Test
    void countsHalfOpenIntervalsAndNegatesReversedCounts() {
        var calendar = BusinessCalendar.builder().addWorkday(SATURDAY_DATE).build();
        assertEquals(2, calendar.businessDaysBetween(FRIDAY_DATE, MONDAY_DATE));
        assertEquals(-2, calendar.businessDaysBetween(MONDAY_DATE, FRIDAY_DATE));
        assertEquals(0, calendar.businessDaysBetween(MONDAY_DATE, MONDAY_DATE));
        assertEquals(1, calendar.businessDaysBetween(SATURDAY_DATE, MONDAY_DATE));
        assertEquals(0, calendar.businessDaysBetween(SATURDAY_DATE.plusDays(1), MONDAY_DATE));
    }

    @Test
    void weeklyShortcutsMatchDayByDayTraversalEvenFromWeekends() {
        var weekly = BusinessCalendar.builder().weekends(TUESDAY, THURSDAY, SUNDAY).build();
        var daily = BusinessCalendar.builder().weekends(TUESDAY, THURSDAY, SUNDAY)
                .holidayProvider(day -> false).build();
        for (int i = 0; i < 7; i++) {
            var start = FRIDAY_DATE.plusDays(i);
            for (int n = -30; n <= 30; n++) {
                assertEquals(daily.plusBusinessDays(start, n), weekly.plusBusinessDays(start, n));
                var end = start.plusDays(n);
                assertEquals(daily.businessDaysBetween(start, end), weekly.businessDaysBetween(start, end));
            }
        }
        long weeks = 1_000_000_000L;
        assertEquals(MONDAY_DATE.plusWeeks(weeks), weekly.plusBusinessDays(MONDAY_DATE, 4 * weeks));
        assertEquals(4 * weeks, weekly.businessDaysBetween(MONDAY_DATE, MONDAY_DATE.plusWeeks(weeks)));
    }

    @Test
    void guardsAgainstCalendarsWithNoBusinessDaysAndDateOverflow() {
        assertThrows(IllegalArgumentException.class, () -> BusinessCalendar.builder().weekends(DayOfWeek.values()));
        var closed = BusinessCalendar.builder().holidayProvider(day -> true).build();
        assertThrows(DateTimeException.class, () -> closed.nextBusinessDay(FRIDAY_DATE));
        assertThrows(DateTimeException.class, () -> closed.minusBusinessDays(FRIDAY_DATE, 1));
        assertEquals(0, closed.businessDaysBetween(FRIDAY_DATE, MONDAY_DATE));

        var calendar = BusinessCalendar.builder().build();
        assertThrows(DateTimeException.class, () -> calendar.previousBusinessDay(LocalDate.MIN));
        assertThrows(DateTimeException.class, () -> calendar.nextBusinessDay(LocalDate.MAX));
        assertThrows(DateTimeException.class, () -> calendar.plusBusinessDays(FRIDAY_DATE, Long.MAX_VALUE));
        assertThrows(ArithmeticException.class, () -> calendar.plusBusinessDays(FRIDAY_DATE, Long.MIN_VALUE));
        assertThrows(ArithmeticException.class, () -> calendar.minusBusinessDays(FRIDAY_DATE, Long.MIN_VALUE));
    }

    @Test
    void rejectsNullDatesAndRules() {
        var builder = BusinessCalendar.builder();
        assertThrows(NullPointerException.class, () -> builder.weekends(FRIDAY, null));
        assertThrows(NullPointerException.class, () -> builder.addHoliday(null));
        assertThrows(NullPointerException.class, () -> builder.addWorkday(null));
        assertThrows(NullPointerException.class, () -> builder.holidayProvider(null));
        var calendar = builder.build();
        assertThrows(NullPointerException.class, () -> calendar.isHoliday(null));
        assertThrows(NullPointerException.class, () -> calendar.isBusinessDay(null));
        assertThrows(NullPointerException.class, () -> calendar.plusBusinessDays(null, 0));
        assertThrows(NullPointerException.class, () -> calendar.businessDaysBetween(null, MONDAY_DATE));
        assertThrows(NullPointerException.class, () -> calendar.businessDaysBetween(MONDAY_DATE, null));
    }
}
