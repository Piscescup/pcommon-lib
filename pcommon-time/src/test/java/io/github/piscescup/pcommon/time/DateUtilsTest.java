package io.github.piscescup.pcommon.time;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class DateUtilsTest {
    @Test
    void isoWeekCanSpanTwoCalendarYears() {
        var friday = LocalDate.of(2021, 1, 1);
        var monday = LocalDate.of(2020, 12, 28);
        var sunday = LocalDate.of(2021, 1, 3);
        assertEquals(monday, DateUtils.startOfWeek(friday));
        assertEquals(sunday, DateUtils.endOfWeek(friday));
        assertTrue(DateUtils.isSameWeek(monday, sunday));
        assertFalse(DateUtils.isSameWeek(sunday, sunday.plusDays(1)));
        assertFalse(DateUtils.isWeekend(friday));
        assertTrue(DateUtils.isWeekend(friday.plusDays(1)));
        assertTrue(DateUtils.isWeekend(sunday));
    }

    @Test
    void calendarBoundariesAccountForLeapYears() {
        var leapDay = LocalDate.of(2024, 2, 29);
        assertEquals(leapDay.withDayOfMonth(1), DateUtils.startOfMonth(leapDay));
        assertEquals(leapDay, DateUtils.endOfMonth(leapDay.minusDays(1)));
        assertTrue(DateUtils.isLastDayOfMonth(leapDay));
        assertFalse(DateUtils.isLastDayOfMonth(leapDay.minusDays(1)));
        assertEquals(LocalDate.of(2024, 1, 1), DateUtils.startOfYear(leapDay));
        assertEquals(LocalDate.of(2024, 12, 31), DateUtils.endOfYear(leapDay));
        assertEquals(306, DateUtils.remainingDaysOfYear(leapDay));
        assertEquals(0, DateUtils.remainingDaysOfYear(DateUtils.endOfYear(leapDay)));
        assertTrue(DateUtils.isSameMonth(leapDay.minusDays(1), leapDay));
        assertFalse(DateUtils.isSameMonth(leapDay, leapDay.plusYears(1)));
        assertFalse(DateUtils.isSameMonth(leapDay, leapDay.plusDays(1)));
    }

    @Test
    void quarterBoundariesCoverEachMonthInBothCommonAndLeapYears() {
        for (int year : new int[]{2023, 2024}) {
            for (int month = 1; month <= 12; month++) {
                var date = LocalDate.of(year, month, 15);
                int quarter = (month - 1) / 3;
                var start = LocalDate.of(year, 1 + 3 * quarter, 1);
                var next = start.plusMonths(3);
                assertEquals(quarter + 1, DateUtils.quarterOf(date));
                assertEquals(start, DateUtils.startOfQuarter(date));
                assertEquals(next.minusDays(1), DateUtils.endOfQuarter(date));
                assertTrue(DateUtils.isSameQuarter(start, next.minusDays(1)));
                assertFalse(DateUtils.isSameQuarter(start, next));
                assertFalse(DateUtils.isSameQuarter(start, start.plusYears(1)));
            }
        }
    }

    @Test
    void completedYearsUseTheDateInTheSuppliedZone() {
        var birthday = LocalDate.of(2000, 2, 29);
        var clock = Clock.fixed(Instant.parse("2023-03-01T00:30:00Z"), ZoneOffset.UTC);
        assertEquals(23, DateUtils.age(birthday, clock));
        assertEquals(22, DateUtils.age(birthday, clock.withZone(ZoneOffset.ofHours(-1))));
        assertEquals(24, DateUtils.age(birthday, LocalDate.of(2024, 2, 29)));
        assertEquals(0, DateUtils.age(birthday, birthday));
        assertThrows(IllegalArgumentException.class, () -> DateUtils.age(birthday, birthday.minusDays(1)));
    }
}
