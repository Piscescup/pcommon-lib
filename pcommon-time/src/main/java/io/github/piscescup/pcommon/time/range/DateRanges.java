package io.github.piscescup.pcommon.time.range;

import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.lang.range.RangeSet;
import io.github.piscescup.pcommon.time.DateUtils;
import io.github.piscescup.pcommon.time.calendar.BusinessCalendar;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import static io.github.piscescup.pcommon.lang.range.BoundType.CLOSED;
import static io.github.piscescup.pcommon.lang.range.BoundType.OPEN;
import static java.util.Objects.requireNonNull;

/**
 * ISO calendar ranges and partitions in chronological order. Operations on
 * ranges accept empty or bounded, naturally ordered inputs with any combination
 * of open and closed bounds. Unbounded ranges and other orderings are rejected.
 *
 * <p>Results use an inclusive start and an exclusive end. A result that includes
 * {@link LocalDate#MAX} ends with a closed bound at that date. Partition lists
 * are unmodifiable, compute each portion on demand and omit empty periods.</p>
 *
 * <pre>{@code
 * var interval = Range.closedOpen(LocalDate.of(2024, 2, 28), LocalDate.of(2024, 3, 3));
 * DateRanges.splitByMonth(interval); // [[2024-02-28, 2024-03-01), [2024-03-01, 2024-03-03)]
 * DateRanges.dates(interval).count(); // 4
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class DateRanges {
    private static final Range<LocalDate> ALL_DATES = Range.closed(LocalDate.MIN, LocalDate.MAX);
    private static final long AFTER_MAX = LocalDate.MAX.toEpochDay() + 1;

    private DateRanges() {
    }

    /**
     * {@return the week starting on Monday, clipped to representable dates}
     *
     * @param date a day in the week
     */
    public static Range<LocalDate> weekOf(LocalDate date) {
        long start = DateUtils.startOfWeek(date).toEpochDay();
        return interval(start, Math.min(start + 7, AFTER_MAX));
    }

    /**
     * {@return the calendar month containing the date}
     *
     * @param date a day in the month
     */
    public static Range<LocalDate> monthOf(LocalDate date) {
        return interval(DateUtils.startOfMonth(date).toEpochDay(), DateUtils.endOfMonth(date).toEpochDay() + 1);
    }

    /**
     * {@return the calendar quarter containing the date}
     *
     * @param date a day in the quarter
     */
    public static Range<LocalDate> quarterOf(LocalDate date) {
        return interval(DateUtils.startOfQuarter(date).toEpochDay(), DateUtils.endOfQuarter(date).toEpochDay() + 1);
    }

    /**
     * {@return the calendar year containing the date}
     *
     * @param date a day in the year
     */
    public static Range<LocalDate> yearOf(LocalDate date) {
        return interval(DateUtils.startOfYear(date).toEpochDay(), DateUtils.endOfYear(date).toEpochDay() + 1);
    }

    /**
     * {@return the range ending today, empty for zero days}
     *
     * @param days the number of dates, including today in the system default zone
     * @throws IllegalArgumentException if days is negative
     */
    public static Range<LocalDate> lastDays(long days) {
        return lastDays(days, Clock.systemDefaultZone());
    }

    /**
     * {@return the range ending today, empty for zero days}
     *
     * @param days  the number of dates, including today
     * @param clock the source of today's date and time zone
     * @throws IllegalArgumentException if days is negative
     */
    public static Range<LocalDate> lastDays(long days, Clock clock) {
        requireNonNull(clock, "clock");
        if (days < 0) throw new IllegalArgumentException("Days must be non-negative");
        if (days == 0) return Range.empty();
        LocalDate today = LocalDate.now(clock);
        return interval(today.minusDays(days - 1).toEpochDay(), today.toEpochDay() + 1);
    }

    /**
     * {@return the range starting today, empty for zero days}
     *
     * @param days the number of dates, including today in the system default zone
     * @throws IllegalArgumentException if days is negative
     */
    public static Range<LocalDate> nextDays(long days) {
        return nextDays(days, Clock.systemDefaultZone());
    }

    /**
     * {@return the range starting today, empty for zero days}
     *
     * @param days  the number of dates, including today
     * @param clock the source of today's date and time zone
     * @throws IllegalArgumentException if days is negative
     */
    public static Range<LocalDate> nextDays(long days, Clock clock) {
        requireNonNull(clock, "clock");
        if (days < 0) throw new IllegalArgumentException("Days must be non-negative");
        if (days == 0) return Range.empty();
        LocalDate today = LocalDate.now(clock);
        return interval(today.toEpochDay(), today.plusDays(days - 1).toEpochDay() + 1);
    }

    /**
     * {@return a lazy stream of the included dates in ascending order}
     *
     * @param range the dates to enumerate
     * @throws IllegalArgumentException if the range is unbounded or uses another ordering
     */
    public static Stream<LocalDate> dates(Range<LocalDate> range) {
        Days days = Days.of(range);
        return LongStream.range(days.start(), days.end()).mapToObj(LocalDate::ofEpochDay);
    }

    /**
     * {@return a lazy stream of business dates in ascending order}
     *
     * @param range    the dates to enumerate
     * @param calendar the business day rules
     * @throws IllegalArgumentException if the range is unbounded or uses another ordering
     */
    public static Stream<LocalDate> businessDays(Range<LocalDate> range, BusinessCalendar calendar) {
        requireNonNull(calendar, "calendar");
        return dates(range).filter(calendar::isBusinessDay);
    }

    /**
     * {@return consecutive portions split at each Monday}
     *
     * @param range the dates to partition
     * @throws IllegalArgumentException for unbounded or differently ordered ranges, or too many portions for a list
     */
    public static List<Range<LocalDate>> splitByWeek(Range<LocalDate> range) {
        return split(range, DateUtils::startOfWeek, ChronoUnit.WEEKS, 1);
    }

    /**
     * {@return consecutive portions split at each first day of the month}
     *
     * @param range the dates to partition
     * @throws IllegalArgumentException for unbounded or differently ordered ranges, or too many portions for a list
     */
    public static List<Range<LocalDate>> splitByMonth(Range<LocalDate> range) {
        return split(range, DateUtils::startOfMonth, ChronoUnit.MONTHS, 1);
    }

    /**
     * {@return consecutive portions split at each first day of a quarter}
     *
     * @param range the dates to partition
     * @throws IllegalArgumentException for unbounded or differently ordered ranges, or too many portions for a list
     */
    public static List<Range<LocalDate>> splitByQuarter(Range<LocalDate> range) {
        return split(range, DateUtils::startOfQuarter, ChronoUnit.MONTHS, 3);
    }

    /**
     * {@return consecutive portions split at each January 1}
     *
     * @param range the dates to partition
     * @throws IllegalArgumentException if the range is unbounded or uses another ordering
     */
    public static List<Range<LocalDate>> splitByYear(Range<LocalDate> range) {
        return split(range, DateUtils::startOfYear, ChronoUnit.YEARS, 1);
    }

    /**
     * Merges overlapping or consecutive calendar days. Open and closed
     * endpoints are converted to the same day boundaries used by {@link #dates}.
     *
     * @param ranges bounded, naturally ordered date ranges
     * @return immutable nonempty intervals in chronological order
     * @throws IllegalArgumentException if a range is unbounded or uses a different ordering
     * @since 1.0.0
     */
    public static List<Range<LocalDate>> merge(Iterable<? extends Range<LocalDate>> ranges) {
        return asSet(ranges).asRanges();
    }

    private static RangeSet<LocalDate> asSet(Iterable<? extends Range<LocalDate>> ranges) {
        var normalized = new ArrayList<Range<LocalDate>>();
        for (var range : ranges) normalized.add(normalize(range));
        return RangeSet.copyOf(normalized);
    }

    /**
     * Finds uncovered days within the specified bounds. Portions of the
     * supplied ranges outside the bounds have no effect.
     *
     * @param bounds the bounded period to inspect
     * @param ranges bounded periods already covered
     * @return immutable uncovered intervals in chronological order
     * @throws IllegalArgumentException if a range is unbounded or uses a different ordering
     * @since 1.0.0
     */
    public static List<Range<LocalDate>> gaps(Range<LocalDate> bounds,
                                               Iterable<? extends Range<LocalDate>> ranges) {
        return asSet(ranges).complement(normalize(bounds)).asRanges();
    }

    /**
     * Removes the excluded calendar days from a base period.
     *
     * @param base     the bounded period to keep
     * @param excluded the bounded period to remove
     * @return zero, one or two immutable intervals
     * @throws IllegalArgumentException if a range is unbounded or uses a different ordering
     * @since 1.0.0
     */
    public static List<Range<LocalDate>> subtract(Range<LocalDate> base, Range<LocalDate> excluded) {
        return RangeSet.of(normalize(base)).difference(RangeSet.of(normalize(excluded))).asRanges();
    }

    private static Range<LocalDate> normalize(Range<LocalDate> range) {
        var days = Days.of(range);
        return days.start == days.end ? Range.empty() : interval(days.start, days.end);
    }

    private static List<Range<LocalDate>> split(
        Range<LocalDate> range, UnaryOperator<LocalDate> startOfPeriod, ChronoUnit unit, int step
    ) {
        Days days = Days.of(range);
        if (days.start() == days.end()) return List.of();
        LocalDate anchor = startOfPeriod.apply(LocalDate.ofEpochDay(days.start()));
        LocalDate last = LocalDate.ofEpochDay(days.end() - 1);
        long count = unit.between(anchor, last) / step + 1;
        if (count > Integer.MAX_VALUE) throw new IllegalArgumentException("Too many partitions for a list");

        // Index from a calendar boundary so partial months do not shift subsequent cuts.
        return Collections.unmodifiableList(new AbstractList<>() {
            @Override
            public int size() {
                return (int) count;
            }

            @Override
            public Range<LocalDate> get(int index) {
                Objects.checkIndex(index, size());
                long start = index == 0 ? days.start() : boundary(index);
                long end = index == size() - 1 ? days.end() : boundary(index + 1);
                return interval(start, end);
            }

            private long boundary(int index) {
                return anchor.plus((long) index * step, unit).toEpochDay();
            }
        });
    }

    private static Range<LocalDate> interval(long start, long end) {
        LocalDate first = LocalDate.ofEpochDay(start);
        return end == AFTER_MAX ? Range.closed(first, LocalDate.MAX)
            : Range.closedOpen(first, LocalDate.ofEpochDay(end));
    }

    // Epoch days let us represent an exclusive end one day beyond LocalDate.MAX.
    record Days(long start, long end) {
        static Days of(Range<LocalDate> range) {
            if (range.isEmpty()) return new Days(0, 0);
            if (!ALL_DATES.containsRange(range)) {
                throw new IllegalArgumentException("Both date bounds are required");
            }
            long start = range.getLowerEndpoint().toEpochDay();
            long end = range.getUpperEndpoint().toEpochDay();
            if (range.getLowerBoundType() == OPEN) start++;
            if (range.getUpperBoundType() == CLOSED) end++;
            return new Days(start, end);
        }
    }
}
