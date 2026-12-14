package io.github.piscescup.pcommon.time.range;

import io.github.piscescup.pcommon.lang.range.BoundType;
import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.time.calendar.BusinessCalendar;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;

import static java.time.LocalDate.of;
import static org.junit.jupiter.api.Assertions.*;

class DateRangesTest {
    @Test
    void factoriesIncludeTheDateAndExcludeTheNextCalendarPeriod() {
        var date = of(2024, 12, 31);
        assertEquals(Range.closedOpen(of(2024, 12, 30), of(2025, 1, 6)), DateRanges.weekOf(date));
        assertEquals(Range.closedOpen(of(2024, 12, 1), of(2025, 1, 1)), DateRanges.monthOf(date));
        assertEquals(Range.closedOpen(of(2024, 10, 1), of(2025, 1, 1)), DateRanges.quarterOf(date));
        assertEquals(Range.closedOpen(of(2024, 1, 1), of(2025, 1, 1)), DateRanges.yearOf(date));
    }

    @Test
    void rollingWindowsIncludeTodayInTheClockZone() {
        Clock clock = Clock.fixed(Instant.parse("2024-02-29T22:00:00Z"), ZoneOffset.ofHours(8));
        var today = of(2024, 3, 1);
        assertEquals(Range.closedOpen(of(2024, 2, 28), of(2024, 3, 2)), DateRanges.lastDays(3, clock));
        assertEquals(Range.closedOpen(today, of(2024, 3, 4)), DateRanges.nextDays(3, clock));
        assertEquals(DateRanges.lastDays(1, clock), DateRanges.nextDays(1, clock));
        assertTrue(DateRanges.nextDays(0).isEmpty());
        assertTrue(DateRanges.lastDays(0).isEmpty());
        var extreme = Clock.fixed(Instant.MAX, ZoneOffset.UTC);
        assertTrue(DateRanges.nextDays(0, extreme).isEmpty());
        assertTrue(DateRanges.lastDays(0, extreme).isEmpty());
        assertThrows(NullPointerException.class, () -> DateRanges.nextDays(0, null));
        assertThrows(NullPointerException.class, () -> DateRanges.lastDays(0, null));
        assertThrows(IllegalArgumentException.class, () -> DateRanges.lastDays(-1, clock));
        assertThrows(IllegalArgumentException.class, () -> DateRanges.nextDays(-1, clock));
    }

    @Test
    void monthlyPartitionsKeepThePartialFirstAndLastMonths() {
        var start = of(2026, 1, 15);
        var end = of(2026, 4, 10);
        var feb = of(2026, 2, 1);
        var mar = of(2026, 3, 1);
        var apr = of(2026, 4, 1);

        var parts = DateRanges.splitByMonth(Range.closedOpen(start, end));
        assertEquals(List.of(Range.closedOpen(start, feb), Range.closedOpen(feb, mar),
                Range.closedOpen(mar, apr), Range.closedOpen(apr, end)), parts);
        assertThrows(UnsupportedOperationException.class, parts::clear);
    }

    @Test
    void weeksQuartersAndYearsSplitAtTheFirstDayOfEachPeriod() {
        var sunday = of(2023, 12, 31);
        var monday = of(2024, 1, 1);
        var range = Range.closed(sunday, monday);
        var days = List.of(Range.closedOpen(sunday, monday), Range.closedOpen(monday, monday.plusDays(1)));
        assertEquals(days, DateRanges.splitByWeek(range));
        assertEquals(days, DateRanges.splitByQuarter(range));
        assertEquals(days, DateRanges.splitByYear(range));

        var year = DateRanges.yearOf(monday);
        assertEquals(4, DateRanges.splitByQuarter(year).size());
        assertEquals(12, DateRanges.splitByMonth(year).size());
        assertEquals(53, DateRanges.splitByWeek(year).size());
        assertEquals(List.of(year), DateRanges.splitByYear(year));
    }

    @Test
    void partitionsPreserveExactlyTheDatesSelectedByAllFourBoundCombinations() {
        var first = of(2023, 12, 30);
        var last = of(2024, 4, 1);
        var candidates = first.datesUntil(last.plusDays(1)).toList();
        for (BoundType lower : BoundType.values()) {
            for (BoundType upper : BoundType.values()) {
                var range = Range.of(first, lower, last, upper);
                var expected = candidates.stream().filter(range::contains).toList();
                assertEquals(expected, DateRanges.dates(range).toList());
                for (var parts : List.of(DateRanges.splitByWeek(range), DateRanges.splitByMonth(range),
                        DateRanges.splitByQuarter(range), DateRanges.splitByYear(range))) {
                    assertEquals(expected, parts.stream().flatMap(DateRanges::dates).toList());
                }
            }
        }
    }

    @Test
    void emptyAndUnboundedRangesHaveExplicitSemantics() {
        var date = of(2024, 1, 1);
        var noDates = Range.open(date, date.plusDays(1));
        assertEquals(0, DateRanges.dates(noDates).count());
        assertTrue(DateRanges.splitByMonth(noDates).isEmpty());
        assertTrue(DateRanges.splitByYear(Range.empty()).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> DateRanges.dates(Range.all()));
        assertThrows(IllegalArgumentException.class, () -> DateRanges.splitByWeek(Range.atMost(date)));
        assertThrows(IllegalArgumentException.class, () -> DateRanges.splitByYear(Range.atLeast(date)));
        var reversed = Range.closed(date, date.minusDays(1), Comparator.reverseOrder());
        assertThrows(IllegalArgumentException.class, () -> DateRanges.dates(reversed));
    }

    @Test
    void dateStreamsAreLazyAndHandleTheLastRepresentableDate() {
        var min = LocalDate.MIN;
        var max = LocalDate.MAX;
        assertEquals(List.of(min, min.plusDays(1)), DateRanges.dates(Range.closed(min, max)).limit(2).toList());
        assertEquals(min, DateRanges.weekOf(min).getLowerEndpoint());
        var finalDay = Range.closed(max, max);
        assertEquals(List.of(max), DateRanges.dates(finalDay).toList());
        assertEquals(List.of(finalDay), DateRanges.splitByWeek(finalDay));
        assertEquals(List.of(finalDay), DateRanges.splitByMonth(finalDay));
        for (var range : List.of(DateRanges.weekOf(max), DateRanges.monthOf(max),
                DateRanges.quarterOf(max), DateRanges.yearOf(max))) {
            assertTrue(range.contains(max));
            assertEquals(BoundType.CLOSED, range.getUpperBoundType());
        }
    }

    @Test
    void partitionsLongSpansWithoutMaterializingAllPeriods() {
        var domain = Range.closed(LocalDate.MIN, LocalDate.MAX);
        var years = DateRanges.splitByYear(domain);
        assertEquals(1_999_999_999, years.size());
        assertEquals(DateRanges.yearOf(LocalDate.MIN), years.getFirst());
        assertEquals(DateRanges.yearOf(LocalDate.MAX), years.getLast());
        assertThrows(IndexOutOfBoundsException.class, () -> years.get(years.size()));
        assertThrows(IllegalArgumentException.class, () -> DateRanges.splitByQuarter(domain));
        assertThrows(IllegalArgumentException.class, () -> DateRanges.splitByMonth(domain));
        assertThrows(IllegalArgumentException.class, () -> DateRanges.splitByWeek(domain));
    }

    @Test
    void businessDaysApplyHolidayAndWeekendOverrides() {
        var friday = of(2024, 3, 1);
        var saturday = friday.plusDays(1);
        var calendar = BusinessCalendar.builder().addHoliday(friday).addWorkday(saturday).build();
        var range = Range.closed(friday, friday.plusDays(3));
        assertEquals(List.of(saturday, of(2024, 3, 4)), DateRanges.businessDays(range, calendar).toList());
        assertThrows(NullPointerException.class, () -> DateRanges.businessDays(Range.empty(), null));
    }
}
