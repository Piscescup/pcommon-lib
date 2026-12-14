package io.github.piscescup.pcommon.time.range;

import io.github.piscescup.pcommon.lang.range.Range;

import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Daily time windows. A window ending at the next midnight uses a closed
 * upper bound at {@link LocalTime#MAX}, the last nanosecond of this day.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TimeRanges {
    private TimeRanges() {}

    /**
     * {@return the clock hour containing the time}
     *
     * @param time a time within the hour
     */
    public static Range<LocalTime> hourOf(LocalTime time) {
        LocalTime start = time.truncatedTo(ChronoUnit.HOURS);
        return until(start, start.plusHours(1));
    }

    /**
     * {@return the clock minute containing the time}
     *
     * @param time a time within the minute
     */
    public static Range<LocalTime> minuteOf(LocalTime time) {
        LocalTime start = time.truncatedTo(ChronoUnit.MINUTES);
        return until(start, start.plusMinutes(1));
    }

    /**
     * Splits a daily window at midnight in traversal order. A window from
     * 22:00 to 06:00 yields the end of the first day followed by [00:00, 06:00).
     *
     * @param start the inclusive start
     * @param end the exclusive end, on the next day if earlier than start
     * @return an unmodifiable list of at most two ranges, empty for equal times
     */
    public static List<Range<LocalTime>> splitAtMidnight(LocalTime start, LocalTime end) {
        if (start.equals(end)) return List.of();
        if (start.isBefore(end) || end.equals(LocalTime.MIDNIGHT)) return List.of(until(start, end));
        return List.of(Range.closed(start, LocalTime.MAX), Range.closedOpen(LocalTime.MIN, end));
    }

    private static Range<LocalTime> until(LocalTime start, LocalTime end) {
        return end.equals(LocalTime.MIDNIGHT) ? Range.closed(start, LocalTime.MAX) : Range.closedOpen(start, end);
    }
}
