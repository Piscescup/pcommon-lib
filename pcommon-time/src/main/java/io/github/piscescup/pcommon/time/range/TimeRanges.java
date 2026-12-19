package io.github.piscescup.pcommon.time.range;

import io.github.piscescup.pcommon.lang.range.Range;

import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Utility methods for constructing daily {@link Range}{@code <}{@link LocalTime}{@code >}
 * windows aligned to clock units or split at midnight.
 *
 * <p>Because {@link LocalTime} wraps at {@link LocalTime#MIDNIGHT} ({@code 00:00}),
 * any window ending at the next midnight cannot be represented as a half-open range
 * {@code [start, 00:00)} on a single day. Instead, this class represents such a window
 * with a closed upper bound at {@link LocalTime#MAX} ({@code 23:59:59.999999999}), the
 * last representable nanosecond of the day. All other single-day segments use a
 * closed-open interval {@code [start, end)}.
 *
 * <p>This class is stateless, cannot be instantiated, and all methods are thread-safe.
 * Returned {@link Range} instances are immutable and returned {@link List} instances
 * are unmodifiable. All methods expect non-null arguments.
 *
 * <pre>{@code
 * Range<LocalTime> hour = TimeRanges.hourOf(LocalTime.of(14, 37));      // [14:00, 15:00)
 * Range<LocalTime> lastHour = TimeRanges.hourOf(LocalTime.of(23, 15));  // [23:00, 23:59:59.999999999]
 * List<Range<LocalTime>> overnight = TimeRanges.splitAtMidnight(
 *     LocalTime.of(22, 0),
 *     LocalTime.of(6, 0)
 * ); // [[22:00, 23:59:59.999999999], [00:00, 06:00)]
 * }</pre>
 *
 * @apiNote {@link #splitAtMidnight(LocalTime, LocalTime)} returns an empty list when
 * {@code start.equals(end)}, a single range when {@code start.isBefore(end)} or
 * {@code end.equals(LocalTime.MIDNIGHT)}, and two ranges in traversal order otherwise.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TimeRanges {
    private TimeRanges() {
    }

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
     * @param end   the exclusive end, on the next day if earlier than start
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
