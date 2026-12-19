package io.github.piscescup.pcommon.time.range;

import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.lang.range.RangeSet;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.Temporal;
import java.util.List;

import static java.util.Objects.requireNonNull;

/**
 * Maps calendar dates to local or absolute time ranges. Resolving each
 * boundary separately preserves short, long and skipped days in a time zone.
 *
 * <p>Intervals are continuous between successive starts of day. In zones
 * that turned clocks back across midnight, the interval can briefly include
 * times labelled with the preceding date. For exact local date membership
 * use {@link LocalDate#ofInstant(Instant, ZoneId)}.</p>
 *
 * <pre>{@code
 * var date = LocalDate.of(2024, 3, 10);
 * var day = DateTimeRanges.dayOf(date, ZoneId.of("America/New_York"));
 * Duration.between(day.getLowerEndpoint(), day.getUpperEndpoint()); // PT23H
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class DateTimeRanges {
    private DateTimeRanges() {
    }

    /**
     * {@return the local day from midnight up to the following midnight}
     *
     * @param date the calendar date
     */
    public static Range<LocalDateTime> dayOf(LocalDate date) {
        return atStartOfDay(Range.closed(date, date));
    }

    /**
     * {@return the interval between this day's start and the next, empty for a skipped date}
     *
     * @param date the calendar date
     * @param zone the zone whose rules apply
     */
    public static Range<Instant> dayOf(LocalDate date, ZoneId zone) {
        return atZone(Range.closed(date, date), zone);
    }

    /**
     * Covers every local time of each included date. The end is exclusive
     * unless the input includes the last representable date, in which case
     * it is closed at {@link LocalDateTime#MAX}.
     *
     * @param dates the calendar dates
     * @return the corresponding local date-time range
     * @throws IllegalArgumentException if the range is unbounded or not naturally ordered
     */
    public static Range<LocalDateTime> atStartOfDay(Range<LocalDate> dates) {
        DateRanges.Days days = DateRanges.Days.of(dates);
        if (days.start() == days.end()) return Range.empty();
        LocalDateTime start = LocalDate.ofEpochDay(days.start()).atStartOfDay();
        if (days.end() > LocalDate.MAX.toEpochDay()) return Range.closed(start, LocalDateTime.MAX);
        return Range.closedOpen(start, LocalDate.ofEpochDay(days.end()).atStartOfDay());
    }

    /**
     * Converts the start of the first included date and the start of the
     * following excluded date to instants using {@link LocalDate#atStartOfDay(ZoneId)}.
     *
     * @param dates the calendar dates
     * @param zone  the zone whose rules apply
     * @return a start-inclusive, end-exclusive range on the timeline
     * @throws IllegalArgumentException if the range is unbounded or not naturally ordered
     */
    public static Range<Instant> atZone(Range<LocalDate> dates, ZoneId zone) {
        requireNonNull(zone, "zone");
        DateRanges.Days days = DateRanges.Days.of(dates);
        if (days.start() == days.end()) return Range.empty();
        Instant start = LocalDate.ofEpochDay(days.start()).atStartOfDay(zone).toInstant();
        Instant end = days.end() > LocalDate.MAX.toEpochDay()
            ? LocalDateTime.MAX.atZone(zone).withLaterOffsetAtOverlap().toInstant().plusNanos(1)
            : LocalDate.ofEpochDay(days.end()).atStartOfDay(zone).toInstant();
        return Range.closedOpen(start, end);
    }

    /**
     * Merges overlapping and touching time ranges using {@link RangeSet}.
     * Open and closed bounds are preserved. Two open ends at the same
     * instant leave that instant uncovered.
     *
     * @param ranges the input ranges with compatible ordering
     * @param <T>    the temporal type, such as {@link LocalDateTime} or {@link Instant}
     * @return immutable disjoint intervals in range order
     * @throws IllegalArgumentException if the orderings are incompatible
     * @since 1.0.0
     */
    public static <T extends Temporal> List<Range<T>> merge(Iterable<? extends Range<T>> ranges) {
        return RangeSet.copyOf(ranges).asRanges();
    }

    /**
     * Finds uncovered intervals within the supplied bounds.
     *
     * @param bounds the time range to inspect
     * @param ranges the covered intervals
     * @param <T>    the temporal type
     * @return immutable gaps in range order
     * @throws IllegalArgumentException if the orderings are incompatible
     * @since 1.0.0
     */
    public static <T extends Temporal> List<Range<T>> gaps(Range<T> bounds, Iterable<? extends Range<T>> ranges) {
        return RangeSet.copyOf(ranges).complement(bounds).asRanges();
    }

    /**
     * Removes one interval from another, retaining the endpoint semantics
     * of the original ranges.
     *
     * @param base     the time range to keep
     * @param excluded the portion to remove
     * @param <T>      the temporal type
     * @return zero, one or two immutable intervals
     * @throws IllegalArgumentException if the orderings are incompatible
     * @since 1.0.0
     */
    public static <T extends Temporal> List<Range<T>> subtract(Range<T> base, Range<T> excluded) {
        return RangeSet.of(base).difference(RangeSet.of(excluded)).asRanges();
    }
}
