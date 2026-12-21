package io.github.piscescup.pcommon.time.cron;

import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CronExpressionTest {
    private static final ZoneId NEW_YORK = ZoneId.of("America/New_York");
    private static final ZoneId UTC = ZoneOffset.UTC;

    @Test
    void parsesFiveAndSixFieldsNamesListsRangesAndSteps() {
        var office = CronExpression.parse("\t0,30  9-17 *  Jan-mar  MON-fri ");
        assertEquals("0,30 9-17 * Jan-mar MON-fri", office.toString());
        var friday = ZonedDateTime.of(2026, 1, 9, 17, 30, 0, 0, UTC);
        assertTrue(office.matches(friday));
        assertFalse(office.matches(friday.plusSeconds(1)));
        assertFalse(office.matches(friday.plusNanos(1)));
        assertFalse(office.matches(friday.plusDays(1)));
        assertFalse(office.matches(friday.withMonth(4)));
        assertEquals(friday.plusDays(3).withHour(9).withMinute(0), office.next(friday));
        var seconds = CronExpression.parse("5/20 */15 8-12/2 * * MON-SUN");
        var start = friday.withHour(8).withMinute(0);
        assertEquals(List.of(5, 25, 45, 5), seconds.stream(start).limit(4).map(ZonedDateTime::getSecond).toList());
        assertEquals(start.plusMinutes(15).plusSeconds(5), seconds.next(start.plusSeconds(45).plusNanos(1)));
        assertEquals(start.plusSeconds(5).toInstant(), seconds.next(start.toInstant(), UTC));
        assertTrue(seconds.matches(start.plusSeconds(5).toInstant(), UTC));
        assertTrue(seconds.matches(start.plusDays(2).plusSeconds(5)));
        assertTrue(CronExpression.parse("0 12 * * 0,7").matches(start.plusDays(2).withHour(12)));
        assertTrue(CronExpression.parse("0 12 * * SUN-SAT").matches(start.withHour(12)));
        assertTrue(CronExpression.parse("0 12 * * 7").matches(start.plusDays(2).withHour(12)));
        assertFalse(CronExpression.parse("0 12 * * 0").matches(start.withHour(12)));
    }

    @Test
    void weekdayStepsStopAtSaturdayUnlessSundayIsAnExplicitRangeEnd() {
        assertWeek("MON/2", 1, 3, 5);
        assertWeek("SAT/1", 6);
        assertWeek("0/2", 0, 2, 4, 6);
        assertWeek("7/2", 0, 2, 4, 6);
        assertWeek("SUN/2", 0, 2, 4, 6);
        assertWeek("*/7", 0);
        assertWeek("MON-SUN", 0, 1, 2, 3, 4, 5, 6);
        assertWeek("MON-SUN/2", 0, 1, 3, 5);
        assertWeek("5-7", 0, 5, 6);
        assertThrows(IllegalArgumentException.class, () -> CronExpression.parse("0 0 * * */8"));
    }

    private static void assertWeek(String field, Integer... days) {
        var cron = CronExpression.parse("0 0 * * " + field);
        var sunday = LocalDate.of(2026, 1, 4).atStartOfDay(UTC);
        var start = sunday.minusSeconds(1);
        var expected = List.of(days).stream().map(sunday::plusDays).toList();
        for (int day = 0; day < 7; day++) {
            var date = sunday.plusDays(day);
            assertEquals(expected.contains(date), cron.matches(date), field);
        }
        assertEquals(expected.getFirst(), cron.next(start), field);
        assertEquals(expected, cron.stream(start).takeWhile(date -> date.isBefore(sunday.plusWeeks(1))).toList(), field);
    }

    @Test
    void steppedWildcardsCanBeCombinedWithOtherTerms() {
        var cron = CronExpression.parse("*/15,59 * * * *");
        var start = LocalDate.of(2026, 1, 4).atStartOfDay(UTC).minusSeconds(1);
        assertEquals(List.of(0, 15, 30, 45, 59, 0), cron.stream(start).limit(6).map(ZonedDateTime::getMinute).toList());
        assertWeek("*/2,FRI", 0, 2, 4, 5, 6);
        assertThrows(IllegalArgumentException.class, () -> CronExpression.parse("1,* * * * *"));
    }

    @Test
    void matchesEitherRestrictedDayAndHandlesLeapDaysAndCenturyBoundaries() {
        var expression = CronExpression.parse("0 0 13 * FRI");
        var jan = ZonedDateTime.of(2026, 1, 1, 0, 0, 0, 0, UTC);
        assertTrue(expression.matches(jan.withDayOfMonth(13)));
        assertTrue(expression.matches(jan.withDayOfMonth(2)));
        assertFalse(expression.matches(jan.withDayOfMonth(3)));
        assertTrue(CronExpression.parse("0 0 31 FEB MON").matches(jan.withMonth(2).withDayOfMonth(2)));
        var leap = CronExpression.parse("0 0 29 FEB *");
        assertEquals(LocalDate.of(2104, 2, 29), leap.next(jan.withYear(2097)).toLocalDate());
        assertEquals(LocalDate.of(2026, 4, 30), CronExpression.parse("0 0 30 FEB,APR *").next(jan).toLocalDate());
        assertThrows(DateTimeException.class,
            () -> leap.next(LocalDate.MAX.atStartOfDay(UTC)));
        assertThrows(DateTimeException.class,
            () -> expression.next(LocalDateTime.MAX.atZone(UTC)));
    }

    @Test
    void skipsGapsAndReturnsBothInstantsOfAnOverlapInChronologicalOrder() {
        var spring = LocalDate.of(2024, 3, 10).atStartOfDay(NEW_YORK);
        var twoThirty = CronExpression.parse("30 2 * * *");
        assertEquals(spring.plusDays(1).withHour(2).withMinute(30), twoThirty.next(spring));
        var autumn = LocalDate.of(2024, 11, 3).atStartOfDay(NEW_YORK);
        var oneThirty = CronExpression.parse("30 1 * * *");
        var first = autumn.withHour(1).withMinute(30).withEarlierOffsetAtOverlap();
        var last = first.withLaterOffsetAtOverlap();
        assertEquals(List.of(first, last, first.plusDays(1)), oneThirty.stream(autumn).limit(3).toList());
        assertEquals(last, oneThirty.next(first.plusMinutes(29)));
        assertEquals(last.toInstant(), oneThirty.next(first.toInstant(), NEW_YORK));
        var everySecond = CronExpression.parse("* * * * * *");
        var boundary = first.withMinute(59).withSecond(59);
        assertEquals(boundary.plusSeconds(1), everySecond.next(boundary));
        assertEquals(LocalTime.of(1, 0), everySecond.next(boundary).toLocalTime());
        assertEquals(LocalTime.of(3, 0), everySecond.next(spring.withHour(1).withMinute(59).withSecond(59))
            .toLocalTime());
    }

    @Test
    void agreesWithASecondBySecondOracleAcrossHalfHourAndFullDayTransitions() {
        var cron = CronExpression.parse("0,15,59 */7 * * * *");
        for (var zone : List.of(NEW_YORK, ZoneId.of("Australia/Lord_Howe"), ZoneId.of("Pacific/Apia"))) {
            Instant cursor = zone.getId().equals("Pacific/Apia")
                ? Instant.parse("2011-12-01T00:00:00Z") : Instant.parse("2024-01-01T00:00:00Z");
            for (int t = 0; t < 2; t++) {
                var transition = zone.getRules().nextTransition(cursor).getInstant();
                var start = transition.minusSeconds(7200).atZone(zone);
                var expected = new ArrayList<ZonedDateTime>();
                for (int s = 1; s <= 14400; s++) {
                    var candidate = start.plusSeconds(s);
                    if (cron.matches(candidate)) expected.add(candidate);
                }
                assertEquals(expected, cron.stream(start).limit(expected.size()).toList());
                cursor = transition;
            }
        }
    }

    @Test
    void rejectsOutOfRangeAndAmbiguousSyntax() {
        for (String invalid : List.of("", "* *", "* * * * * * *", "60 * * * * *", "60 * * * *", "0 24 * * *",
            "0 0 0 * *", "0 0 32 * *", "0 0 * 13 *", "0 0 * * 8", "0 0 * * ?", "0 0 31 APR *",
            "0 0 30 FEB *", "0 0 * * FRI-MON", "0 0 * * MO", "0 0 * JANUARY *", "0 0 * * 1#2",
            "0 0 L * *", "0 0 * * MON,", "0 0 * * *,1", "0/0 * * * *", "*/61 * * * *",
            "*/-1 * * * *", "1-2/3/4 * * * *", "-1 * * * *", "1- * * * *", "０ * * * *",
            "0 0 * * +3", "0 0 * * SUN/")) {
            assertThrows(IllegalArgumentException.class, () -> CronExpression.parse(invalid), invalid);
        }
        assertThrows(NullPointerException.class, () -> CronExpression.parse(null));
        assertThrows(NullPointerException.class, () -> CronExpression.parse("* * * * *").stream(null));
    }

    @Test
    void stopsAtAnExclusiveDeadlineWithoutScanningPastAnOffsetTransition() {
        var schedule = CronExpression.parse("30 1 * * *");
        var start = LocalDate.of(2024, 11, 3).atStartOfDay(NEW_YORK);
        var first = schedule.next(start);
        var second = schedule.next(first);
        assertTrue(schedule.nextBefore(start, start.toInstant()).isEmpty());
        assertTrue(schedule.nextBefore(start, first.toInstant()).isEmpty());
        assertTrue(schedule.nextBefore(first, second.toInstant()).isEmpty());
        assertEquals(second, schedule.nextBefore(first, second.toInstant().plusNanos(1)).orElseThrow());
        var annual = CronExpression.parse("0 0 1 JAN *");
        assertTrue(annual.nextBefore(start, start.plusDays(3).toInstant()).isEmpty());
        assertEquals(2025, annual.nextBefore(start, start.plusMonths(3).toInstant()).orElseThrow().getYear());
        assertThrows(NullPointerException.class, () -> schedule.nextBefore(start, null));
    }
}
